package ibmi.intelligence.replay;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import ibmi.intelligence.domain.hash.HashValue;
import ibmi.intelligence.domain.hash.Sha256;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Fidelidade dos bytes, reprodutibilidade e pegada REPLAY-FP-V1.
 *
 * <p>Comprobacións independentes do código Java:
 * <ul>
 *   <li>{@code SHA256SUMS}, calculado con {@code sha256sum} ao crear as gravacións;</li>
 *   <li>un proceso local {@code node} (sen rede) que recalcula os hashes de todos os ficheiros e a pegada a partir
 *       da especificación, con JSON.stringify. {@code -Dcanon.node.skip=true} queda rexistrado como omisión explícita,
 *       como en NodeIndependentCanonTest (Etapa B).</li>
 * </ul>
 */
class FingerprintAndIndependentHashTest {
    @TempDir
    Path tmp;

    @Test
    void twoLoadsGiveTheSameBytesHashesAndFingerprint() {
        RecordingSet a = ReplayFixtures.repositorySet();
        RecordingSet b = ReplayFixtures.repositorySet();
        assertEquals(a.fingerprint(), b.fingerprint());
        for (int i = 0; i < a.recordings().size(); i++) {
            Recording x = a.recordings().get(i);
            Recording y = b.recordings().get(i);
            assertEquals(x.envelopeHash(), y.envelopeHash());
            assertEquals(x.received(), y.received());
            assertArrayEquals(x.received().bytes(), y.received().bytes());
        }
    }

    @Test
    void theFingerprintFollowsTheSpecification() {
        RecordingSet s = ReplayFixtures.repositorySet();
        // Construción literal da forma canónica (sen CanonicalJson): claves ordenadas, sen espazos, valores ASCII.
        StringBuilder json = new StringBuilder("{\"format\":\"REPLAY-FP-V1\",\"recordings\":[");
        for (int i = 0; i < s.recordings().size(); i++) {
            Recording r = s.recordings().get(i);
            json.append(i == 0 ? "" : ",").append("{\"envelopeSha256\":\"").append(r.envelopeHash())
                    .append("\",\"payloadSha256\":").append(r.payloadHash() == null ? "null" : "\"" + r.payloadHash() + "\"")
                    .append(",\"recordingId\":\"").append(r.recordingId()).append("\"}");
        }
        json.append("]}");
        assertEquals(Sha256.of(json.toString().getBytes(StandardCharsets.UTF_8)).toString(), s.fingerprint());
        // As gravacións sen contido levan null.
        assertTrue(json.toString().contains("\"payloadSha256\":null,\"recordingId\":\"fail-not-sent\""));
    }

    @Test
    void anyChangeToAnEnvelopeOrAPayloadChangesTheFingerprintOrIsRejected() throws IOException {
        String original = ReplayFixtures.repositorySet().fingerprint();
        Path base = Files.createDirectories(tmp.resolve("synthetic"));

        // Un byte do sobre (texto enviado): carga e cambia a pegada.
        Path env = ReplayFixtures.copySet(base, "env");
        Path e = env.resolve("sysid.rec.json");
        Files.writeString(e, Files.readString(e).replace("consulta de identidade", "consulta de identidadE"));
        assertNotEquals(original, RecordingLoader.load(base, "env").fingerprint());

        // Un byte do contido sen actualizar o hash declarado: rexéitase.
        Path pay = ReplayFixtures.copySet(base, "pay");
        String content = Files.readString(pay.resolve("sysid.json"));
        // Un só byte distinto ("1" → "2") que deixa o JSON válido.
        byte[] bytes = content.replace("[\"SYNSYS01\",", "[\"SYNSYS02\",").getBytes(StandardCharsets.UTF_8);
        assertNotEquals(content, new String(bytes, StandardCharsets.UTF_8));
        Files.write(pay.resolve("sysid.json"), bytes);
        assertEquals("PAYLOAD_HASH", org.junit.jupiter.api.Assertions.assertThrows(RecordingRejected.class,
                () -> RecordingLoader.load(base, "pay")).rule());

        // O mesmo cambio actualizando o hash declarado: carga e cambia a pegada.
        Path both = ReplayFixtures.copySet(base, "both");
        Files.write(both.resolve("sysid.json"), bytes);
        Path be = both.resolve("sysid.rec.json");
        String declared = Sha256.of(Files.readAllBytes(ReplayFixtures.syntheticBase().resolve(ReplayFixtures.SET)
                .resolve("sysid.json"))).toString();
        Files.writeString(be, Files.readString(be).replace(declared, Sha256.of(bytes).toString()));
        RecordingSet changed = RecordingLoader.load(base, "both");
        assertNotEquals(original, changed.fingerprint());
    }

    // --- Comprobacións independentes ---------------------------------------------------------------------------------

    private static Map<String, String> sha256sums() throws IOException {
        Path f = ReplayFixtures.syntheticBase().resolve(ReplayFixtures.SET).resolve(RecordingLoader.CHECKSUMS);
        Map<String, String> out = new TreeMap<>();
        for (String line : Files.readAllLines(f, StandardCharsets.US_ASCII)) {
            String l = line.strip();
            if (l.isEmpty()) {
                continue;
            }
            // Formato de sha256sum: "<hex>  <nome>" (texto) ou "<hex> *<nome>" (binario).
            String hex = l.substring(0, 64);
            String name = l.substring(64).strip();
            out.put(name.startsWith("*") ? name.substring(1) : name, "sha256:" + hex);
        }
        return out;
    }

    @Test
    void sha256sumAgreesWithTheLoadedBytes() throws IOException {
        Map<String, String> sums = sha256sums();
        Map<String, String> loaded = new TreeMap<>();
        for (Recording r : ReplayFixtures.repositorySet().recordings()) {
            loaded.put(r.recordingId() + RecordingFormat.ENVELOPE_SUFFIX, r.envelopeHash().toString());
            if (r.payloadHash() != null) {
                String file = payloadFile(r);
                loaded.put(file, r.payloadHash().toString());
                assertEquals(HashValue.parse(sums.get(file)), r.received().hash(), file);
            }
        }
        // Todos os ficheiros do conxunto (salvo README.md e SHA256SUMS) están en SHA256SUMS e coinciden.
        assertEquals(sums, loaded);
    }

    /** Nome do ficheiro de contido, lido do sobre (o modelo non o garda: só garda os bytes). */
    private static String payloadFile(Recording r) throws IOException {
        String env = Files.readString(ReplayFixtures.syntheticBase().resolve(ReplayFixtures.SET)
                .resolve(r.recordingId() + RecordingFormat.ENVELOPE_SUFFIX));
        int i = env.indexOf("\"file\":\"") + "\"file\":\"".length();
        return env.substring(i, env.indexOf('"', i));
    }

    private static final String NODE_SCRIPT = String.join("\n",
            "const fs = require('fs'); const path = require('path'); const crypto = require('crypto');",
            "const dir = process.argv[1];",
            "const sha = b => 'sha256:' + crypto.createHash('sha256').update(b).digest('hex');",
            "const files = {}; const recs = [];",
            "for (const f of fs.readdirSync(dir).sort()) {",
            "  if (f === 'README.md' || f === 'SHA256SUMS') continue;",
            "  const b = fs.readFileSync(path.join(dir, f)); files[f] = sha(b);",
            "  if (f.endsWith('.rec.json')) {",
            "    const e = JSON.parse(b.toString('utf8'));",
            "    recs.push({ id: e.recordingId, env: sha(b), pay: e.payload ? sha(fs.readFileSync(path.join(dir, e.payload.file))) : null });",
            "  }",
            "}",
            "recs.sort((a, b) => a.id < b.id ? -1 : a.id > b.id ? 1 : 0);",
            "const fp = JSON.stringify({ format: 'REPLAY-FP-V1', recordings: recs.map(r => ({ envelopeSha256: r.env, payloadSha256: r.pay, recordingId: r.id })) });",
            "for (const f of Object.keys(files)) console.log(f + ' ' + files[f]);",
            "console.log('FINGERPRINT ' + sha(Buffer.from(fp, 'utf8')));");

    @Test
    void nodeComputesTheSameHashesAndFingerprint() throws Exception {
        Assumptions.assumeFalse(Boolean.getBoolean("canon.node.skip"),
                "Comprobación independente con Node omitida explicitamente (-Dcanon.node.skip=true)");
        Path dir = ReplayFixtures.syntheticBase().resolve(ReplayFixtures.SET);
        Process p;
        try {
            p = new ProcessBuilder(List.of("node", "-e", NODE_SCRIPT, dir.toString())).redirectErrorStream(true).start();
        } catch (IOException e) {
            fail("Non se puido executar 'node'. Instala Node.js ou executa con -Dcanon.node.skip=true (omisión explícita): " + e);
            return;
        }
        String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(p.waitFor(60, TimeUnit.SECONDS), "node non rematou");
        assertEquals(0, p.exitValue(), out);

        RecordingSet s = ReplayFixtures.repositorySet();
        List<String> expected = new ArrayList<>();
        for (Map.Entry<String, String> e : sha256sums().entrySet()) {
            expected.add(e.getKey() + " " + e.getValue());
        }
        expected.add("FINGERPRINT " + s.fingerprint());
        assertEquals(expected, out.lines().map(String::strip).filter(l -> !l.isEmpty()).toList());
    }
}
