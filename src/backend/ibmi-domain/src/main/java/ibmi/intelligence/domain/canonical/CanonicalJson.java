package ibmi.intelligence.domain.canonical;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Serialización JSON canónica da regra CANON-V1 (Proposta nova, D-4; non validada pola investigación).
 *
 * <p>Regras:
 * <ol>
 *   <li>Só se admiten obxectos ({@link Map} con claves {@link String} ASCII imprimibles), listas
 *       ({@link List}), cadeas, enteiros ({@link Integer}, {@link Long}), booleanos e {@code null}.
 *       Calquera outro tipo, incluídos os números decimais, rexéitase.</li>
 *   <li>As claves ordénanse por orde de código. Ao seren ASCII, coincide coa orde dos bytes UTF-8.</li>
 *   <li>Sen espazos nin saltos de liña entre elementos.</li>
 *   <li>Cadeas: escápanse a comiña dobre e a barra invertida; os controis U+0008, U+0009, U+000A,
 *       U+000C e U+000D coas formas curtas de JSON (b, t, n, f, r); o resto de controis menores que
 *       U+0020 coa forma de escape unicode de catro díxitos hexadecimais en minúsculas. Os demais
 *       caracteres escríbense literalmente. Un substituto UTF-16 desemparellado rexéitase.</li>
 *   <li>A saída codifícase en UTF-8.</li>
 * </ol>
 * A orde das listas forma parte do contido: quen constrúe a estrutura debe ordenalas de forma determinista.
 */
public final class CanonicalJson {
    public static final String RULE_ID = "CANON-V1";

    private CanonicalJson() {
    }

    public static String write(Object value) {
        StringBuilder sb = new StringBuilder();
        writeValue(sb, value);
        return sb.toString();
    }

    public static byte[] writeUtf8(Object value) {
        return write(value).getBytes(StandardCharsets.UTF_8);
    }

    private static void writeValue(StringBuilder sb, Object value) {
        if (value == null) {
            sb.append("null");
        } else if (value instanceof String s) {
            writeString(sb, s);
        } else if (value instanceof Boolean b) {
            sb.append(b ? "true" : "false");
        } else if (value instanceof Integer || value instanceof Long) {
            sb.append(value);
        } else if (value instanceof Map<?, ?> map) {
            writeObject(sb, map);
        } else if (value instanceof List<?> list) {
            sb.append('[');
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) {
                    sb.append(',');
                }
                writeValue(sb, list.get(i));
            }
            sb.append(']');
        } else {
            throw new IllegalArgumentException("Tipo non admitido en " + RULE_ID + ": " + value.getClass().getName());
        }
    }

    private static void writeObject(StringBuilder sb, Map<?, ?> map) {
        List<String> keys = new ArrayList<>(map.size());
        for (Object k : map.keySet()) {
            if (!(k instanceof String key)) {
                throw new IllegalArgumentException("Clave non textual en " + RULE_ID + ": " + k);
            }
            for (int i = 0; i < key.length(); i++) {
                char c = key.charAt(i);
                if (c < 0x20 || c > 0x7e) {
                    throw new IllegalArgumentException("Clave non ASCII imprimible en " + RULE_ID + ": " + key);
                }
            }
            keys.add(key);
        }
        keys.sort(null);
        sb.append('{');
        for (int i = 0; i < keys.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            writeString(sb, keys.get(i));
            sb.append(':');
            writeValue(sb, map.get(keys.get(i)));
        }
        sb.append('}');
    }

    private static void writeString(StringBuilder sb, String s) {
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isHighSurrogate(c)) {
                if (i + 1 >= s.length() || !Character.isLowSurrogate(s.charAt(i + 1))) {
                    throw new IllegalArgumentException("Substituto UTF-16 desemparellado en " + RULE_ID);
                }
                sb.append(c).append(s.charAt(++i));
                continue;
            }
            if (Character.isLowSurrogate(c)) {
                throw new IllegalArgumentException("Substituto UTF-16 desemparellado en " + RULE_ID);
            }
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\t' -> sb.append("\\t");
                case '\n' -> sb.append("\\n");
                case '\f' -> sb.append("\\f");
                case '\r' -> sb.append("\\r");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append('"');
    }
}
