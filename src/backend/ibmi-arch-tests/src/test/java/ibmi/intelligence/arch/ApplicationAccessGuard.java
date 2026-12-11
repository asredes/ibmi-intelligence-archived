package ibmi.intelligence.arch;

import ibmi.intelligence.arch.ConstantPoolReader.ClassInfo;
import ibmi.intelligence.arch.ConstantPoolReader.MemberRef;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Gardas de arquitectura de C2 sobre o bytecode compilado. Detectan erros do noso propio código; non son unha
 * fronteira de seguridade (ver as limitacións en {@link ConstantPoolReader} e en
 * docs/implementation/I-1_C2_APPLICATION_CONTRACTS.md).
 *
 * <ol>
 *   <li>Só as clases indicadas referencian o construtor dunha clase protexida (AuthorizedOperation, ApprovedPlan).</li>
 *   <li>Só o paquete do gateway invoca {@code execute(AuthorizedOperation)}, tanto polo tipo da interface como polo
 *       dunha implementación concreta (detéctase tamén polo descritor do método).</li>
 *   <li>Ningún outro módulo declara clases no paquete de ibmi-application (paquete partido).</li>
 *   <li>Reflexión que elude a encapsulación: {@code setAccessible}/{@code trySetAccessible} de
 *       {@code java.lang.reflect}, {@code MethodHandles.privateLookupIn} e {@code Unsafe}.</li>
 * </ol>
 */
final class ApplicationAccessGuard {
    static final String APPLICATION_PACKAGE = "ibmi/intelligence/application";
    static final String GATEWAY_PACKAGE = "ibmi/intelligence/application/catalog";
    static final String ALLOWLIST = "ibmi/intelligence/application/catalog/policy/OperationAllowlist";
    static final String AUTHORIZED_OPERATION = ALLOWLIST + "$AuthorizedOperation";
    static final String APPROVED_PLAN = ALLOWLIST + "$ApprovedPlan";
    static final String PROVIDER = "ibmi/intelligence/application/catalog/provider/CatalogQueryProvider";
    static final String EXECUTE_DESCRIPTOR = "(L" + AUTHORIZED_OPERATION
            + ";)Libmi/intelligence/application/catalog/response/ProviderResponse;";

    /** Regras de reflexión prohibidas no código CORE. */
    enum ReflectionRule {
        SET_ACCESSIBLE,
        PRIVATE_LOOKUP_IN,
        UNSAFE
    }

    record Finding(String rule, String referencingClass, String detail) {
        @Override
        public String toString() {
            return rule + ": " + referencingClass + " -> " + detail;
        }
    }

    private ApplicationAccessGuard() {
    }

    static List<Path> classFiles(Path root) throws IOException {
        if (!Files.isDirectory(root)) {
            return List.of();
        }
        try (Stream<Path> s = Files.walk(root)) {
            return s.filter(p -> p.toString().endsWith(".class")).sorted().toList();
        }
    }

    /** Garda 1: referencias ao construtor de {@code owner} fóra das clases permitidas. */
    static List<Finding> constructorReferences(List<Path> classes, String owner, Set<String> allowed)
            throws IOException {
        List<Finding> out = new ArrayList<>();
        for (Path c : classes) {
            ClassInfo info = ConstantPoolReader.read(c);
            for (MemberRef r : info.memberRefs()) {
                if (r.isMethod() && r.owner().equals(owner) && r.name().equals("<init>")
                        && !allowed.contains(info.thisClass())) {
                    out.add(new Finding("CONSTRUCTOR", info.thisClass(), owner + ".<init>" + r.descriptor()));
                }
            }
        }
        return out;
    }

    /** Garda 2: invocacións de {@code execute(AuthorizedOperation)} fóra do paquete permitido. */
    static List<Finding> providerExecuteCalls(List<Path> classes, String allowedPackage) throws IOException {
        List<Finding> out = new ArrayList<>();
        for (Path c : classes) {
            ClassInfo info = ConstantPoolReader.read(c);
            for (MemberRef r : info.memberRefs()) {
                boolean executeCall = r.isMethod() && r.name().equals("execute")
                        && (r.owner().equals(PROVIDER) || r.descriptor().equals(EXECUTE_DESCRIPTOR));
                if (executeCall && !info.packageName().equals(allowedPackage)) {
                    out.add(new Finding("PROVIDER_EXECUTE", info.thisClass(), r.owner() + "." + r.name()
                            + r.descriptor()));
                }
            }
        }
        return out;
    }

    /** Garda 3: clases dentro do paquete de ibmi-application nun directorio de clases doutro módulo. */
    static List<Finding> splitPackage(Path classesRoot) throws IOException {
        List<Finding> out = new ArrayList<>();
        Path pkg = classesRoot.resolve(APPLICATION_PACKAGE);
        for (Path c : classFiles(pkg)) {
            out.add(new Finding("SPLIT_PACKAGE", classesRoot.relativize(c).toString().replace('\\', '/'),
                    "clase no paquete de ibmi-application fóra do módulo"));
        }
        return out;
    }

    /** Garda 4: reflexión que elude a encapsulación. */
    static List<Finding> reflection(List<Path> classes) throws IOException {
        List<Finding> out = new ArrayList<>();
        for (Path c : classes) {
            ClassInfo info = ConstantPoolReader.read(c);
            for (MemberRef r : info.memberRefs()) {
                if (r.isMethod() && r.owner().startsWith("java/lang/reflect/")
                        && (r.name().equals("setAccessible") || r.name().equals("trySetAccessible"))) {
                    out.add(new Finding(ReflectionRule.SET_ACCESSIBLE.name(), info.thisClass(), r.owner() + "." + r.name()));
                }
                if (r.isMethod() && r.owner().equals("java/lang/invoke/MethodHandles")
                        && r.name().equals("privateLookupIn")) {
                    out.add(new Finding(ReflectionRule.PRIVATE_LOOKUP_IN.name(), info.thisClass(),
                            r.owner() + "." + r.name()));
                }
            }
            for (String s : info.utf8()) {
                if (s.contains("sun/misc/Unsafe") || s.contains("jdk/internal/misc/Unsafe")
                        || s.contains("sun.misc.Unsafe") || s.contains("jdk.internal.misc.Unsafe")) {
                    out.add(new Finding(ReflectionRule.UNSAFE.name(), info.thisClass(), s));
                }
            }
        }
        return out;
    }
}
