package ibmi.intelligence.arch;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Lector do <em>constant pool</em> dun ficheiro {@code .class} (JVM Specification, 4.1 e 4.4) que resolve as
 * referencias a campos e métodos: propietario, nome e descritor. É necesario para as gardas de C2, que distinguen
 * <em>quen</em> referencia un construtor ou un método; o {@link BytecodeScanner} de C1 só examina cadeas Utf8 e non se
 * modifica.
 *
 * <p>Mesmas limitacións que C1: só ve referencias estáticas no bytecode compilado; non ve nomes construídos en tempo
 * de execución, reflexión con nomes non constantes, JNI, axentes nin bytecode modificado despois do build.
 */
final class ConstantPoolReader {

    /** Referencia a un campo ou método (CONSTANT_Fieldref, Methodref ou InterfaceMethodref). */
    record MemberRef(int tag, String owner, String name, String descriptor) {
        static final int FIELD = 9;
        static final int METHOD = 10;
        static final int INTERFACE_METHOD = 11;

        boolean isMethod() {
            return tag == METHOD || tag == INTERFACE_METHOD;
        }
    }

    /** Contido relevante dunha clase. */
    record ClassInfo(String thisClass, List<String> utf8, List<String> classConstants, List<MemberRef> memberRefs) {
        /** Paquete en forma interna (por exemplo {@code ibmi/intelligence/application/catalog}). */
        String packageName() {
            int i = thisClass.lastIndexOf('/');
            return i < 0 ? "" : thisClass.substring(0, i);
        }
    }

    private ConstantPoolReader() {
    }

    static ClassInfo read(Path classFile) throws IOException {
        return read(Files.readAllBytes(classFile));
    }

    static ClassInfo read(byte[] bytes) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes));
        if (in.readInt() != 0xCAFEBABE) {
            throw new IOException("non é un ficheiro class (número máxico incorrecto)");
        }
        in.readUnsignedShort();
        in.readUnsignedShort();
        int count = in.readUnsignedShort();
        int[] tags = new int[count];
        String[] utf8 = new String[count];
        int[] a = new int[count];
        int[] b = new int[count];
        for (int i = 1; i < count; i++) {
            int tag = in.readUnsignedByte();
            tags[i] = tag;
            switch (tag) {
                case 1 -> utf8[i] = in.readUTF();
                case 3, 4 -> in.skipNBytes(4);
                case 5, 6 -> {
                    in.skipNBytes(8);
                    i++;
                }
                case 7, 8, 16, 19, 20 -> a[i] = in.readUnsignedShort();
                case 9, 10, 11, 12, 17, 18 -> {
                    a[i] = in.readUnsignedShort();
                    b[i] = in.readUnsignedShort();
                }
                case 15 -> {
                    in.readUnsignedByte();
                    a[i] = in.readUnsignedShort();
                }
                default -> throw new IOException(String.format(Locale.ROOT,
                        "etiqueta de constant pool descoñecida %d na entrada %d", tag, i));
            }
        }
        in.readUnsignedShort(); // access_flags
        int thisClass = in.readUnsignedShort();
        List<String> strings = new ArrayList<>();
        List<String> classes = new ArrayList<>();
        List<MemberRef> refs = new ArrayList<>();
        for (int i = 1; i < count; i++) {
            switch (tags[i]) {
                case 1 -> strings.add(utf8[i]);
                case 7 -> classes.add(utf8[a[i]]);
                case 9, 10, 11 -> {
                    String owner = utf8[a[a[i]]];
                    int nat = b[i];
                    refs.add(new MemberRef(tags[i], owner, utf8[a[nat]], utf8[b[nat]]));
                }
                default -> {
                }
            }
        }
        return new ClassInfo(utf8[a[thisClass]], strings, classes, refs);
    }
}
