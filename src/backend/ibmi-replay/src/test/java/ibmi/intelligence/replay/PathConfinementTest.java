package ibmi.intelligence.replay;

import static ibmi.intelligence.replay.ReplayFixtures.SIMPLE_RESULT;
import static ibmi.intelligence.replay.ReplayFixtures.singleSet;
import static ibmi.intelligence.replay.ReplayFixtures.sysidEnvelope;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Confinamento conservador das rutas do cargador (§B.5). Non é unha fronteira de seguridade: os tests comproban que
 * os erros habituais nun conxunto de proba (rutas que escapan, ligazóns, ficheiros inesperados) rexeitan o conxunto
 * antes de ler ningún contido.
 */
class PathConfinementTest {
    private static final boolean WINDOWS = System.getProperty("os.name").toLowerCase().contains("win");

    @TempDir
    Path tmp;

    private Path base() throws IOException {
        return Files.createDirectories(tmp.resolve("synthetic"));
    }

    private static String rule(Path base, String setName) {
        return assertThrows(RecordingRejected.class, () -> RecordingLoader.load(base, setName)).rule();
    }

    @ParameterizedTest
    @ValueSource(strings = {"..", ".", "../replay-c3", "a/b", "a\\b", "/abs", "C:", "C:\\x", ".hidden", "", "set name",
            "set:stream"})
    void setNameMustBeASimpleName(String setName) throws IOException {
        assertEquals("SET_NAME", rule(base(), setName));
    }

    @Test
    void baseMustBeAnExistingDirectory() throws IOException {
        assertEquals("BASE", rule(tmp.resolve("missing"), "x"));
        Path file = Files.writeString(tmp.resolve("file"), "x");
        assertEquals("BASE", rule(file, "x"));
    }

    @Test
    void rootMustExistAndBeADirectory() throws IOException {
        Path base = base();
        assertEquals("ROOT", rule(base, "missing"));
        Files.writeString(base.resolve("afile"), "x");
        assertEquals("ROOT", rule(base, "afile"));
    }

    @Test
    void subdirectoriesAndUnsupportedNamesAreRejected() throws IOException {
        Path base = base();
        Path sub = singleSet(base, "sub", sysidEnvelope("r.json", SIMPLE_RESULT), "r.json", SIMPLE_RESULT);
        Files.createDirectories(sub.resolve("nested"));
        assertEquals("PATH_SUBDIRECTORY", rule(base, "sub"));

        Path names = singleSet(base, "names", sysidEnvelope("r.json", SIMPLE_RESULT), "r.json", SIMPLE_RESULT);
        Files.writeString(names.resolve("bad name.json"), "x");
        assertEquals("PATH_NAME", rule(base, "names"));

        Path hidden = singleSet(base, "hidden", sysidEnvelope("r.json", SIMPLE_RESULT), "r.json", SIMPLE_RESULT);
        Files.writeString(hidden.resolve(".gitattributes"), "x");
        assertEquals("PATH_NAME", rule(base, "hidden"));
    }

    @Test
    void pathsAreValidatedBeforeAnyContentIsRead() throws IOException {
        // O sobre non é JSON. Se se lese antes de validar as rutas, a regra sería JSON_SYNTAX.
        Path base = base();
        Path dir = base.resolve("order");
        Files.createDirectories(dir.resolve("nested"));
        Files.writeString(dir.resolve("sysid.rec.json"), "isto non é JSON");
        assertEquals("PATH_SUBDIRECTORY", rule(base, "order"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"../r.json", "..", "sub/r.json", "sub\\r.json", "C:r.json", "r.json:stream", "/r.json",
            ".r.json"})
    void payloadReferencesMustBeSimpleNamesOfTheSet(String file) throws IOException {
        Path base = base();
        Files.write(base.resolve("r.json"), SIMPLE_RESULT); // fóra do conxunto, na base
        String envelope = sysidEnvelope("r.json", SIMPLE_RESULT).replace("\"file\":\"r.json\"",
                "\"file\":\"" + file.replace("\\", "\\\\") + "\"");
        singleSet(base, "ref", envelope, null, null);
        assertEquals("PAYLOAD_FILE_NAME", rule(base, "ref"));
    }

    @Test
    void symbolicLinksAreRejectedAsEntriesAndAsRoot() throws IOException {
        Path base = base();
        Path outside = Files.write(tmp.resolve("outside.json"), SIMPLE_RESULT);
        Path dir = singleSet(base, "links", sysidEnvelope("r.json", SIMPLE_RESULT), null, null);
        try {
            Files.createSymbolicLink(dir.resolve("r.json"), outside);
        } catch (FileSystemException | UnsupportedOperationException e) {
            Assumptions.abort("Este sistema non permite crear ligazóns simbólicas sen privilexios: " + e);
        }
        assertEquals("PATH_LINK", rule(base, "links"));

        Path real = singleSet(tmp, "realset", sysidEnvelope("r.json", SIMPLE_RESULT), "r.json", SIMPLE_RESULT);
        Files.createSymbolicLink(base.resolve("linkedroot"), real);
        assertEquals("ROOT", rule(base, "linkedroot"));
    }

    /** Windows: as junctions (puntos de reanálise) non requiren privilexios e non son ligazóns simbólicas para Java. */
    @Test
    void windowsJunctionsAreRejectedAsEntriesAndAsRoot() throws Exception {
        Assumptions.assumeTrue(WINDOWS, "As junctions só existen en Windows");
        Path base = base();
        Path real = singleSet(tmp, "realset", sysidEnvelope("r.json", SIMPLE_RESULT), "r.json", SIMPLE_RESULT);
        Path rootJunction = base.resolve("junctionroot");
        Path dir = singleSet(base, "withjunction", sysidEnvelope("r.json", SIMPLE_RESULT), "r.json", SIMPLE_RESULT);
        Path entryJunction = dir.resolve("j");
        try {
            junction(rootJunction, real);
            assertEquals("ROOT", rule(base, "junctionroot"));
            junction(entryJunction, real);
            assertEquals("PATH_LINK", rule(base, "withjunction"));
        } finally {
            // Bórrase a junction (non o destino): @TempDir non pode borrala por si só.
            Files.deleteIfExists(rootJunction);
            Files.deleteIfExists(entryJunction);
        }
    }

    private static void junction(Path link, Path target) throws Exception {
        Process p = new ProcessBuilder(List.of("cmd", "/c", "mklink", "/J", link.toString(), target.toString()))
                .redirectErrorStream(true).start();
        String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(p.waitFor(30, TimeUnit.SECONDS), "mklink non rematou");
        Assumptions.assumeTrue(p.exitValue() == 0 && Files.exists(link), "non se puido crear a junction: " + out);
    }
}
