package ibmi.intelligence.domain.snapshot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

import ibmi.intelligence.domain.TestSnapshots;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Validación automática coa implementación independente en Node ({@code scripts/canon-v1-independent.js}).
 * Lanza un proceso local {@code node}, sen rede. Para cada fixture comproba que Node:
 * <ul>
 *   <li>considera canónico, byte a byte, o JSON de contido producido por Java, e calcula o mesmo content_hash;</li>
 *   <li>recalcula os mesmos identificadores de evidencias, diagnósticos e encarnacións;</li>
 *   <li>calcula o mesmo manifest_hash sobre o manifesto.</li>
 * </ul>
 * Se Node non está instalado, o test falla con instrucións. Non se omite en silencio: omitilo con
 * {@code -Dcanon.node.skip=true} queda rexistrado como omisión explícita.
 */
class NodeIndependentCanonTest {
    @TempDir
    Path dir;

    private static Path script() {
        return Path.of(System.getProperty("user.dir")).resolve("../../../scripts/canon-v1-independent.js").normalize();
    }

    private static String node(Path workDir, String... args) throws IOException, InterruptedException {
        List<String> cmd = new java.util.ArrayList<>(List.of("node", script().toString()));
        cmd.addAll(List.of(args));
        Process p;
        try {
            p = new ProcessBuilder(cmd).directory(workDir.toFile()).redirectErrorStream(true).start();
        } catch (IOException e) {
            fail("Non se puido executar 'node'. Instala Node.js ou executa con -Dcanon.node.skip=true (omisión explícita): " + e);
            return null;
        }
        if (!p.waitFor(60, TimeUnit.SECONDS)) {
            p.destroyForcibly();
            fail("node non rematou en 60 s");
        }
        String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8).strip();
        assertEquals(0, p.exitValue(), "node devolveu erro: " + out);
        return out;
    }

    @Test
    void nodeAgreesWithJavaOnAllFixtures() throws Exception {
        org.junit.jupiter.api.Assumptions.assumeFalse(Boolean.getBoolean("canon.node.skip"),
                "Comprobación independente con Node omitida explicitamente (-Dcanon.node.skip=true)");
        Snapshot[] fixtures = {
            TestSnapshots.standard("snap-1", "run-1", CanonicalContentGoldenTest.T),
            TestSnapshots.extended("snap-e", "run-e", CanonicalContentGoldenTest.T),
            TestSnapshots.abortedUnconfirmed("snap-u", "run-u", CanonicalContentGoldenTest.T)
        };
        for (int i = 0; i < fixtures.length; i++) {
            Snapshot s = fixtures[i];
            Path content = dir.resolve("content-" + i + ".json");
            Path manifest = dir.resolve("manifest-" + i + ".json");
            Files.write(content, SnapshotCanonicalForm.contentJson(s.data()).getBytes(StandardCharsets.UTF_8));
            Files.write(manifest, s.manifestJson().getBytes(StandardCharsets.UTF_8));
            assertEquals(s.contentHash().hex(), node(dir, "verify-content", content.toString()));
            assertEquals(s.manifestHash().hex(), node(dir, "file", manifest.toString(), "MANIFEST-V1"));
        }
    }
}
