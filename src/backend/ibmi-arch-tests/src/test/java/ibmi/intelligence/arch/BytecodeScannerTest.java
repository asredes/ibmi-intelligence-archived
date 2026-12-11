package ibmi.intelligence.arch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.arch.BytecodeScanner.Policy;
import ibmi.intelligence.arch.BytecodeScanner.Rule;
import ibmi.intelligence.arch.BytecodeScanner.Violation;
import ibmi.intelligence.arch.fixtures.AllowedFixtures;
import ibmi.intelligence.arch.fixtures.ForbiddenFixtures;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Tests positivos e negativos do verificador de bytecode sobre clases de proba illadas (C1-A). */
class BytecodeScannerTest {

    static Path classFile(Class<?> c) throws URISyntaxException {
        Path root = Path.of(c.getProtectionDomain().getCodeSource().getLocation().toURI());
        return root.resolve(c.getName().replace('.', '/') + ".class");
    }

    static Set<Rule> rules(Class<?> c, Policy p) throws Exception {
        return BytecodeScanner.scanClass(classFile(c), p).stream().map(Violation::rule).collect(Collectors.toSet());
    }

    static List<Arguments> forbidden() {
        return List.of(
                Arguments.of(ForbiddenFixtures.UsesSocket.class, Rule.NET_SOCKET),
                Arguments.of(ForbiddenFixtures.UsesHttpClient.class, Rule.NET_HTTP_CLIENT),
                Arguments.of(ForbiddenFixtures.UsesUrl.class, Rule.NET_URL),
                Arguments.of(ForbiddenFixtures.UsesSsl.class, Rule.JAVAX_NET_SSL),
                Arguments.of(ForbiddenFixtures.UsesProcessBuilder.class, Rule.PROCESS_EXECUTION),
                Arguments.of(ForbiddenFixtures.UsesRuntimeExec.class, Rule.PROCESS_EXECUTION),
                Arguments.of(ForbiddenFixtures.ReflectiveSocketByConstantName.class, Rule.NET_SOCKET),
                Arguments.of(ForbiddenFixtures.UsesJdbcAs400.class, Rule.JDBC_AS400),
                Arguments.of(ForbiddenFixtures.UsesJdbcAs400.class, Rule.JDBC_NON_SQLITE),
                Arguments.of(ForbiddenFixtures.NamesJtOpenClass.class, Rule.IBM_PACKAGE),
                Arguments.of(ForbiddenFixtures.NamesSshAndMapepire.class, Rule.SSH_LIBRARY),
                Arguments.of(ForbiddenFixtures.NamesSshAndMapepire.class, Rule.MAPEPIRE),
                Arguments.of(ForbiddenFixtures.LocalHttpServerOnly.class, Rule.LOCAL_HTTP_SERVER),
                Arguments.of(ForbiddenFixtures.LocalHttpServerOnly.class, Rule.NET_INET_ADDRESS));
    }

    @ParameterizedTest(name = "{0} → {1}")
    @MethodSource("forbidden")
    void forbiddenReferenceIsDetectedUnderCorePolicy(Class<?> fixture, Rule expected) throws Exception {
        assertTrue(rules(fixture, Policy.CORE).contains(expected),
                fixture.getSimpleName() + " debía infrinxir " + expected + ": " + BytecodeScanner.scanClass(classFile(fixture), Policy.CORE));
    }

    @Test
    void lookalikeNamesAndLocalSqliteProduceNoFalsePositives() throws Exception {
        assertEquals(Set.of(), rules(AllowedFixtures.LookalikeNames.class, Policy.CORE));
        assertEquals(Set.of(), rules(AllowedFixtures.LookalikeNames.SocketHelper.class, Policy.CORE));
        assertEquals(Set.of(), rules(AllowedFixtures.LocalSqlite.class, Policy.CORE));
    }

    @Test
    void documentedLimitationRuntimeBuiltNamesAreNotDetected() throws Exception {
        // LIMITACIÓN: un nome de clase construído en tempo de execución non aparece no constant pool.
        assertEquals(Set.of(), rules(AllowedFixtures.RuntimeBuiltName.class, Policy.CORE));
    }

    @Test
    void localHttpApiPolicyAllowsOnlyTheLocalServerAndAddresses() throws Exception {
        assertEquals(Set.of(), rules(ForbiddenFixtures.LocalHttpServerOnly.class, Policy.LOCAL_HTTP_API));
        assertTrue(rules(ForbiddenFixtures.LocalHttpServerPlusClient.class, Policy.LOCAL_HTTP_API).contains(Rule.NET_HTTP_CLIENT));
        Set<Rule> ibm = rules(ForbiddenFixtures.LocalHttpServerPlusJdbcAs400.class, Policy.LOCAL_HTTP_API);
        assertTrue(ibm.contains(Rule.JDBC_AS400) && ibm.contains(Rule.JDBC_NON_SQLITE), ibm.toString());
        // Ningunha das vías de IBM i, SSH, rede cliente ou procesos se permite na política da API local.
        for (Class<?> c : List.of(ForbiddenFixtures.UsesSocket.class, ForbiddenFixtures.UsesSsl.class,
                ForbiddenFixtures.NamesJtOpenClass.class, ForbiddenFixtures.NamesSshAndMapepire.class,
                ForbiddenFixtures.UsesProcessBuilder.class, ForbiddenFixtures.UsesUrl.class)) {
            assertTrue(!rules(c, Policy.LOCAL_HTTP_API).isEmpty(), c.getSimpleName() + " non debe permitirse na API local");
        }
    }

    @Test
    void onlyTheTwoDocumentedRulesAreExceptionsForTheLocalApi() {
        for (Rule r : Rule.values()) {
            boolean expected = r == Rule.LOCAL_HTTP_SERVER || r == Rule.NET_INET_ADDRESS;
            assertEquals(expected, Policy.LOCAL_HTTP_API.allows(r), r.name());
            assertTrue(!Policy.CORE.allows(r), r.name());
        }
    }

    @Test
    void scanningADirectoryFindsFixturesAndCountsClasses() throws Exception {
        Path root = Path.of(ForbiddenFixtures.class.getProtectionDomain().getCodeSource().getLocation().toURI())
                .resolve("ibmi/intelligence/arch/fixtures");
        BytecodeScanner.Result r = BytecodeScanner.scanDirectory(root, Policy.CORE);
        assertTrue(r.classesScanned() >= 15, "clases examinadas: " + r.classesScanned());
        assertTrue(!r.clean());
    }

    @Test
    void invalidClassFileIsRejectedInsteadOfIgnored(@TempDir Path dir) throws IOException {
        Path bad = dir.resolve("Bad.class");
        Files.write(bad, new byte[] {1, 2, 3, 4, 5, 6, 7, 8, 9, 10});
        assertThrows(IOException.class, () -> BytecodeScanner.scanClass(bad, Policy.CORE));
    }
}
