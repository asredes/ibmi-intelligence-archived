package ibmi.intelligence.replay;

import static ibmi.intelligence.replay.ReplayFixtures.SIMPLE_RESULT;
import static ibmi.intelligence.replay.ReplayFixtures.result;
import static ibmi.intelligence.replay.ReplayFixtures.singleSet;
import static ibmi.intelligence.replay.ReplayFixtures.sysidEnvelope;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.application.catalog.operation.OperationKind;
import ibmi.intelligence.domain.hash.Sha256;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Carga estrita (REPLAY-REC-V1 e SYN-RESULT-V1): en cada caso compróbase a regra exacta incumprida. Os conxuntos
 * inválidos créanse en directorios temporais; o do repositorio non se modifica.
 *
 * <p><b>Regras sen test automatizado</b> (C3-R02), polo que non se poden provocar de forma fiable neste contorno:
 * <ul>
 *   <li>{@code PATH_NOT_REGULAR}: require un ficheiro especial (FIFO, dispositivo, socket) dentro do conxunto; en
 *       Windows non se pode crear un sen privilexios nin ferramentas alleas ao proxecto. As junctions, que Java tamén
 *       ve como "outro", rexéitanse antes como {@code PATH_LINK} (PathConfinementTest).</li>
 *   <li>{@code PATH_IO}: require un erro de E/S ao listar ou ler un ficheiro xa validado (permisos denegados, fallo do
 *       disco, bloqueo doutro proceso). Os permisos non se poden retirar de forma portable sen privilexios; en Windows
 *       podería provocarse cun bloqueo de rexión ({@code FileChannel.lock}, obrigatorio nese sistema), pero o test
 *       dependería do comportamento de bloqueos dun só sistema operativo e non se engadiu.</li>
 * </ul>
 */
class RecordingLoaderTest {
    @TempDir
    Path base;

    private RecordingRejected rejected(Path dir) {
        return assertThrows(RecordingRejected.class, () -> RecordingLoader.load(base, dir.getFileName().toString()));
    }

    private void assertRule(String rule, Path dir) {
        RecordingRejected e = rejected(dir);
        assertEquals(rule, e.rule(), e.getMessage());
    }

    @Test
    void theRepositorySetLoadsCompletely() {
        RecordingSet s = ReplayFixtures.repositorySet();
        assertEquals(List.of("fail-interrupted", "fail-no-response", "fail-not-sent", "fail-undetermined", "libraries",
                "objects-synliba-all", "objects-synliba-pgm", "objects-synlibx-all", "sysid", "sysprofile"),
                s.recordings().stream().map(Recording::recordingId).toList());
        assertEquals(EnumSet.allOf(OperationKind.class), s.operations());
        assertTrue(s.fingerprint().startsWith("sha256:"));
    }

    @Test
    void aValidSingleRecordingLoads() throws IOException {
        Path dir = singleSet(base, "ok", sysidEnvelope("r.json", SIMPLE_RESULT), "r.json", SIMPLE_RESULT);
        assertEquals(1, RecordingLoader.load(base, dir.getFileName().toString()).recordings().size());
    }

    // --- Sobre -------------------------------------------------------------------------------------------------------

    static Stream<Arguments> envelopeMutations() {
        return Stream.of(
                Arguments.of("ORIGIN_NOT_SYNTHETIC", (UnaryOperator<String>) s -> s.replace("\"SYNTHETIC\"", "\"REAL\"")),
                Arguments.of("ASSUMPTIONS_MISSING", (UnaryOperator<String>) s -> s.replace(
                        "[{\"id\":\"PV-SYN-T\",\"statement\":\"SINTÉTICO: test\"}]", "[]")),
                Arguments.of("ASSUMPTION_INVALID", (UnaryOperator<String>) s -> s.replace("PV-SYN-T", "SYN-T")),
                Arguments.of("ASSUMPTION_REPEATED", (UnaryOperator<String>) s -> s.replace(
                        "{\"id\":\"PV-SYN-T\",\"statement\":\"SINTÉTICO: test\"}",
                        "{\"id\":\"PV-SYN-T\",\"statement\":\"SINTÉTICO: test\"},{\"id\":\"PV-SYN-T\",\"statement\":\"x\"}")),
                Arguments.of("UNKNOWN_FIELD", (UnaryOperator<String>) s -> s.replace("{\"format\"", "{\"extra\":\"x\",\"format\"")),
                Arguments.of("MISSING_FIELD", (UnaryOperator<String>) s -> s.replace("\"channel\":\"REPLAY\",", "")),
                Arguments.of("FORMAT_VERSION", (UnaryOperator<String>) s -> s.replace("REPLAY-REC-V1", "REPLAY-REC-V2")),
                Arguments.of("JSON_SYNTAX", (UnaryOperator<String>) s -> s.replace("{\"format\"", "{\"channel\":\"X\",\"format\"")),
                Arguments.of("JSON_NUMBER", (UnaryOperator<String>) s -> s.replace("\"channel\":\"REPLAY\"", "\"channel\":1")),
                Arguments.of("JSON_BOOLEAN", (UnaryOperator<String>) s -> s.replace("\"channel\":\"REPLAY\"", "\"channel\":true")),
                Arguments.of("JSON_SYNTAX", (UnaryOperator<String>) s -> s + "{}"),
                Arguments.of("JSON_SYNTAX", (UnaryOperator<String>) s -> s.replace("\"channel\"", "'channel'")),
                Arguments.of("OPERATION", (UnaryOperator<String>) s -> s.replace("CATALOG.SYSTEM_IDENTITY/1", "CATALOG.SYSTEM_IDENTITY/2")),
                Arguments.of("PARAMETERS", (UnaryOperator<String>) s -> s.replace("\"parameters\":{}", "\"parameters\":{\"library\":\"SYNLIBA\"}")),
                Arguments.of("RECORDING_ID_FILE", (UnaryOperator<String>) s -> s.replace("\"recordingId\":\"sysid\"", "\"recordingId\":\"other\"")),
                Arguments.of("RECORDING_ID", (UnaryOperator<String>) s -> s.replace("\"recordingId\":\"sysid\"", "\"recordingId\":\"sys id\"")),
                Arguments.of("OUTCOME", (UnaryOperator<String>) s -> s.replace("\"RESPONDED\"", "\"OK\"")),
                Arguments.of("FIELD_BLANK", (UnaryOperator<String>) s -> s.replace("\"sentText\":\"SINTÉTICO\"", "\"sentText\":\" \"")),
                Arguments.of("FIELD_TYPE", (UnaryOperator<String>) s -> s.replaceFirst("\"payload\":\\{.*}}$", "\"payload\":null}")),
                Arguments.of("PAYLOAD_REQUIRED", (UnaryOperator<String>) s -> s.replaceFirst(",\"payload\":\\{.*}}$", "}")),
                Arguments.of("TRANSPORT_FIELDS", (UnaryOperator<String>) s -> s.replaceFirst("}$",
                        ",\"transport\":{\"delivery\":\"NOT_SENT\",\"localReport\":{\"code\":\"C\",\"message\":\"M\"}}}")),
                Arguments.of("PAYLOAD_MEDIA_TYPE", (UnaryOperator<String>) s -> s.replace("application/json", "text/plain")),
                Arguments.of("PAYLOAD_HASH_SYNTAX", (UnaryOperator<String>) s -> s.replaceFirst("sha256:[0-9a-f]+", "sha256:XYZ")),
                Arguments.of("PAYLOAD_HASH", (UnaryOperator<String>) s -> s.replaceFirst("sha256:[0-9a-f]+",
                        Sha256.of(new byte[] {1}).toString())));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("envelopeMutations")
    void envelopeRulesRejectTheSet(String rule, UnaryOperator<String> mutation) throws IOException {
        String valid = sysidEnvelope("r.json", SIMPLE_RESULT);
        String mutated = mutation.apply(valid);
        assertTrue(!mutated.equals(valid), "a mutación debe cambiar o sobre");
        assertRule(rule, singleSet(base, "m", mutated, "r.json", SIMPLE_RESULT));
    }

    @Test
    void theRootValueMustBeAnObject() throws IOException {
        // Sobre cuxo valor raíz é unha lista (JSON válido, forma incorrecta).
        assertRule("JSON_SHAPE", singleSet(base, "rootlist", "[" + sysidEnvelope("r.json", SIMPLE_RESULT) + "]",
                "r.json", SIMPLE_RESULT));
        // Contido SYN-RESULT-V1 cuxo valor raíz é unha lista.
        byte[] listPayload = ("[" + new String(SIMPLE_RESULT, StandardCharsets.UTF_8) + "]")
                .getBytes(StandardCharsets.UTF_8);
        assertRule("JSON_SHAPE", singleSet(base, "payloadlist", sysidEnvelope("r.json", listPayload), "r.json",
                listPayload));
        // Un valor raíz escalar tamén é JSON válido e tamén se rexeita.
        assertRule("JSON_SHAPE", singleSet(base, "rootstring", "\"x\"", "r.json", SIMPLE_RESULT));
    }

    @Test
    void duplicateKeysAreDetectedByTheStrictParser() throws IOException {
        String dup = sysidEnvelope("r.json", SIMPLE_RESULT).replace("{\"format\"", "{\"channel\":\"X\",\"format\"");
        RecordingRejected e = rejected(singleSet(base, "dup", dup, "r.json", SIMPLE_RESULT));
        assertEquals("JSON_SYNTAX", e.rule());
        assertTrue(e.getMessage().contains("Duplicate field 'channel'"), e.getMessage());
    }

    @Test
    void encodingIsStrictUtf8WithoutBom() throws IOException {
        byte[] env = sysidEnvelope("r.json", SIMPLE_RESULT).getBytes(StandardCharsets.UTF_8);
        Path bom = singleSet(base, "bom", "", "r.json", SIMPLE_RESULT);
        Files.write(bom.resolve("sysid.rec.json"), concat(new byte[] {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF}, env));
        assertRule("JSON_BOM", bom);

        Path bad = singleSet(base, "utf8", "", "r.json", SIMPLE_RESULT);
        byte[] broken = env.clone();
        int i = new String(env, StandardCharsets.UTF_8).indexOf("SINTÉTICO: test");
        broken[i + "SINT".length()] = (byte) 0xC3; // inicio de secuencia de 2 bytes...
        broken[i + "SINT".length() + 1] = (byte) 0x28; // ...cun byte de continuación non válido
        Files.write(bad.resolve("sysid.rec.json"), broken);
        assertRule("JSON_UTF8", bad);
    }

    // --- Contido SYN-RESULT-V1 -------------------------------------------------------------------------------------

    static Stream<Arguments> resultMutations() {
        return Stream.of(
                Arguments.of("JSON_NUMBER", "\"columns\":[{\"name\":\"C\",\"type\":null}],\"rows\":[[1]]"),
                Arguments.of("JSON_NUMBER", "\"columns\":[{\"name\":\"C\",\"type\":null}],\"rows\":[[1.5]]"),
                Arguments.of("JSON_BOOLEAN", "\"columns\":[{\"name\":\"C\",\"type\":null}],\"rows\":[[false]]"),
                Arguments.of("RESULT_CELL", "\"columns\":[{\"name\":\"C\",\"type\":null}],\"rows\":[[[\"x\"]]]"),
                Arguments.of("RESULT_ROW", "\"columns\":[{\"name\":\"C\",\"type\":null}],\"rows\":[[\"x\",\"y\"]]"),
                Arguments.of("RESULT_ROW", "\"columns\":[{\"name\":\"C\",\"type\":null}],\"rows\":[\"x\"]"),
                Arguments.of("UNKNOWN_FIELD", "\"columns\":[{\"name\":\"C\",\"type\":null,\"width\":\"1\"}],\"rows\":[]"),
                Arguments.of("MISSING_FIELD", "\"columns\":[{\"name\":\"C\"}],\"rows\":[]"));
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("resultMutations")
    void resultRulesRejectTheSet(String rule, String columnsAndRows) throws IOException {
        byte[] payload = result(columnsAndRows);
        assertRule(rule, singleSet(base, "r", sysidEnvelope("r.json", payload), "r.json", payload));
    }

    @Test
    void resultHeaderRulesRejectTheSet() throws IOException {
        String ok = new String(SIMPLE_RESULT, StandardCharsets.UTF_8);
        List<String[]> cases = List.of(
                new String[] {"RESULT_SQLCODE", ok.replace("\"sqlCode\":\"0\"", "\"sqlCode\":\"12a\"")},
                new String[] {"JSON_NUMBER", ok.replace("\"sqlCode\":\"0\"", "\"sqlCode\":0")},
                new String[] {"RESULT_FORMAT", ok.replace("SYN-RESULT-V1", "SYN-RESULT-V2")},
                new String[] {"RESULT_CODE_KIND", ok.replace("\"warnings\":[]",
                        "\"warnings\":[{\"codeKind\":\"TOOL\",\"code\":\"X\",\"message\":\"m\"}]")},
                new String[] {"RESULT_CODE_KIND", ok.replace("\"errors\":[]",
                        "\"errors\":[{\"codeKind\":\"OTHER\",\"code\":\"X\",\"message\":\"m\"}]")});
        int n = 0;
        for (String[] c : cases) {
            byte[] payload = c[1].getBytes(StandardCharsets.UTF_8);
            assertRule(c[0], singleSet(base, "h" + n++, sysidEnvelope("r.json", payload), "r.json", payload));
        }
    }

    // --- Fallos de transporte (§B.7) -------------------------------------------------------------------------------

    private static String failure(String delivery, String payloadJson) {
        return "{\"format\":\"REPLAY-REC-V1\",\"recordingId\":\"sysid\",\"origin\":\"SYNTHETIC\","
                + "\"assumptions\":[{\"id\":\"PV-SYN-T\",\"statement\":\"SINTÉTICO: test\"}],"
                + "\"operation\":\"CATALOG.SYSTEM_IDENTITY/1\",\"parameters\":{},\"channel\":\"REPLAY\","
                + "\"sentText\":\"SINTÉTICO\",\"outcome\":\"TRANSPORT_FAILED\"" + payloadJson
                + ",\"transport\":{\"delivery\":\"" + delivery + "\",\"localReport\":{\"code\":\"C\",\"message\":\"M\"}}}";
    }

    private static String payloadRef(String file, byte[] bytes) {
        return ",\"payload\":{\"file\":\"" + file + "\",\"mediaType\":\"application/octet-stream\",\"sha256\":\""
                + Sha256.of(bytes) + "\"}";
    }

    @Test
    void transportFailureRulesFollowTheDeliveryState() throws IOException {
        byte[] partial = "{\"rows\":[[\"SYN".getBytes(StandardCharsets.UTF_8);
        assertRule("PAYLOAD_FORBIDDEN", singleSet(base, "t1", failure("NOT_SENT", payloadRef("p.bin", partial)),
                "p.bin", partial));
        assertRule("PAYLOAD_FORBIDDEN", singleSet(base, "t2", failure("SENT_NO_RESPONSE", payloadRef("p.bin", partial)),
                "p.bin", partial));
        assertRule("PAYLOAD_REQUIRED", singleSet(base, "t3", failure("INTERRUPTED_DURING_RESPONSE", ""), null, null));
        // C5a: un contido declarado de cero bytes só se admite cando a resposta se interrompeu (caso válido, abaixo).
        assertRule("PAYLOAD_EMPTY", singleSet(base, "t5", failure("UNDETERMINED", payloadRef("p.bin", new byte[0])),
                "p.bin", new byte[0]));
        assertRule("DELIVERY", singleSet(base, "t6", failure("LOST", ""), null, null));
        assertRule("TRANSPORT_FIELDS", singleSet(base, "t7", failure("NOT_SENT", "").replaceFirst(
                ",\"transport\":.*}$", "}"), null, null));
        // Os casos válidos cargan: sen contido (NOT_SENT, SENT_NO_RESPONSE, UNDETERMINED) e con bytes parciais.
        for (String d : List.of("NOT_SENT", "SENT_NO_RESPONSE", "UNDETERMINED")) {
            Path ok = singleSet(base, "ok-" + d, failure(d, ""), null, null);
            assertEquals(1, RecordingLoader.load(base, ok.getFileName().toString()).recordings().size());
        }
        Path ok = singleSet(base, "ok-int", failure("INTERRUPTED_DURING_RESPONSE", payloadRef("p.bin", partial)),
                "p.bin", partial);
        assertEquals(1, RecordingLoader.load(base, ok.getFileName().toString()).recordings().size());
        // C5a: interrompida antes de recibir ningún byte. O contido declarado (obrigatorio) carga baleiro.
        Path okEmpty = singleSet(base, "ok-int-0", failure("INTERRUPTED_DURING_RESPONSE",
                payloadRef("p.bin", new byte[0])), "p.bin", new byte[0]);
        Recording r = RecordingLoader.load(base, okEmpty.getFileName().toString()).recordings().get(0);
        assertEquals(0, r.received().size());
        assertEquals(Sha256.of(new byte[0]), r.payloadHash());
        // O hash segue comprobándose tamén con cero bytes.
        assertRule("PAYLOAD_HASH", singleSet(base, "t4", failure("INTERRUPTED_DURING_RESPONSE",
                payloadRef("p.bin", partial)), "p.bin", new byte[0]));
    }

    // --- Regras do conxunto ----------------------------------------------------------------------------------------

    @Test
    void setRulesRejectTheWholeSet() throws IOException {
        // Mesma operación e parámetros en dúas gravacións.
        Path dup = singleSet(base, "dupkey", sysidEnvelope("r.json", SIMPLE_RESULT), "r.json", SIMPLE_RESULT);
        Files.write(dup.resolve("r2.json"), SIMPLE_RESULT);
        Files.writeString(dup.resolve("sysid2.rec.json"), sysidEnvelope("r2.json", SIMPLE_RESULT)
                .replace("\"recordingId\":\"sysid\"", "\"recordingId\":\"sysid2\""));
        assertRule("DUPLICATE_KEY", dup);

        // O mesmo suposto con dous enunciados en gravacións distintas.
        Path conflict = singleSet(base, "conflict", sysidEnvelope("r.json", SIMPLE_RESULT), "r.json", SIMPLE_RESULT);
        Files.write(conflict.resolve("r2.json"), SIMPLE_RESULT);
        Files.writeString(conflict.resolve("prof.rec.json"), sysidEnvelope("r2.json", SIMPLE_RESULT)
                .replace("\"recordingId\":\"sysid\"", "\"recordingId\":\"prof\"")
                .replace("CATALOG.SYSTEM_IDENTITY/1", "CATALOG.SYSTEM_PROFILE/1")
                .replace("SINTÉTICO: test", "SINTÉTICO: outro enunciado"));
        assertRule("ASSUMPTION_CONFLICT", conflict);

        // Un ficheiro que ningunha gravación cita.
        Path stray = singleSet(base, "stray", sysidEnvelope("r.json", SIMPLE_RESULT), "r.json", SIMPLE_RESULT);
        Files.write(stray.resolve("orphan.json"), SIMPLE_RESULT);
        assertRule("FILE_UNREFERENCED", stray);

        // Dous sobres que citan o mesmo contido.
        Path shared = singleSet(base, "shared", sysidEnvelope("r.json", SIMPLE_RESULT), "r.json", SIMPLE_RESULT);
        Files.writeString(shared.resolve("prof.rec.json"), sysidEnvelope("r.json", SIMPLE_RESULT)
                .replace("\"recordingId\":\"sysid\"", "\"recordingId\":\"prof\"")
                .replace("CATALOG.SYSTEM_IDENTITY/1", "CATALOG.SYSTEM_PROFILE/1"));
        assertRule("PAYLOAD_SHARED", shared);

        // Un contido que é un ficheiro ignorado (README.md) ou un sobre.
        Path readme = singleSet(base, "readme", sysidEnvelope(RecordingLoader.README, SIMPLE_RESULT), RecordingLoader.README,
                SIMPLE_RESULT);
        assertRule("PAYLOAD_UNKNOWN", readme);
        Path env = singleSet(base, "envref", sysidEnvelope("sysid.rec.json", SIMPLE_RESULT), null, null);
        assertRule("PAYLOAD_FILE_NAME", env);
        // Contido inexistente.
        assertRule("PAYLOAD_UNKNOWN", singleSet(base, "missing", sysidEnvelope("r.json", SIMPLE_RESULT), null, null));

        // Conxunto sen gravacións.
        Path empty = base.resolve("empty");
        Files.createDirectories(empty);
        Files.writeString(empty.resolve(RecordingLoader.README), "x");
        assertRule("SET_EMPTY", empty);
    }

    @Test
    void sizeLimitsAreCheckedBeforeReading() throws IOException {
        // O sobre non é JSON: se se lese, a regra sería JSON_SYNTAX. O tamaño compróbase antes.
        Path big = base.resolve("bigenv");
        Files.createDirectories(big);
        Files.write(big.resolve("sysid.rec.json"), new byte[(int) RecordingFormat.MAX_ENVELOPE_BYTES + 1]);
        assertRule("ENVELOPE_TOO_LARGE", big);
        // Exactamente no límite non se rexeita polo tamaño: só espazos, falla despois como documento JSON baleiro.
        Path limit = base.resolve("limitenv");
        Files.createDirectories(limit);
        byte[] spaces = new byte[(int) RecordingFormat.MAX_ENVELOPE_BYTES];
        java.util.Arrays.fill(spaces, (byte) ' ');
        Files.write(limit.resolve("sysid.rec.json"), spaces);
        assertRule("JSON_SYNTAX", limit);

        byte[] hugePayload = new byte[(int) RecordingFormat.MAX_PAYLOAD_BYTES + 1];
        Path bigPayload = singleSet(base, "bigpay", sysidEnvelope("r.json", SIMPLE_RESULT), "r.json", hugePayload);
        assertRule("PAYLOAD_TOO_LARGE", bigPayload);
    }

    @Test
    void ignoredFilesAreNeverRead() throws IOException {
        // README.md e SHA256SUMS con bytes que non son UTF-8 nin JSON: o conxunto carga igualmente.
        Path dir = singleSet(base, "ign", sysidEnvelope("r.json", SIMPLE_RESULT), "r.json", SIMPLE_RESULT);
        Files.write(dir.resolve(RecordingLoader.README), new byte[] {(byte) 0xFF, 0, (byte) 0xFE});
        Files.write(dir.resolve(RecordingLoader.CHECKSUMS), new byte[] {(byte) 0xFF, 0, (byte) 0xFE});
        assertEquals(1, RecordingLoader.load(base, "ign").recordings().size());
    }

    private static byte[] concat(byte[] a, byte[] b) {
        byte[] out = new byte[a.length + b.length];
        System.arraycopy(a, 0, out, 0, a.length);
        System.arraycopy(b, 0, out, a.length, b.length);
        return out;
    }
}
