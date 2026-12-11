package ibmi.intelligence.domain.extraction;

/** Motivo polo que un paso planificado non se iniciou (D-3). */
public enum NotAttemptedReason {
    /** A configuración do perfil non o permite (INV-COV-4). Require unha {@code PolicyRule}. */
    POLICY,
    /** Un paso anterior do que depende fallou. */
    PRIOR_FAILURE,
    /** O perfil de capacidades indica que a capacidade non está dispoñible. */
    CAPABILITY_UNAVAILABLE,
    /** A execución detívose (por exemplo, garda de identidade en MISMATCH). */
    RUN_ABORTED,
    /**
     * Non se puido establecer unha condición previa necesaria para executar a operación con seguridade (C5d, DC-2):
     * identificar a biblioteca na enumeración e demostrar que a súa colocación é consultable. Só nun snapshot I1-B3 e
     * só nun paso de inventario de obxectos de ámbito biblioteca (R-3); calquera outro uso é unha violación de modelo.
     * Non substitúe a {@link #PRIOR_FAILURE}, que require un fallo real dun paso anterior.
     */
    PREREQUISITE_NOT_ESTABLISHED
}
