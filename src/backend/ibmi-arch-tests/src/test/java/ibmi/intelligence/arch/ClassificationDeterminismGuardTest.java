package ibmi.intelligence.arch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.arch.ConstantPoolReader.ClassInfo;
import ibmi.intelligence.arch.ConstantPoolReader.MemberRef;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * C4 (G-7): a clasificación é unha función pura. O bytecode do paquete {@code ibmi.intelligence.application.classification}
 * non referencia fontes non deterministas: identificadores aleatorios, xeradores aleatorios, reloxos nin a hora
 * actual. Os instantes do paso veñen do resultado do gateway (reloxo inxectado en C2). Detecta erros do noso propio
 * código; non é unha fronteira de seguridade.
 */
class ClassificationDeterminismGuardTest {
    static final String PACKAGE = "ibmi/intelligence/application/classification";
    static final List<String> FORBIDDEN_CLASSES = List.of("java/util/UUID", "java/util/Random",
            "java/security/SecureRandom", "java/util/concurrent/ThreadLocalRandom", "java/time/Clock");
    static final List<String> FORBIDDEN_METHODS = List.of("java/lang/System.currentTimeMillis",
            "java/lang/System.nanoTime", "java/lang/Math.random", "java/time/Instant.now", "java/time/LocalDateTime.now",
            "java/time/LocalDate.now", "java/time/ZonedDateTime.now", "java/time/OffsetDateTime.now");

    static List<String> findings(List<Path> classes) throws IOException {
        List<String> out = new ArrayList<>();
        for (Path c : classes) {
            ClassInfo info = ConstantPoolReader.read(c);
            for (String cls : info.classConstants()) {
                if (FORBIDDEN_CLASSES.contains(cls)) {
                    out.add(info.thisClass() + " -> " + cls);
                }
            }
            for (MemberRef r : info.memberRefs()) {
                if (r.isMethod() && FORBIDDEN_METHODS.contains(r.owner() + "." + r.name())) {
                    out.add(info.thisClass() + " -> " + r.owner() + "." + r.name());
                }
            }
        }
        return out;
    }

    @Test
    void theClassificationPackageHasNoNonDeterministicSources() throws IOException {
        Path pkg = ProductionModulesScanTest.backend().resolve("ibmi-application/target/classes").resolve(PACKAGE);
        assertTrue(Files.isDirectory(pkg), "falta " + pkg + ": compila o módulo antes");
        List<Path> classes = ApplicationAccessGuard.classFiles(pkg);
        assertFalse(classes.isEmpty());
        assertEquals(List.of(), findings(classes));
    }

    @Test
    void theGuardDetectsEachForbiddenSource() throws IOException {
        Path fixtures = Path.of(System.getProperty("user.dir")).resolve("target/test-classes")
                .resolve("ibmi/intelligence/arch/fixtures");
        for (String nested : List.of("UsesUuid", "UsesRandom", "UsesInstantNow", "UsesCurrentTimeMillis", "UsesClock")) {
            Path p = fixtures.resolve("NonDeterministicFixtures$" + nested + ".class");
            assertTrue(Files.isRegularFile(p), "falta " + p);
            assertFalse(findings(List.of(p)).isEmpty(), nested + " non se detectou");
        }
        // Sen falsos positivos nun uso benigno de java.time (un Instant recibido, non a hora actual).
        Path benign = fixtures.resolve("NonDeterministicFixtures$BenignInstant.class");
        assertEquals(List.of(), findings(List.of(benign)));
    }
}
