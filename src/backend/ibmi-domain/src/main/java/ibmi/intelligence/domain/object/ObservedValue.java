package ibmi.intelligence.domain.object;

import ibmi.intelligence.domain.common.Require;

/**
 * Valor dunha columna nunha observación, sen interpretar.
 * Distingue un valor presente, un NULL devolto pola canle e unha columna que non existe no resultado.
 */
public record ObservedValue(Kind kind, String raw) {
    public enum Kind {
        /** A canle devolveu un valor (literal, como texto). */
        PRESENT,
        /** A canle devolveu NULL. */
        NULL,
        /** A columna non estaba no resultado (por exemplo, non existe nese release). */
        COLUMN_ABSENT
    }

    public ObservedValue {
        Require.notNull(kind, "kind");
        if (kind == Kind.PRESENT) {
            Require.notNull(raw, "raw");
        } else {
            Require.that(raw == null, Require.MODEL, "só un valor PRESENT leva texto");
        }
    }

    public static ObservedValue present(String raw) {
        return new ObservedValue(Kind.PRESENT, raw);
    }

    public static ObservedValue sqlNull() {
        return new ObservedValue(Kind.NULL, null);
    }

    public static ObservedValue columnAbsent() {
        return new ObservedValue(Kind.COLUMN_ABSENT, null);
    }
}
