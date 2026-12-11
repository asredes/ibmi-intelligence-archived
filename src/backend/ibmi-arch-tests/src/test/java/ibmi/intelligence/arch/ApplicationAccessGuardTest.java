package ibmi.intelligence.arch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.arch.ApplicationAccessGuard.Finding;
import ibmi.intelligence.arch.BytecodeScanner.Policy;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * C2: gardas de acceso ao provedor e ao elemento autorizado. Cada garda próbase sobre o código de produción real e,
 * para demostrar que é sensible, sobre clases de proba que fan o que prohibe (AccessFixtures) e sobre o propio código
 * de produción cando se retira a excepción que o permite.
 */
class ApplicationAccessGuardTest {
    private static final String FIXTURES = "ibmi/intelligence/arch/fixtures/AccessFixtures";

    @TempDir
    Path tmp;

    private static Path applicationClasses() {
        Path p = ProductionModulesScanTest.backend().resolve("ibmi-application/target/classes");
        assertTrue(Files.isDirectory(p), "falta " + p + ": compila o módulo antes");
        return p;
    }

    private static List<Path> productionClasses() throws IOException {
        List<Path> out = new ArrayList<>();
        for (String m : ProductionModulesScanTest.POLICIES.keySet()) {
            Path classes = ProductionModulesScanTest.backend().resolve(m).resolve("target/classes");
            assertTrue(Files.isDirectory(classes), "falta " + classes);
            out.addAll(ApplicationAccessGuard.classFiles(classes));
        }
        assertFalse(out.isEmpty());
        return out;
    }

    private static Path fixture(String nested) {
        Path p = Path.of(System.getProperty("user.dir")).resolve("target/test-classes").resolve(FIXTURES + "$" + nested
                + ".class");
        assertTrue(Files.isRegularFile(p), "falta a clase de proba " + p);
        return p;
    }

    private static Set<String> rules(List<Finding> findings) {
        Set<String> out = new java.util.TreeSet<>();
        findings.forEach(f -> out.add(f.rule()));
        return out;
    }

    // --- Garda 1: construción de AuthorizedOperation e ApprovedPlan -------------------------------------------------

    @Test
    void onlyTheAllowlistConstructsAuthorizedOperationsAndApprovedPlans() throws IOException {
        Set<String> allowed = Set.of(ApplicationAccessGuard.ALLOWLIST, ApplicationAccessGuard.AUTHORIZED_OPERATION,
                ApplicationAccessGuard.APPROVED_PLAN);
        assertEquals(List.of(), ApplicationAccessGuard.constructorReferences(productionClasses(),
                ApplicationAccessGuard.AUTHORIZED_OPERATION, allowed));
        assertEquals(List.of(), ApplicationAccessGuard.constructorReferences(productionClasses(),
                ApplicationAccessGuard.APPROVED_PLAN, allowed));
    }

    @Test
    void constructorGuardDetectsTheRealReferenceWhenTheExceptionIsRemoved() throws IOException {
        // Sensibilidade sobre o código real: se a allowlist non estivese permitida, a garda sinalaríaa.
        List<Finding> f = ApplicationAccessGuard.constructorReferences(
                ApplicationAccessGuard.classFiles(applicationClasses()), ApplicationAccessGuard.AUTHORIZED_OPERATION,
                Set.of(ApplicationAccessGuard.AUTHORIZED_OPERATION));
        assertEquals(1, f.size(), f.toString());
        assertEquals(ApplicationAccessGuard.ALLOWLIST, f.get(0).referencingClass());
    }

    @Test
    void constructorGuardDetectsConstructionOutsideTheAllowedClasses() throws IOException {
        String token = FIXTURES + "$LookalikeToken";
        List<Finding> f = ApplicationAccessGuard.constructorReferences(List.of(fixture("LookalikeIntruder"),
                fixture("LookalikeToken")), token, Set.of(token));
        assertEquals(1, f.size(), f.toString());
        assertEquals(FIXTURES + "$LookalikeIntruder", f.get(0).referencingClass());
    }

    // --- Garda 2: só o gateway invoca o provedor ----------------------------------------------------------------------

    @Test
    void onlyTheGatewayPackageInvokesTheProvider() throws IOException {
        assertEquals(List.of(), ApplicationAccessGuard.providerExecuteCalls(productionClasses(),
                ApplicationAccessGuard.GATEWAY_PACKAGE));
    }

    @Test
    void executeGuardDetectsTheGatewayWhenItsPackageIsNotAllowed() throws IOException {
        List<Finding> f = ApplicationAccessGuard.providerExecuteCalls(
                ApplicationAccessGuard.classFiles(applicationClasses()), "outro/paquete");
        assertEquals(List.of("ibmi/intelligence/application/catalog/CatalogGateway"),
                f.stream().map(Finding::referencingClass).distinct().toList());
    }

    @Test
    void executeGuardDetectsCallsThroughTheInterfaceAndThroughAConcreteProvider() throws IOException {
        List<Finding> f = ApplicationAccessGuard.providerExecuteCalls(List.of(fixture("InterfaceBypass"),
                fixture("ConcreteBypass")), ApplicationAccessGuard.GATEWAY_PACKAGE);
        assertEquals(Set.of(FIXTURES + "$InterfaceBypass", FIXTURES + "$ConcreteBypass"),
                Set.copyOf(f.stream().map(Finding::referencingClass).toList()), f.toString());
    }

    // --- Garda 3: paquete partido -------------------------------------------------------------------------------------

    @Test
    void noOtherModuleDeclaresClassesInTheApplicationPackage() throws Exception {
        List<Finding> all = new ArrayList<>();
        for (String m : ProductionModulesScanTest.reactorModules()) {
            if (m.equals("ibmi-application")) {
                continue;
            }
            Path module = ProductionModulesScanTest.backend().resolve(m);
            all.addAll(ApplicationAccessGuard.splitPackage(module.resolve("target/classes")));
            all.addAll(ApplicationAccessGuard.splitPackage(module.resolve("target/test-classes")));
        }
        assertEquals(List.of(), all);
    }

    @Test
    void splitPackageGuardDetectsAClassPlacedInTheApplicationPackage() throws IOException {
        Path target = tmp.resolve("classes/ibmi/intelligence/application/catalog/Intruder.class");
        Files.createDirectories(target.getParent());
        Files.copy(fixture("BenignRecord"), target);
        List<Finding> f = ApplicationAccessGuard.splitPackage(tmp.resolve("classes"));
        assertEquals(1, f.size(), f.toString());
        assertEquals("SPLIT_PACKAGE", f.get(0).rule());
    }

    // --- Garda 4: reflexión que elude a encapsulación ---------------------------------------------------------------

    @Test
    void coreProductionCodeUsesNoEncapsulationBreakingReflection() throws IOException {
        // Inspección previa á adopción da regra: o código CORE actual (dominio, aplicación, persistencia) non dá
        // ningún achado, polo que a regra non ten falsos positivos sobre el.
        for (Map.Entry<String, Policy> e : ProductionModulesScanTest.POLICIES.entrySet()) {
            assertEquals(Policy.CORE, e.getValue(), "a regra de reflexión aplícase aos módulos CORE");
        }
        assertEquals(List.of(), ApplicationAccessGuard.reflection(productionClasses()));
    }

    @Test
    void reflectionGuardDetectsEachForbiddenUse() throws IOException {
        assertEquals(Set.of("SET_ACCESSIBLE"), rules(ApplicationAccessGuard.reflection(List.of(fixture("SetAccessibleUser")))));
        assertEquals(Set.of("SET_ACCESSIBLE"), rules(ApplicationAccessGuard.reflection(List.of(fixture("TrySetAccessibleUser")))));
        assertEquals(Set.of("PRIVATE_LOOKUP_IN"), rules(ApplicationAccessGuard.reflection(List.of(fixture("PrivateLookupUser")))));
        assertEquals(Set.of("UNSAFE"), rules(ApplicationAccessGuard.reflection(List.of(fixture("UnsafeByName")))));
        assertEquals(Set.of("UNSAFE"), rules(ApplicationAccessGuard.reflection(List.of(fixture("InternalUnsafeByName")))));
    }

    @Test
    void reflectionGuardHasNoFalsePositivesOnCommonConstructs() throws IOException {
        assertEquals(List.of(), ApplicationAccessGuard.reflection(List.of(fixture("BenignRecord"),
                fixture("BenignReflection"), fixture("BenignEnum"))));
    }
}
