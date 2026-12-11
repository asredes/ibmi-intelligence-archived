package ibmi.intelligence.domain.system;

import ibmi.intelligence.domain.common.InvariantViolationException;

/**
 * Regras de configuración do perfil que poden deixar unha operación sen executar por política.
 * INV-COV-4: {@code SCOPE_UNAVAILABLE_BY_POLICY} só o asigna a configuración do perfil.
 * En I-1 só existe a regra de bibliotecas permitidas (B2.2, regra 5).
 */
public enum PolicyRule {
    /** A biblioteca do ámbito non está en {@code allowed_libraries} do perfil. */
    ALLOWED_LIBRARIES("profile:allowed_libraries");

    private final String id;

    PolicyRule(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static PolicyRule fromId(String id) {
        for (PolicyRule r : values()) {
            if (r.id.equals(id)) {
                return r;
            }
        }
        throw new InvariantViolationException("INV-COV-4", "regra de política descoñecida: " + id);
    }
}
