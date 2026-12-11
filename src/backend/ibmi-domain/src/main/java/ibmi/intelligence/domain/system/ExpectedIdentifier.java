package ibmi.intelligence.domain.system;

import ibmi.intelligence.domain.common.Require;

/** Un identificador esperado dun perfil, co seu papel (A1.2.2, regra 3). */
public record ExpectedIdentifier(IdentifierType type, IdentifierRole role, String value) {
    public ExpectedIdentifier {
        Require.notNull(type, "type");
        Require.notNull(role, "role");
        Require.notNull(value, "value");
    }
}
