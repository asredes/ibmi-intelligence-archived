package ibmi.intelligence.arch;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Verificador de bytecode da Etapa C1 (C1-A). Le o <em>constant pool</em> de cada ficheiro {@code .class}
 * (formato da JVM Specification, capítulo 4.4) e comproba todas as cadeas {@code CONSTANT_Utf8}. Esas cadeas
 * conteñen os nomes das clases referenciadas, os descritores de campos e métodos e os literais de texto.
 *
 * <p><b>Que detecta:</b> calquera referencia estática a unha clase ou paquete prohibido (por nome interno
 * {@code java/net/Socket} ou por nome con puntos {@code java.net.Socket}, como nun {@code Class.forName} cun literal),
 * e literais de texto prohibidos (por exemplo {@code jdbc:as400:}).
 *
 * <p><b>Que non detecta</b> (non é un illamento absoluto da rede nin do sistema operativo):
 * <ul>
 *   <li>nomes construídos en tempo de execución (concatenación non constante, cifrado, lectura desde ficheiros);</li>
 *   <li>código nativo (JNI), axentes, {@code MethodHandles} construídos dinamicamente ou clases xeradas en execución;</li>
 *   <li>o bytecode das dependencias de terceiros (estas contrólanse coa lista de permitidas e prohibidas de Maven);</li>
 *   <li>a modificación externa dos ficheiros {@code .class} ou dos jar despois do build;</li>
 *   <li>conexións que faga a propia JVM ou o sistema operativo.</li>
 * </ul>
 */
public final class BytecodeScanner {

    /** Regra: un identificador e un patrón aplicado a cada cadea Utf8 do constant pool. */
    public enum Rule {
        NET_SOCKET("java/net/(Server|Datagram|Multicast)?Socket"),
        NET_HTTP_CLIENT("java/net/http/"),
        NET_URL("java/net/(Http)?URL"),
        NIO_NETWORK_CHANNEL("java/nio/channels/(Asynchronous)?(Server)?(Socket|Datagram)"),
        JAVAX_NET_SSL("javax/net/"),
        IBM_PACKAGE("com/ibm/"),
        SSH_LIBRARY("(com/jcraft/|net/schmizz/|org/apache/sshd/)"),
        MAPEPIRE("(?i)mapepire"),
        JNDI_RMI("(javax/naming/|java/rmi/)"),
        PROCESS_EXECUTION("java/lang/(ProcessBuilder|ProcessHandle|Process|Runtime)(?![A-Za-z0-9_])"),
        JDBC_AS400("(?i)jdbc:as400"),
        JDBC_NON_SQLITE("(?i)^jdbc:(?!sqlite:)"),
        /** Necesario para a futura API local (Etapa D); permitido só pola política LOCAL_HTTP_API. */
        LOCAL_HTTP_SERVER("com/sun/net/httpserver/"),
        /** Enderezos para enlazar a API local (Etapa D); permitido só pola política LOCAL_HTTP_API. */
        NET_INET_ADDRESS("java/net/Inet(4|6)?(Socket)?Address");

        private final Pattern internalName;
        private final Pattern dottedName;

        Rule(String regex) {
            this.internalName = Pattern.compile(regex);
            // A mesma regra aplicada ao nome con puntos (por exemplo, nun literal para Class.forName).
            this.dottedName = Pattern.compile(regex.replace("/", "\\."));
        }

        boolean matches(String utf8) {
            return internalName.matcher(utf8).find() || dottedName.matcher(utf8).find();
        }
    }

    /** Política por módulo. As excepcións están enumeradas aquí e en ningún outro sitio. */
    public enum Policy {
        /** Núcleo (dominio, persistencia e os futuros application e replay): ningunha vía de rede nin de procesos. */
        CORE(EnumSet.noneOf(Rule.class)),
        /**
         * Futura API local da Etapa D: só se permiten o servidor HTTP do JDK e os enderezos para enlazalo.
         * Seguen prohibidos os clientes de rede, SSL, IBM i, SSH, Mapepire, JNDI/RMI, procesos e JDBC distinto de SQLite.
         * Que o servidor enlace só a 127.0.0.1 non se pode ver no bytecode: haberá que comprobalo en execución (Etapa D).
         */
        LOCAL_HTTP_API(EnumSet.of(Rule.LOCAL_HTTP_SERVER, Rule.NET_INET_ADDRESS));

        private final Set<Rule> allowed;

        Policy(Set<Rule> allowed) {
            this.allowed = allowed;
        }

        public boolean allows(Rule r) {
            return allowed.contains(r);
        }
    }

    /** Infracción atopada nunha clase. */
    public record Violation(Path classFile, Rule rule, String constant) {
        @Override
        public String toString() {
            return classFile.getFileName() + ": " + rule + " <- \"" + constant + "\"";
        }
    }

    /** Resultado dun exame: clases lidas e infraccións. */
    public record Result(int classesScanned, List<Violation> violations) {
        public boolean clean() {
            return violations.isEmpty();
        }
    }

    private BytecodeScanner() {
    }

    /** Examina todos os {@code .class} baixo un directorio coa política indicada. */
    public static Result scanDirectory(Path root, Policy policy) throws IOException {
        List<Path> classes;
        try (Stream<Path> s = Files.walk(root)) {
            classes = s.filter(p -> p.toString().endsWith(".class")).sorted().toList();
        }
        List<Violation> violations = new ArrayList<>();
        for (Path c : classes) {
            violations.addAll(scanClass(c, policy));
        }
        return new Result(classes.size(), violations);
    }

    /** Examina un único ficheiro {@code .class}. */
    public static List<Violation> scanClass(Path classFile, Policy policy) throws IOException {
        List<Violation> out = new ArrayList<>();
        for (String s : utf8Constants(Files.readAllBytes(classFile))) {
            for (Rule r : Rule.values()) {
                if (!policy.allows(r) && r.matches(s)) {
                    out.add(new Violation(classFile, r, s));
                }
            }
        }
        return out;
    }

    /** Cadeas CONSTANT_Utf8 do constant pool (JVMS 4.4). Falla se o ficheiro non é un class file válido. */
    static List<String> utf8Constants(byte[] bytes) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes));
        if (in.readInt() != 0xCAFEBABE) {
            throw new IOException("non é un ficheiro class (número máxico incorrecto)");
        }
        in.readUnsignedShort(); // minor
        in.readUnsignedShort(); // major
        int count = in.readUnsignedShort();
        List<String> out = new ArrayList<>();
        for (int i = 1; i < count; i++) {
            int tag = in.readUnsignedByte();
            switch (tag) {
                case 1 -> out.add(in.readUTF()); // CONSTANT_Utf8 (UTF-8 modificado, con lonxitude u2)
                case 3, 4 -> in.skipNBytes(4); // Integer, Float
                case 5, 6 -> { // Long, Double: ocupan dúas entradas
                    in.skipNBytes(8);
                    i++;
                }
                case 7, 8, 16, 19, 20 -> in.skipNBytes(2); // Class, String, MethodType, Module, Package
                case 9, 10, 11, 12, 17, 18 -> in.skipNBytes(4); // refs, NameAndType, Dynamic, InvokeDynamic
                case 15 -> in.skipNBytes(3); // MethodHandle
                default -> throw new IOException(String.format(Locale.ROOT, "etiqueta de constant pool descoñecida %d na entrada %d", tag, i));
            }
        }
        return out;
    }
}
