package ibmi.intelligence.domain.query;

/**
 * Resposta a unha consulta de existencia (INV-COV-5; GOLD-FULL 3.4 "ausencia ≠ negación").
 */
public enum AbsenceAnswer {
    /** Hai polo menos unha observación que coincide. */
    PRESENT,
    /** Non hai observacións e a cobertura de todo o ámbito consultado é SCOPE_COMPLETE. */
    ABSENT,
    /** Non hai observacións, pero a cobertura non permite afirmar a ausencia. */
    UNKNOWN
}
