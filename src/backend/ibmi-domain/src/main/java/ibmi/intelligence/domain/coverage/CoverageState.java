package ibmi.intelligence.domain.coverage;

/**
 * Estados de cobertura dunha extracción sobre un ámbito (B5.7). Levan o prefixo {@code SCOPE_} para
 * non mesturarse coa cobertura do atributo dunha produción de GOLD-FULL 4.4 (B5.10).
 */
public enum CoverageState {
    SCOPE_COMPLETE,
    SCOPE_PARTIAL,
    SCOPE_UNAUTHORIZED,
    SCOPE_UNAVAILABLE,
    SCOPE_UNAVAILABLE_BY_POLICY,
    SCOPE_FAILED,
    SCOPE_NOT_ATTEMPTED
}
