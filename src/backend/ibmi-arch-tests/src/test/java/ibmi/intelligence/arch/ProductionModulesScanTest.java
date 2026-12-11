package ibmi.intelligence.arch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.arch.BytecodeScanner.Policy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * C1-A: o bytecode de todos os módulos de produción cumpre a súa política. Un módulo novo que non se rexistre aquí
 * fai fallar o test, para que ningún módulo quede sen examinar.
 */
class ProductionModulesScanTest {
    /** Política de cada módulo do reactor. ibmi-arch-tests non ten código de produción. */
    static final Map<String, Policy> POLICIES = new LinkedHashMap<>();

    static {
        POLICIES.put("ibmi-domain", Policy.CORE);
        // C2: contratos de aplicación, sen ningunha vía de rede nin de procesos.
        POLICIES.put("ibmi-application", Policy.CORE);
        // C3: provedor de reprodución; le ficheiros locais, sen ningunha vía de rede nin de procesos.
        POLICIES.put("ibmi-replay", Policy.CORE);
        POLICIES.put("ibmi-persistence-sqlite", Policy.CORE);
    }

    static final List<String> WITHOUT_PRODUCTION_CODE = List.of("ibmi-arch-tests");

    static Path backend() {
        return Path.of(System.getProperty("user.dir")).getParent();
    }

    static List<String> reactorModules() throws Exception {
        String pom = Files.readString(backend().resolve("pom.xml"));
        Matcher m = Pattern.compile("<module>([^<]+)</module>").matcher(pom);
        List<String> out = new java.util.ArrayList<>();
        while (m.find()) {
            out.add(m.group(1).trim());
        }
        return out;
    }

    @Test
    void everyReactorModuleHasAPolicyOrIsDeclaredWithoutProductionCode() throws Exception {
        TreeSet<String> declared = new TreeSet<>(POLICIES.keySet());
        declared.addAll(WITHOUT_PRODUCTION_CODE);
        assertEquals(declared, new TreeSet<>(reactorModules()),
                "Cada módulo do reactor debe ter unha política de bytecode (ou non ter código de produción)");
        for (String m : WITHOUT_PRODUCTION_CODE) {
            assertTrue(!Files.isDirectory(backend().resolve(m).resolve("src/main/java")), m + " non debe ter src/main/java");
        }
    }

    @Test
    void productionBytecodeHasNoForbiddenReferences() throws Exception {
        StringBuilder report = new StringBuilder();
        for (Map.Entry<String, Policy> e : POLICIES.entrySet()) {
            Path module = backend().resolve(e.getKey());
            Path classes = module.resolve("target/classes");
            assertTrue(Files.isDirectory(classes), "falta " + classes + ": compila o módulo antes");
            long sources;
            try (Stream<Path> s = Files.walk(module.resolve("src/main/java"))) {
                sources = s.filter(p -> p.toString().endsWith(".java")).count();
            }
            BytecodeScanner.Result r = BytecodeScanner.scanDirectory(classes, e.getValue());
            // Evita un resultado baleiro: debe haber polo menos unha clase por ficheiro fonte.
            assertTrue(r.classesScanned() >= sources, e.getKey() + ": " + r.classesScanned() + " clases para " + sources + " fontes");
            r.violations().forEach(v -> report.append(e.getKey()).append(": ").append(v).append('\n'));
        }
        assertEquals("", report.toString(), "referencias prohibidas no código de produción");
    }
}
