package ibmi.intelligence.replay;

import ibmi.intelligence.application.catalog.response.DeliveryState;
import ibmi.intelligence.domain.hash.HashValue;
import ibmi.intelligence.domain.hash.Sha256;
import ibmi.intelligence.domain.snapshot.Assumption;
import ibmi.intelligence.domain.snapshot.RawArtifact;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

/**
 * Carga estrita dun conxunto de gravacións (C3). <b>Todo ou nada</b>: calquera gravación ou ficheiro non válido
 * rexeita o conxunto enteiro ({@link RecordingRejected}).
 *
 * <p><b>Confinamento de rutas (conservador; non é unha fronteira de seguridade).</b> Protexe contra erros no
 * conxunto de proba (rutas que escapan, ligazóns, ficheiros inesperados), non contra un proceso local malicioso nin
 * contra cambios concorrentes do sistema de ficheiros.
 * <ol>
 *   <li><b>Raíz inequívoca.</b> A base pásase explicitamente e debe ser un directorio; resólvese a súa ruta real. O
 *       nome do conxunto é un nome simple ({@link RecordingFormat#FILE_NAME}: sen separadores, sen {@code .} nin
 *       {@code ..}). A raíz é {@code realpath(base)/nome}, debe ser un directorio que non sexa ligazón e a súa ruta
 *       real debe ser exactamente esa.</li>
 *   <li><b>Fase 1, sen ler contido.</b> Lístase só a raíz (sen recursión) lendo os atributos sen seguir ligazóns.
 *       Rexéitanse ligazóns simbólicas, subdirectorios, ficheiros especiais, nomes que non sexan simples e ficheiros
 *       cuxa ruta real non coincida coa esperada (detecta tamén puntos de reanálise como as junctions de Windows).
 *       {@value #README} e {@value #CHECKSUMS} valídanse igual pero nunca se len.</li>
 *   <li><b>Referencias.</b> O contido citado por un sobre debe ser un dos ficheiros validados na fase 1 e ter un
 *       tamaño dentro do límite <b>antes</b> de abrilo.</li>
 *   <li><b>Fase 2.</b> Só se len ficheiros validados, sen seguir ligazóns e cunha lectura limitada ao tamaño máximo
 *       (un ficheiro que creza durante a lectura rexéitase).</li>
 *   <li><b>Integridade.</b> O SHA-256 do contido lido debe coincidir co declarado; o hash do sobre calcúlase sobre os
 *       bytes lidos.</li>
 * </ol>
 *
 * <p>Que a base sexa realmente {@code tests/fixtures/synthetic} é responsabilidade de quen configura o provedor; os
 * tests comproban a configuración que usan.
 */
public final class RecordingLoader {
    /** Documentación do conxunto: validado na fase 1, nunca lido. */
    public static final String README = "README.md";
    /** Sumas SHA-256 xeradas cunha ferramenta externa para a comprobación independente: validado, nunca lido. */
    public static final String CHECKSUMS = "SHA256SUMS";

    private static final Set<String> IGNORED = Set.of(README, CHECKSUMS);

    private RecordingLoader() {
    }

    public static RecordingSet load(Path syntheticBase, String setName) {
        Objects.requireNonNull(syntheticBase, "syntheticBase");
        Objects.requireNonNull(setName, "setName");
        Path root = root(syntheticBase, setName);
        Map<String, Long> files = listFlat(root);

        List<String> envelopes = files.keySet().stream().filter(n -> n.endsWith(RecordingFormat.ENVELOPE_SUFFIX))
                .toList();
        if (envelopes.isEmpty()) {
            throw new RecordingRejected("SET_EMPTY", root.toString(), "o conxunto non contén ningunha gravación");
        }
        Set<String> referenced = new HashSet<>();
        List<Recording> recordings = new ArrayList<>();
        for (String name : envelopes) {
            recordings.add(read(root, name, files, referenced));
        }
        for (String name : files.keySet()) {
            if (!name.endsWith(RecordingFormat.ENVELOPE_SUFFIX) && !IGNORED.contains(name)
                    && !referenced.contains(name)) {
                throw new RecordingRejected("FILE_UNREFERENCED", name, "ficheiro que ningunha gravación cita");
            }
        }
        checkSet(recordings);
        return new RecordingSet(recordings);
    }

    // --- Raíz e fase 1 ---------------------------------------------------------------------------------------------

    private static Path root(Path syntheticBase, String setName) {
        String base = syntheticBase.toString();
        if (!Files.isDirectory(syntheticBase)) {
            throw new RecordingRejected("BASE", base, "a base non é un directorio existente");
        }
        if (!RecordingFormat.FILE_NAME.matcher(setName).matches()) {
            throw new RecordingRejected("SET_NAME", setName, "o nome do conxunto debe ser un nome simple");
        }
        try {
            Path root = syntheticBase.toRealPath().resolve(setName);
            BasicFileAttributes a = attributes(root);
            if (a.isSymbolicLink() || !a.isDirectory()) {
                throw new RecordingRejected("ROOT", root.toString(), "a raíz debe ser un directorio que non sexa ligazón");
            }
            if (!root.toRealPath().equals(root)) {
                throw new RecordingRejected("ROOT", root.toString(), "a ruta real da raíz non coincide coa esperada: "
                        + root.toRealPath());
            }
            return root;
        } catch (IOException e) {
            throw new RecordingRejected("ROOT", base + "/" + setName, "non se pode resolver a raíz: " + e, e);
        }
    }

    /** Fase 1: nomes e tamaños dos ficheiros da raíz, sen ler ningún contido. */
    private static Map<String, Long> listFlat(Path root) {
        Map<String, Long> out = new TreeMap<>();
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(root)) {
            for (Path p : ds) {
                String name = p.getFileName().toString();
                BasicFileAttributes a = attributes(p);
                if (a.isSymbolicLink()) {
                    throw new RecordingRejected("PATH_LINK", name, "ligazón simbólica no conxunto");
                }
                if (a.isDirectory() && a.isOther()) {
                    // Windows: unha junction (punto de reanálise) é directorio e "outro" á vez para Java.
                    throw new RecordingRejected("PATH_LINK", name, "punto de reanálise (junction) no conxunto");
                }
                if (a.isDirectory()) {
                    throw new RecordingRejected("PATH_SUBDIRECTORY", name, "o conxunto non admite subdirectorios");
                }
                if (!a.isRegularFile()) {
                    throw new RecordingRejected("PATH_NOT_REGULAR", name, "non é un ficheiro regular");
                }
                if (!RecordingFormat.FILE_NAME.matcher(name).matches()) {
                    throw new RecordingRejected("PATH_NAME", name, "nome de ficheiro non admitido");
                }
                if (!p.toRealPath().equals(root.resolve(name))) {
                    throw new RecordingRejected("PATH_LINK", name, "a ruta real non coincide coa esperada: "
                            + p.toRealPath());
                }
                out.put(name, a.size());
            }
        } catch (IOException e) {
            throw new RecordingRejected("PATH_IO", root.toString(), "non se pode listar a raíz: " + e, e);
        }
        return out;
    }

    private static BasicFileAttributes attributes(Path p) throws IOException {
        return Files.readAttributes(p, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
    }

    // --- Fase 2 ----------------------------------------------------------------------------------------------------

    private static Recording read(Path root, String envelopeName, Map<String, Long> files, Set<String> referenced) {
        if (files.get(envelopeName) > RecordingFormat.MAX_ENVELOPE_BYTES) {
            throw new RecordingRejected("ENVELOPE_TOO_LARGE", envelopeName, "o sobre supera "
                    + RecordingFormat.MAX_ENVELOPE_BYTES + " bytes");
        }
        byte[] envelopeBytes = readBounded(root.resolve(envelopeName), RecordingFormat.MAX_ENVELOPE_BYTES,
                "ENVELOPE_TOO_LARGE", envelopeName);
        HashValue envelopeHash = Sha256.of(envelopeBytes);
        RecordingFormat.Envelope e = RecordingFormat.parseEnvelope(envelopeBytes, envelopeName);
        if (!(e.recordingId() + RecordingFormat.ENVELOPE_SUFFIX).equals(envelopeName)) {
            throw new RecordingRejected("RECORDING_ID_FILE", envelopeName, "o identificador " + e.recordingId()
                    + " non corresponde ao nome do sobre");
        }

        RawArtifact received;
        HashValue payloadHash = null;
        if (e.payload() == null) {
            received = RawArtifact.of(RecordingFormat.EMPTY_MEDIA_TYPE, new byte[0]);
        } else {
            String file = e.payload().file();
            Long size = files.get(file);
            if (size == null || file.endsWith(RecordingFormat.ENVELOPE_SUFFIX) || IGNORED.contains(file)) {
                throw new RecordingRejected("PAYLOAD_UNKNOWN", envelopeName, "o contido " + file
                        + " non é un ficheiro de contido validado do conxunto");
            }
            if (!referenced.add(file)) {
                throw new RecordingRejected("PAYLOAD_SHARED", envelopeName, "o contido " + file
                        + " xa o cita outra gravación");
            }
            if (size > RecordingFormat.MAX_PAYLOAD_BYTES) {
                throw new RecordingRejected("PAYLOAD_TOO_LARGE", file, "o contido supera "
                        + RecordingFormat.MAX_PAYLOAD_BYTES + " bytes");
            }
            byte[] bytes = readBounded(root.resolve(file), RecordingFormat.MAX_PAYLOAD_BYTES, "PAYLOAD_TOO_LARGE",
                    file);
            HashValue actual = Sha256.of(bytes);
            if (!actual.equals(e.payload().sha256())) {
                throw new RecordingRejected("PAYLOAD_HASH", file, "o hash do contido (" + actual
                        + ") non coincide co declarado (" + e.payload().sha256() + ")");
            }
            if (bytes.length == 0 && e.outcome() == RecordingFormat.Outcome.TRANSPORT_FAILED
                    && e.delivery() != DeliveryState.INTERRUPTED_DURING_RESPONSE) {
                // Nun fallo indeterminado, un contido declarado indica que se recibiu algo: polo menos un byte.
                // C5a: unha resposta interrompida pode non ter recibido ningún byte. O seu contido declarado
                // (obrigatorio, PAYLOAD_REQUIRED) pode estar baleiro e reprodúcese como artefacto baleiro.
                throw new RecordingRejected("PAYLOAD_EMPTY", file, "un fallo con contido declarado debe ter bytes recibidos");
            }
            received = RawArtifact.of(e.payload().mediaType(), bytes);
            payloadHash = actual;
        }
        RecordingFormat.DecodedResult decoded = null;
        if (e.outcome() == RecordingFormat.Outcome.RESPONDED) {
            decoded = RecordingFormat.decodeResult(received.bytes(), e.payload().file());
        }
        return new Recording(e.recordingId(), envelopeHash, e.assumptions(), e.operation(), e.parameters(),
                e.channel(), e.sentText(), e.outcome(), received, payloadHash, decoded, e.delivery(), e.failureCode(),
                e.failureMessage());
    }

    private static byte[] readBounded(Path p, long max, String rule, String source) {
        Set<OpenOption> options = Set.of(StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS);
        try (SeekableByteChannel ch = Files.newByteChannel(p, options)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ByteBuffer buf = ByteBuffer.allocate(8192);
            long total = 0;
            int n;
            while ((n = ch.read(buf)) != -1) {
                total += n;
                if (total > max) {
                    throw new RecordingRejected(rule, source, "supera " + max + " bytes durante a lectura");
                }
                out.write(buf.array(), 0, n);
                buf.clear();
            }
            return out.toByteArray();
        } catch (IOException e) {
            throw new RecordingRejected("PATH_IO", source, "non se pode ler: " + e, e);
        }
    }

    // --- Comprobacións do conxunto ---------------------------------------------------------------------------------

    private static void checkSet(List<Recording> recordings) {
        Map<RecordingSet.Key, String> keys = new HashMap<>();
        Map<String, Assumption> assumptions = new HashMap<>();
        for (Recording r : recordings) {
            String previous = keys.put(new RecordingSet.Key(r.operation().id(), r.parameters()), r.recordingId());
            if (previous != null) {
                throw new RecordingRejected("DUPLICATE_KEY", r.recordingId(), "a mesma operación e parámetros xa os grava "
                        + previous);
            }
            for (Assumption a : r.assumptions()) {
                Assumption other = assumptions.putIfAbsent(a.id(), a);
                if (other != null && !other.equals(a)) {
                    // Anticipa a regra de SnapshotBuilder: un suposto non pode ter dous enunciados.
                    throw new RecordingRejected("ASSUMPTION_CONFLICT", r.recordingId(), "o suposto " + a.id()
                            + " ten outro enunciado noutra gravación");
                }
            }
        }
    }
}
