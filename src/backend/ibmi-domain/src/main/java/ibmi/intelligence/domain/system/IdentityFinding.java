package ibmi.intelligence.domain.system;

import ibmi.intelligence.domain.common.Require;

/**
 * Un achado da garda de identidade. Os códigos son da nosa ferramenta (regras de A1.2.2), non de IBM.
 */
public record IdentityFinding(Code code, IdentifierType type, String detail) {
    public enum Code {
        /** Regra 1: o mesmo identificador, obtido por canles distintas, ten valores distintos. Deter. */
        CROSS_CHANNEL_DISCREPANCY,
        /** Regra 6: un identificador que debe coincidir ten un valor distinto do esperado. Deter. */
        EXPECTED_VALUE_MISMATCH,
        /** Regra 5: un identificador requirido figura como UNAVAILABLE. Identidade debilitada. */
        REQUIRED_IDENTIFIER_UNAVAILABLE,
        /** Un identificador requirido non aparece na observación (PD-1). */
        REQUIRED_IDENTIFIER_NOT_OBSERVED,
        /** Un identificador informativo difire do esperado. Rexístrase sen deter (PD-1, aprobada). */
        INFORMATIVE_VALUE_DIFFERS,
        /** Ningún identificador obrigatorio quedou confirmado: identidade non confirmada, bloquea (PD-1 modificada, G-3). */
        NO_MANDATORY_CONFIRMED
    }

    public IdentityFinding {
        Require.notNull(code, "code");
        Require.notNull(type, "type");
        Require.nonBlank(detail, "detail");
    }
}
