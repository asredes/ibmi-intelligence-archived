package ibmi.intelligence.domain.snapshot;

import java.util.Optional;

/**
 * Modelos de contido que este código sabe canonicalizar e validar. Os hashes de modelos distintos non se comparan
 * entre si: o identificador do modelo forma parte do contido.
 *
 * <ul>
 *   <li>{@link #I1_B2}: Etapa B′. Conxelado: a súa forma canónica non cambia. Desde C5c só se crea indicándoo
 *       explicitamente.</li>
 *   <li>{@link #I1_B3}: C5b. Engade a entrega declarada dos pasos ({@code deliveryReport}, {@code attemptedText}) e
 *       a interrupción da execución ({@code RunInterruption}). Desde C5c é o modelo por defecto de
 *       {@code SnapshotBuilder} (D1).</li>
 * </ul>
 * I1-B1 non se coñece: non se reinterpreta.
 */
public enum ContentModel {
    I1_B2("I1-B2"),
    I1_B3("I1-B3");

    private final String id;

    ContentModel(String id) {
        this.id = id;
    }

    /** Identificador literal do modelo, tal como aparece no contido, no manifesto e na base de datos. */
    public String id() {
        return id;
    }

    /** O modelo co identificador literal indicado, ou baleiro se este código non o coñece (por exemplo, I1-B1). */
    public static Optional<ContentModel> fromId(String id) {
        for (ContentModel m : values()) {
            if (m.id.equals(id)) {
                return Optional.of(m);
            }
        }
        return Optional.empty();
    }
}
