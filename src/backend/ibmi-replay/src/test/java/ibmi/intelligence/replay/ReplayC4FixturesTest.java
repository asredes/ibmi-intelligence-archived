package ibmi.intelligence.replay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import ibmi.intelligence.domain.hash.Sha256;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * C4e, D-C4-8: integridade das gravacións {@code replay-c4}. O xerador ({@code scripts/generate-replay-c4.js
 * --check}) comproba que o disco coincide co script; Java recalcula os hashes de SHA256SUMS; o cargador de C3 valida
 * o conxunto. {@code -Dcanon.node.skip=true} queda rexistrado como omisión explícita do test con Node, como en
 * NodeIndependentCanonTest (Etapa B); sen esa propiedade, a falta de Node é un fallo, non unha omisión.
 */
class ReplayC4FixturesTest {
    private static Path set() {
        return ReplayFixtures.syntheticBase().resolve("replay-c4");
    }

    private static Path generator() {
        return Path.of(System.getProperty("user.dir")).resolve("../../../scripts/generate-replay-c4.js").normalize();
    }

    @Test
    void theGeneratorCheckConfirmsTheFixturesMatchTheScript() throws Exception {
        Assumptions.assumeFalse(Boolean.getBoolean("canon.node.skip"),
                "Comprobación do xerador con Node omitida explicitamente (-Dcanon.node.skip=true)");
        assertTrue(Files.isRegularFile(generator()), "falta " + generator());
        Process p;
        try {
            p = new ProcessBuilder(List.of("node", generator().toString(), "--check")).redirectErrorStream(true).start();
        } catch (IOException e) {
            fail("Non se puido executar 'node'. Instala Node.js ou executa con -Dcanon.node.skip=true (omisión explícita): " + e);
            return;
        }
        String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(p.waitFor(60, TimeUnit.SECONDS), "node non rematou");
        assertEquals(0, p.exitValue(), out);
        assertTrue(out.startsWith("CHECK OK"), out);
    }

    @Test
    void sha256sumsMatchTheBytesAsComputedByJava() throws IOException {
        Map<String, String> sums = new TreeMap<>();
        for (String line : Files.readAllLines(set().resolve(RecordingLoader.CHECKSUMS), StandardCharsets.US_ASCII)) {
            String l = line.strip();
            if (!l.isEmpty()) {
                sums.put(l.substring(64).strip().replaceFirst("^\\*", ""), "sha256:" + l.substring(0, 64));
            }
        }
        Map<String, String> actual = new TreeMap<>();
        try (Stream<Path> s = Files.list(set())) {
            for (Path f : s.toList()) {
                String name = f.getFileName().toString();
                if (!name.equals(RecordingLoader.README) && !name.equals(RecordingLoader.CHECKSUMS)) {
                    actual.put(name, Sha256.of(Files.readAllBytes(f)).toString());
                }
            }
        }
        assertEquals(sums, actual, "todos os ficheiros están en SHA256SUMS e coinciden");
    }

    @Test
    void theLoaderAcceptsTheWholeSetAndTheJsonFilesHaveNoLineBreaks() throws IOException {
        assertEquals(9, RecordingLoader.load(ReplayFixtures.syntheticBase(), "replay-c4").recordings().size());
        try (Stream<Path> s = Files.list(set())) {
            for (Path f : s.filter(x -> x.toString().endsWith(".json")).toList()) {
                byte[] b = Files.readAllBytes(f);
                for (byte x : b) {
                    assertTrue(x != '\n' && x != '\r', f.getFileName() + " ten un salto de liña");
                }
            }
        }
    }
}
