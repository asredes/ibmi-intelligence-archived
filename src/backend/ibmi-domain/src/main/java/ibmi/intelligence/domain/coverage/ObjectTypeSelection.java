package ibmi.intelligence.domain.coverage;

import ibmi.intelligence.domain.common.Require;
import java.util.List;
import java.util.TreeSet;

/**
 * Tipos de obxecto pedidos nunha listaxe (G-4; B4.10 "ámbito pedido (biblioteca, tipos)").
 * A cobertura dunha listaxe só vale para os tipos que se pediron: unha listaxe de {@code *PGM} non permite
 * afirmar a ausencia dun {@code *FILE}.
 *
 * @param all verdadeiro se se pediron todos os tipos
 * @param types tipos pedidos, ordenados e sen duplicados; baleiro se {@code all}
 */
public record ObjectTypeSelection(boolean all, List<String> types) {
    public ObjectTypeSelection {
        TreeSet<String> sorted = new TreeSet<>();
        for (String t : Require.noNullElements(types, "types")) {
            Require.nonBlank(t, "types[]");
            Require.that(sorted.add(t), Require.MODEL, "tipo duplicado na selección: " + t);
        }
        if (all) {
            Require.that(sorted.isEmpty(), "G-4", "unha selección de todos os tipos non enumera tipos");
        } else {
            Require.that(!sorted.isEmpty(), "G-4", "unha selección parcial debe enumerar polo menos un tipo");
        }
        types = List.copyOf(sorted);
    }

    public static ObjectTypeSelection allTypes() {
        return new ObjectTypeSelection(true, List.of());
    }

    public static ObjectTypeSelection of(String... types) {
        return new ObjectTypeSelection(false, List.of(types));
    }

    /** Cobre o tipo indicado? {@code null} significa "calquera tipo" e só o cobre unha selección completa. */
    public boolean covers(String type) {
        return all || (type != null && types.contains(type));
    }

    /** Forma textual estable: {@code ALL} ou {@code LIST:<t1>,<t2>}. */
    public String key() {
        return all ? "ALL" : "LIST:" + String.join(",", types);
    }
}
