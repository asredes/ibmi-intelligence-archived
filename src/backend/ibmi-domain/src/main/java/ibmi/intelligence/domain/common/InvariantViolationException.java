package ibmi.intelligence.domain.common;

/**
 * Violación dunha invariante do modelo. {@link #invariant()} identifica a regra
 * (por exemplo {@code INV-COV-1} de ARCHITECTURE_PHASE_A_B v0.3 B5.10, ou unha decisión
 * de docs/decisions/I-1_IMPLEMENTATION_DECISIONS.md como {@code D-3}).
 */
public final class InvariantViolationException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    private final String invariant;

    public InvariantViolationException(String invariant, String message) {
        super("[" + invariant + "] " + message);
        this.invariant = invariant;
    }

    public String invariant() {
        return invariant;
    }
}
