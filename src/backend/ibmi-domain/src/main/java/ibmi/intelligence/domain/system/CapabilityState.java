package ibmi.intelligence.domain.system;

/** Estados de capacidade (B5.1; RESEARCH_BASELINE §2.4 + UNAVAILABLE_BY_POLICY). */
public enum CapabilityState {
    AVAILABLE,
    UNAVAILABLE,
    UNAUTHORIZED,
    UNAVAILABLE_BY_POLICY,
    UNKNOWN
}
