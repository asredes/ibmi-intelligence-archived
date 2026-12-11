package ibmi.intelligence.domain.common;

import java.util.Collection;

/** Comprobacións de invariantes. Sempre lanzan {@link InvariantViolationException}. */
public final class Require {
    /** Identificador usado para validacións estruturais de campos (non é unha invariante de B5.10). */
    public static final String MODEL = "MODEL";

    private Require() {
    }

    public static <T> T notNull(T value, String field) {
        if (value == null) {
            throw new InvariantViolationException(MODEL, field + " é obrigatorio");
        }
        return value;
    }

    public static String nonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new InvariantViolationException(MODEL, field + " é obrigatorio e non pode estar baleiro");
        }
        return value;
    }

    public static void that(boolean condition, String invariant, String message) {
        if (!condition) {
            throw new InvariantViolationException(invariant, message);
        }
    }

    public static <C extends Collection<?>> C noNullElements(C values, String field) {
        notNull(values, field);
        for (Object v : values) {
            if (v == null) {
                throw new InvariantViolationException(MODEL, field + " contén un elemento nulo");
            }
        }
        return values;
    }
}
