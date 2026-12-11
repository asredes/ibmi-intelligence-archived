package ibmi.intelligence.arch;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * C1-A: demostra que as regras do enforcer do POM pai rexeitan as dependencias prohibidas e non dan falsos positivos.
 *
 * <p>Cada caso crea un proxecto Maven illado nun directorio temporal:
 * <ul>
 *   <li>o POM pai é unha copia byte a byte do actual (compróbase), para non probar unha versión antiga instalada en
 *       {@code ~/.m2};</li>
 *   <li>as dependencias son artefactos <b>falsos</b> (POM mínimo e jar baleiro, versión {@value #FAKE_VERSION}) creados
 *       nun repositorio local temporal. Non se descarga nin se usa ningún cliente real de IBM i, SSH ou Mapepire;</li>
 *   <li>Maven execútase sen rede ({@code -o}); o repositorio do usuario úsase só para ler os plugins
 *       ({@code maven.repo.local.tail}), e compróbase que non se escribe nel ningún artefacto falso.</li>
 * </ul>
 * O rexistro completo de cada execución gárdase en {@code target/c1-enforcer-fixtures/}.
 */
class EnforcerFixtureTest {
    static final String FAKE_VERSION = "0.0.0-c1-fixture";

    @TempDir
    Path dir;

    record Dep(String group, String artifact, String scope, List<Dep> transitive) {
        Dep(String group, String artifact, String scope) {
            this(group, artifact, scope, List.of());
        }

        String coordinate() {
            return group + ":" + artifact + ":jar:" + FAKE_VERSION;
        }
    }

    record Run(int exit, String log) {
    }

    /**
     * Como se lanza Maven nos proxectos de proba (C1-D5). Nunca se busca {@code mvn} no PATH.
     * <ul>
     *   <li>{@link #BUILD_MAVEN}: a mesma instalación que executa este build ({@code maven.home}, que o surefire pasa
     *       como {@code c1.maven.home}). Executado con {@code mvnw}, é a distribución descargada polo wrapper.</li>
     *   <li>{@link #WRAPPER}: o Maven Wrapper do repositorio ({@code mvnw}/{@code mvnw.cmd} e
     *       {@code .mvn/wrapper/maven-wrapper.properties}), copiado ao directorio do proxecto de proba.</li>
     * </ul>
     */
    enum Launcher {
        BUILD_MAVEN,
        WRAPPER;

        static Launcher preferred() {
            String home = System.getProperty("c1.maven.home");
            return home == null || home.isBlank() ? WRAPPER : BUILD_MAVEN;
        }
    }

    static final boolean WINDOWS = System.getProperty("os.name").toLowerCase().contains("win");

    static Path required(String property) {
        String v = System.getProperty(property);
        if (v == null || v.isBlank()) {
            fail("Falta a propiedade " + property + " (defínea o surefire do módulo ibmi-arch-tests). Executa os tests con Maven.");
        }
        return Path.of(v);
    }

    /** Repositorio local do usuario: o do build ou, sen el, o predeterminado de Maven. Só se usa para ler. */
    static Path userRepository() {
        String v = System.getProperty("c1.user.local.repository");
        return v == null || v.isBlank() ? Path.of(System.getProperty("user.home"), ".m2", "repository") : Path.of(v);
    }

    /**
     * PATH reducido para o proceso fillo: o JDK e os directorios do sistema necesarios (PowerShell en Windows, que usa
     * mvnw.cmd). Non contén ningunha instalación de Maven: {@link #childPathHasNoMaven} compróbao.
     */
    static String sanitizedPath() {
        Path javaBin = Path.of(System.getProperty("java.home"), "bin");
        List<String> dirs = new ArrayList<>();
        dirs.add(javaBin.toString());
        if (WINDOWS) {
            String root = System.getenv().getOrDefault("SystemRoot", "C:\\Windows");
            dirs.add(root + "\\System32");
            dirs.add(root);
            dirs.add(root + "\\System32\\WindowsPowerShell\\v1.0");
        } else {
            dirs.add("/usr/bin");
            dirs.add("/bin");
        }
        return String.join(java.io.File.pathSeparator, dirs);
    }

    static Path backend() {
        return Path.of(System.getProperty("user.dir")).getParent();
    }

    private Run run(String name, List<Dep> deps) throws Exception {
        return run(name, deps, Launcher.preferred());
    }

    private Run run(String name, List<Dep> deps, Launcher launcher) throws Exception {
        Path root = dir.resolve(name);
        Path repo = root.resolve("repo");
        Path fixture = root.resolve("fixture");
        Files.createDirectories(fixture);

        // Copia exacta do POM pai actual.
        byte[] parent = Files.readAllBytes(backend().resolve("pom.xml"));
        Files.write(root.resolve("pom.xml"), parent);
        assertArrayEquals(parent, Files.readAllBytes(root.resolve("pom.xml")));

        List<Dep> all = new ArrayList<>();
        for (Dep d : deps) {
            all.add(d);
            all.addAll(d.transitive());
        }
        for (Dep d : all) {
            fakeArtifact(repo, d);
        }
        Path userRepo = userRepository();
        for (Dep d : all) {
            assertFalse(Files.exists(inRepo(userRepo, d)), "o repositorio do usuario xa contén " + d.coordinate());
        }

        StringBuilder xml = new StringBuilder("<project><modelVersion>4.0.0</modelVersion>"
                + "<parent><groupId>ibmi.intelligence</groupId><artifactId>ibmi-intelligence-backend</artifactId>"
                + "<version>0.1.0-SNAPSHOT</version></parent><artifactId>c1-enforcer-fixture-" + name + "</artifactId>"
                + "<dependencies>");
        for (Dep d : deps) {
            xml.append(dependency(d));
        }
        xml.append("</dependencies></project>");
        Files.writeString(fixture.resolve("pom.xml"), xml.toString());

        Path mvn;
        Path expectedMavenHome = null;
        Path seededUserHome = null;
        if (launcher == Launcher.BUILD_MAVEN) {
            expectedMavenHome = required("c1.maven.home");
            mvn = expectedMavenHome.resolve("bin").resolve(WINDOWS ? "mvn.cmd" : "mvn");
        } else {
            // Copia do wrapper do repositorio (mesmo script e mesmas propiedades) ao directorio do proxecto de proba.
            Path wrapperProps = root.resolve(".mvn/wrapper/maven-wrapper.properties");
            Files.createDirectories(wrapperProps.getParent());
            Files.copy(backend().resolve(".mvn/wrapper/maven-wrapper.properties"), wrapperProps);
            for (String script : List.of("mvnw", "mvnw.cmd")) {
                Files.copy(backend().resolve(script), root.resolve(script));
            }
            mvn = root.resolve(WINDOWS ? "mvnw.cmd" : "mvnw");
            if (!WINDOWS) {
                mvn.toFile().setExecutable(true);
            }
            String buildHome = System.getProperty("c1.maven.home");
            if (buildHome != null && !buildHome.isBlank()) {
                // Para que o wrapper non descargue nada nin escriba en ~/.m2: MAVEN_USER_HOME temporal coa instalación
                // que executa o build copiada no directorio exacto que calcula o script do wrapper.
                seededUserHome = root.resolve("maven-user-home");
                expectedMavenHome = wrapperDistributionDir(seededUserHome, wrapperProps);
                copyTree(Path.of(buildHome), expectedMavenHome);
            }
        }
        assertTrue(mvn.isAbsolute() && Files.isRegularFile(mvn), "non se atopa " + mvn);
        List<String> cmd = new ArrayList<>();
        if (!WINDOWS && launcher == Launcher.WRAPPER) {
            cmd.add("/bin/sh");
        }
        cmd.addAll(List.of(mvn.toString(), "-V", "-o", "-B", "-Dmaven.repo.local=" + repo,
                "-Dmaven.repo.local.tail=" + userRepo, "validate"));
        ProcessBuilder pb = new ProcessBuilder(cmd).directory(fixture.toFile()).redirectErrorStream(true);
        pb.environment().put("JAVA_HOME", System.getProperty("java.home"));
        // Sen Maven global: PATH reducido e sen variables de instalacións de Maven nin do wrapper.
        pb.environment().keySet().removeIf(k -> k.equalsIgnoreCase("PATH") || k.equalsIgnoreCase("MAVEN_USER_HOME"));
        pb.environment().put("PATH", sanitizedPath());
        for (String v : List.of("MAVEN_ARGS", "MAVEN_HOME", "M2_HOME", "MAVEN_OPTS", "MVNW_REPOURL", "MVNW_USERNAME",
                "MVNW_PASSWORD", "MVNW_VERBOSE")) {
            pb.environment().remove(v);
        }
        if (seededUserHome != null) {
            pb.environment().put("MAVEN_USER_HOME", seededUserHome.toString());
        }
        List<String> distsBefore = userWrapperDists();
        Process p = pb.start();
        byte[] out = p.getInputStream().readAllBytes();
        if (!p.waitFor(5, TimeUnit.MINUTES)) {
            p.destroyForcibly();
            fail("o build do proxecto de proba " + name + " non rematou");
        }
        // O Maven fillo escribe na codificación nativa da plataforma (non necesariamente UTF-8).
        String log = new String(out, java.nio.charset.Charset.forName(System.getProperty("native.encoding", "UTF-8")));
        Path logs = Path.of(System.getProperty("user.dir"), "target", "c1-enforcer-fixtures");
        Files.createDirectories(logs);
        Files.writeString(logs.resolve(name + ".log"), "exit=" + p.exitValue() + "\nlauncher=" + launcher + " (" + mvn
                + ")\nPATH=" + sanitizedPath() + "\n" + log);

        for (Dep d : all) {
            assertFalse(Files.exists(inRepo(userRepo, d)), "escribiuse " + d.coordinate() + " no repositorio do usuario");
        }
        if (expectedMavenHome != null) {
            // O wrapper non descargou nin instalou ningunha distribución en ~/.m2/wrapper.
            assertEquals(distsBefore, userWrapperDists(), "cambiou ~/.m2/wrapper/dists");
            // A instalación de Maven usada é a esperada (Maven -V imprime "Maven home: ...").
            String home = expectedMavenHome.toRealPath().toString();
            assertTrue(log.lines().anyMatch(l -> l.startsWith("Maven home:")
                            && home.equals(realPath(l.substring("Maven home:".length()).strip()))),
                    "non se usou a instalación esperada " + home + ":\n" + log);
        }
        // A copia do POM pai segue sendo a actual: as regras probadas son as do proxecto.
        assertArrayEquals(Files.readAllBytes(backend().resolve("pom.xml")), Files.readAllBytes(root.resolve("pom.xml")));
        return new Run(p.exitValue(), log);
    }

    static String realPath(String p) {
        try {
            return Path.of(p).toRealPath().toString();
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    /** Contido de ~/.m2/wrapper/dists (o directorio predeterminado do wrapper), para comprobar que non cambia. */
    static List<String> userWrapperDists() throws IOException {
        Path dists = Path.of(System.getProperty("user.home"), ".m2", "wrapper", "dists");
        if (!Files.isDirectory(dists)) {
            return List.of();
        }
        try (java.util.stream.Stream<Path> s = Files.walk(dists, 2)) {
            return s.map(p -> dists.relativize(p).toString()).sorted().toList();
        }
    }

    /**
     * Directorio onde o script do wrapper desta plataforma busca a distribución:
     * {@code MAVEN_USER_HOME/wrapper/dists/<nome>/<hash>}. mvnw.cmd usa o SHA-256 da URL; mvnw (sh) usa
     * h = (h * 31 + byte) mod 2^32 en hexadecimal. Ambos cálculos están copiados dos propios scripts.
     */
    static Path wrapperDistributionDir(Path mavenUserHome, Path wrapperProperties) throws Exception {
        java.util.Properties props = new java.util.Properties();
        try (java.io.Reader r = Files.newBufferedReader(wrapperProperties)) {
            props.load(r);
        }
        String url = props.getProperty("distributionUrl");
        assertTrue(url != null && url.endsWith("-bin.zip"), "distributionUrl inesperada: " + url);
        String name = url.substring(url.lastIndexOf('/') + 1);
        String main = name.substring(0, name.lastIndexOf('.')).replaceAll("-bin$", "");
        byte[] bytes = url.getBytes(StandardCharsets.US_ASCII);
        String hash;
        if (WINDOWS) {
            hash = java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(bytes));
        } else {
            long h = 0;
            for (byte b : bytes) {
                h = (h * 31 + (b & 0xff)) % 4294967296L;
            }
            hash = Long.toHexString(h);
        }
        return mavenUserHome.resolve("wrapper").resolve("dists").resolve(main).resolve(hash);
    }

    static void copyTree(Path from, Path to) throws IOException {
        try (java.util.stream.Stream<Path> s = Files.walk(from)) {
            for (Path p : s.toList()) {
                Path target = to.resolve(from.relativize(p).toString());
                if (Files.isDirectory(p)) {
                    Files.createDirectories(target);
                } else {
                    Files.copy(p, target, java.nio.file.StandardCopyOption.COPY_ATTRIBUTES);
                }
            }
        }
    }

    private static String dependency(Dep d) {
        return "<dependency><groupId>" + d.group() + "</groupId><artifactId>" + d.artifact() + "</artifactId><version>"
                + FAKE_VERSION + "</version><scope>" + d.scope() + "</scope></dependency>";
    }

    private static Path inRepo(Path repo, Dep d) {
        return repo.resolve(d.group().replace('.', '/')).resolve(d.artifact()).resolve(FAKE_VERSION);
    }

    private static void fakeArtifact(Path repo, Dep d) throws IOException {
        Path folder = inRepo(repo, d);
        Files.createDirectories(folder);
        StringBuilder pom = new StringBuilder("<project><modelVersion>4.0.0</modelVersion><groupId>" + d.group()
                + "</groupId><artifactId>" + d.artifact() + "</artifactId><version>" + FAKE_VERSION + "</version>"
                + "<description>ARTEFACTO FALSO de test (C1-A): sen código</description><dependencies>");
        for (Dep t : d.transitive()) {
            pom.append("<dependency><groupId>").append(t.group()).append("</groupId><artifactId>").append(t.artifact())
                    .append("</artifactId><version>").append(FAKE_VERSION).append("</version></dependency>");
        }
        pom.append("</dependencies></project>");
        String base = d.artifact() + "-" + FAKE_VERSION;
        Files.writeString(folder.resolve(base + ".pom"), pom.toString());
        try (OutputStream os = Files.newOutputStream(folder.resolve(base + ".jar"));
             ZipOutputStream zip = new ZipOutputStream(os)) {
            zip.putNextEntry(new ZipEntry("META-INF/MANIFEST.MF"));
            zip.write("Manifest-Version: 1.0\n".getBytes(StandardCharsets.US_ASCII));
            zip.closeEntry();
        }
    }

    static void assertRuleRan(Run r, String execution) {
        assertTrue(r.log().contains("(" + execution + ") @ c1-enforcer-fixture"),
                "non se executou a regra " + execution + ":\n" + r.log());
    }

    @Test
    void everyBannedCoordinateFailsTheBuild() throws Exception {
        List<Dep> banned = List.of(
                new Dep("net.sf.jt400", "jt400", "compile"),
                new Dep("com.ibm.as400", "jt400", "compile"),
                new Dep("com.ibm.db2", "jcc", "compile"),
                new Dep("com.jcraft", "jsch", "compile"),
                new Dep("com.github.mwiede", "jsch", "compile"),
                new Dep("com.hierynomus", "sshj", "compile"),
                new Dep("org.apache.sshd", "sshd-core", "compile"),
                new Dep("io.github.mapepire-ibmi", "mapepire-sdk", "compile"),
                new Dep("io.github.mapepire-ibmi", "mapepire-jdbc", "compile"),
                new Dep("org.example.synthetic", "some-mapepire-client", "compile"));
        Run r = run("banned-direct", banned);
        assertNotEquals(0, r.exit(), r.log());
        assertRuleRan(r, "ban-ibmi-connectivity");
        assertTrue(r.log().contains("C1-A: dependencia prohibida"), r.log());
        for (Dep d : banned) {
            assertTrue(r.log().contains(d.coordinate() + " <--- banned"), "non se rexeitou " + d.coordinate() + ":\n" + r.log());
        }
    }

    @Test
    void bannedDependencyInTestScopeFails() throws Exception {
        Run r = run("banned-test-scope", List.of(new Dep("net.sf.jt400", "jt400", "test")));
        assertNotEquals(0, r.exit(), r.log());
        assertRuleRan(r, "ban-ibmi-connectivity");
        assertTrue(r.log().contains("net.sf.jt400:jt400:jar:" + FAKE_VERSION) && r.log().contains("<--- banned"), r.log());
    }

    @Test
    void bannedTransitiveDependencyFails() throws Exception {
        Dep wrapper = new Dep("org.example.synthetic", "innocent-wrapper", "test",
                List.of(new Dep("com.hierynomus", "sshj", "compile")));
        Run r = run("banned-transitive", List.of(wrapper));
        assertNotEquals(0, r.exit(), r.log());
        assertTrue(r.log().contains("com.hierynomus:sshj:jar:" + FAKE_VERSION), r.log());
    }

    @Test
    void allowedDependenciesDoNotProduceFalsePositives() throws Exception {
        Run r = run("allowed", List.of(
                new Dep("org.xerial", "sqlite-jdbc", "compile"),
                // Nomes parecidos que non deben coincidir cos patróns: com.ibmish non é com.ibm.*.
                new Dep("com.ibmish", "not-ibm", "test"),
                new Dep("org.example.synthetic", "plain-library", "test")));
        assertEquals(0, r.exit(), r.log());
        assertRuleRan(r, "ban-ibmi-connectivity");
        assertRuleRan(r, "allowlist-production-dependencies");
    }

    @Test
    void mapepireIsBlockedByGroupIdForBothVerifiedArtifactsAndAnyOther() throws Exception {
        // C1-D4: os dous artefactos verificados, en ámbito test (a lista de permitidas non actúa), e un artefacto do
        // mesmo groupId sen "mapepire" no nome, que só pode rexeitar o bloqueo do groupId completo.
        List<Dep> deps = List.of(
                new Dep("io.github.mapepire-ibmi", "mapepire-sdk", "test"),
                new Dep("io.github.mapepire-ibmi", "mapepire-jdbc", "test"),
                new Dep("io.github.mapepire-ibmi", "another-tool", "test"));
        Run r = run("mapepire-group", deps);
        assertNotEquals(0, r.exit(), r.log());
        assertRuleRan(r, "ban-ibmi-connectivity");
        for (Dep d : deps) {
            assertTrue(r.log().contains(d.coordinate()) && r.log().contains("<--- banned"), "non se rexeitou " + d.coordinate() + ":\n" + r.log());
        }
    }

    @Test
    void mapepireRuleHasNoFalsePositivesOnUnrelatedCoordinates() throws Exception {
        // Groupids parecidos pero distintos, e un groupId que contén "mapepire" cun artefacto que non o contén:
        // ningún está prohibido polas regras.
        Run r = run("mapepire-lookalikes", List.of(
                new Dep("io.github.mapepire-other", "client", "test"),
                new Dep("io.github.notmapepire", "tool", "test"),
                new Dep("org.example.synthetic", "map-epire", "test")));
        assertEquals(0, r.exit(), r.log());
        assertRuleRan(r, "ban-ibmi-connectivity");
    }

    @Test
    void childPathHasNoMaven() {
        // C1-D5: o proceso fillo non pode atopar ningún Maven global; só se usa a ruta absoluta escollida.
        for (String d : sanitizedPath().split(java.util.regex.Pattern.quote(java.io.File.pathSeparator))) {
            for (String exe : List.of("mvn", "mvn.cmd", "mvn.bat", "mvnw", "mvnw.cmd")) {
                assertFalse(Files.exists(Path.of(d, exe)), "o PATH reducido contén " + Path.of(d, exe));
            }
        }
    }

    @Test
    void wrapperLauncherRunsARealNegativeCaseWithoutGlobalMaven() throws Exception {
        // C1-D5: o mesmo caso negativo real executado co Maven Wrapper do repositorio, cun PATH sen Maven.
        Run r = run("wrapper-banned", List.of(new Dep("io.github.mapepire-ibmi", "mapepire-jdbc", "compile")), Launcher.WRAPPER);
        assertNotEquals(0, r.exit(), r.log());
        assertRuleRan(r, "ban-ibmi-connectivity");
        assertTrue(r.log().contains("io.github.mapepire-ibmi:mapepire-jdbc:jar:" + FAKE_VERSION + " <--- banned"), r.log());
        // E o caso permitido tamén pasa co wrapper.
        Run ok = run("wrapper-allowed", List.of(new Dep("org.xerial", "sqlite-jdbc", "compile")), Launcher.WRAPPER);
        assertEquals(0, ok.exit(), ok.log());
        assertRuleRan(ok, "allowlist-production-dependencies");
    }

    @Test
    void unapprovedProductionDependencyFailsTheAllowlist() throws Exception {
        Run r = run("unapproved-compile", List.of(new Dep("org.example.synthetic", "unapproved-library", "compile")));
        assertNotEquals(0, r.exit(), r.log());
        assertRuleRan(r, "allowlist-production-dependencies");
        // Só a parte ASCII da mensaxe, para non depender da codificación da consola.
        assertTrue(r.log().contains("C1-A: dependencia de produ"), r.log());
        assertTrue(r.log().contains("org.example.synthetic:unapproved-library:jar:" + FAKE_VERSION), r.log());
    }
}
