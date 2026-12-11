package ibmi.intelligence.arch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * C3: gardas de dependencias de ibmi-replay.
 *
 * <ul>
 *   <li>C3-D1: jackson-core 2.21.8 é a única dependencia de Jackson, está permitida só en ibmi-replay e a lista de
 *       permitidas do POM pai non cambia. Compróbase nos POM e no classpath efectivo deste módulo, que inclúe
 *       ibmi-replay e as súas dependencias transitivas.</li>
 *   <li>Dirección das dependencias: dominio, aplicación e persistencia non dependen de ibmi-replay nin de Jackson
 *       (POM e bytecode).</li>
 *   <li>Ningún outro módulo declara clases no paquete de ibmi-replay.</li>
 * </ul>
 * Detecta erros do noso propio build; non é unha fronteira de seguridade.
 */
class ReplayDependencyGuardTest {
    private static final String REPLAY = "ibmi-replay";
    private static final String JACKSON_CORE = "com.fasterxml.jackson.core:jackson-core:2.21.8";
    private static final List<String> CORE_WITHOUT_REPLAY = List.of("ibmi-domain", "ibmi-application",
            "ibmi-persistence-sqlite");

    private static String pom(String module) throws IOException {
        Path base = ProductionModulesScanTest.backend();
        return Files.readString(module == null ? base.resolve("pom.xml") : base.resolve(module).resolve("pom.xml"));
    }

    private static List<String> all(Pattern p, String text) {
        List<String> out = new ArrayList<>();
        Matcher m = p.matcher(text);
        while (m.find()) {
            out.add(m.group(1).trim());
        }
        return out;
    }

    /** Elimina os comentarios XML (o POM pai menciona Jackson nun comentario). */
    private static String withoutComments(String xml) {
        return xml.replaceAll("(?s)<!--.*?-->", "");
    }

    @Test
    void theParentAllowlistIsUnchangedAndDoesNotMentionJackson() throws IOException {
        String parent = withoutComments(pom(null));
        assertEquals(List.of("ibmi.intelligence", "org.xerial:sqlite-jdbc"),
                all(Pattern.compile("<include>([^<]+)</include>"), parent));
        assertFalse(parent.contains("jackson"), "o POM pai non debe declarar nin permitir Jackson");
    }

    @Test
    void onlyIbmiReplayDeclaresJacksonAndOnlyJacksonCore() throws Exception {
        for (String m : ProductionModulesScanTest.reactorModules()) {
            String xml = withoutComments(pom(m));
            if (m.equals(REPLAY)) {
                assertEquals(List.of("com.fasterxml.jackson.core"),
                        all(Pattern.compile("<groupId>(com\\.fasterxml[^<]*)</groupId>"), xml));
                assertEquals(1, all(Pattern.compile("<artifactId>(jackson-[^<]*)</artifactId>"), xml).size());
                assertTrue(xml.contains("<artifactId>jackson-core</artifactId>"));
                assertTrue(xml.contains("<jackson-core.version>2.21.8</jackson-core.version>"));
                assertEquals(List.of(JACKSON_CORE), all(Pattern.compile("<include>([^<]+)</include>"), xml));
                assertTrue(xml.contains("<includes combine.children=\"append\">"),
                        "a entrada debe engadirse á lista herdada, non substituíla");
            } else {
                assertFalse(xml.toLowerCase().contains("jackson"), m + " non pode declarar Jackson");
            }
        }
    }

    @Test
    void theEffectiveClasspathHasExactlyJacksonCore2218AndNoDatabind() throws Exception {
        List<String> jackson = new ArrayList<>();
        for (String entry : System.getProperty("java.class.path").split(Pattern.quote(File.pathSeparator))) {
            String name = Path.of(entry).getFileName().toString();
            if (name.toLowerCase().contains("jackson")) {
                jackson.add(name);
            }
        }
        assertEquals(List.of("jackson-core-2.21.8.jar"), jackson);
        assertEquals("2.21.8", com.fasterxml.jackson.core.json.PackageVersion.VERSION.toString());
        assertThrows(ClassNotFoundException.class, () -> Class.forName("com.fasterxml.jackson.databind.ObjectMapper"));
        assertThrows(ClassNotFoundException.class,
                () -> Class.forName("com.fasterxml.jackson.annotation.JsonProperty"));
    }

    @Test
    void coreModulesDoNotDependOnIbmiReplayNorOnJackson() throws Exception {
        StringBuilder found = new StringBuilder();
        for (String m : CORE_WITHOUT_REPLAY) {
            assertFalse(withoutComments(pom(m)).contains("<artifactId>ibmi-replay</artifactId>"),
                    m + " non pode depender de ibmi-replay");
            Path classes = ProductionModulesScanTest.backend().resolve(m).resolve("target/classes");
            assertTrue(Files.isDirectory(classes), "falta " + classes);
            for (Path c : ApplicationAccessGuard.classFiles(classes)) {
                for (String s : ConstantPoolReader.read(c).utf8()) {
                    if (s.contains("ibmi/intelligence/replay") || s.contains("com/fasterxml/jackson")) {
                        found.append(m).append(": ").append(c.getFileName()).append(" -> ").append(s).append('\n');
                    }
                }
            }
        }
        assertEquals("", found.toString());
    }

    @Test
    void theReplayGuardDetectsAReferenceToJackson() throws IOException {
        // Sensibilidade: as clases reais de ibmi-replay si referencian jackson-core.
        Path classes = ProductionModulesScanTest.backend().resolve(REPLAY).resolve("target/classes");
        boolean any = false;
        for (Path c : ApplicationAccessGuard.classFiles(classes)) {
            any |= ConstantPoolReader.read(c).utf8().stream().anyMatch(s -> s.contains("com/fasterxml/jackson"));
        }
        assertTrue(any, "a garda non vería unha referencia a Jackson");
    }

    @Test
    void noOtherModuleDeclaresClassesInTheReplayPackage() throws Exception {
        List<String> found = new ArrayList<>();
        for (String m : ProductionModulesScanTest.reactorModules()) {
            if (m.equals(REPLAY)) {
                continue;
            }
            for (String dir : List.of("target/classes", "target/test-classes")) {
                Path pkg = ProductionModulesScanTest.backend().resolve(m).resolve(dir).resolve("ibmi/intelligence/replay");
                for (Path c : ApplicationAccessGuard.classFiles(pkg)) {
                    found.add(m + "/" + dir + ": " + c.getFileName());
                }
            }
        }
        assertEquals(List.of(), found);
    }
}
