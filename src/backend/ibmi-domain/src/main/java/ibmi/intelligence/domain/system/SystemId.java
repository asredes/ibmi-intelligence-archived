package ibmi.intelligence.domain.system;

import ibmi.intelligence.domain.common.InvariantViolationException;
import ibmi.intelligence.domain.common.Require;
import java.util.regex.Pattern;

/**
 * Identificador lóxico dun sistema, asignado por nós (B5.1, D-10 da v0.3).
 * Non é un nome de sistema IBM i: a identidade observada compróbao, pero non o substitúe.
 * O formato (maiúsculas, díxitos e guión, ata 64) é unha convención nosa.
 */
public record SystemId(String value) {
    private static final Pattern FORMAT = Pattern.compile("[A-Z0-9][A-Z0-9-]{0,63}");

    public SystemId {
        Require.nonBlank(value, "systemId");
        if (!FORMAT.matcher(value).matches()) {
            throw new InvariantViolationException(Require.MODEL,
                    "SystemId inválido (convención: [A-Z0-9][A-Z0-9-]{0,63}): " + value);
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
