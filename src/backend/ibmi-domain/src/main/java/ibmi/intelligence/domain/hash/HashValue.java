package ibmi.intelligence.domain.hash;

import ibmi.intelligence.domain.common.InvariantViolationException;
import ibmi.intelligence.domain.common.Require;

/** Valor de hash co seu algoritmo. Representación textual: {@code sha256:<64 hex en minúsculas>}. */
public record HashValue(HashAlgorithm algorithm, String hex) {
    public HashValue {
        Require.notNull(algorithm, "algorithm");
        Require.notNull(hex, "hex");
        if (hex.length() != algorithm.hexLength()
                || !hex.chars().allMatch(c -> (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f'))) {
            throw new InvariantViolationException(Require.MODEL, "hash " + algorithm.prefix()
                    + " inválido: debe ter " + algorithm.hexLength() + " díxitos hexadecimais en minúsculas");
        }
    }

    public static HashValue parse(String text) {
        Require.nonBlank(text, "hash");
        int colon = text.indexOf(':');
        if (colon <= 0) {
            throw new InvariantViolationException(Require.MODEL, "hash sen prefixo de algoritmo: " + text);
        }
        return new HashValue(HashAlgorithm.fromPrefix(text.substring(0, colon)), text.substring(colon + 1));
    }

    @Override
    public String toString() {
        return algorithm.prefix() + ":" + hex;
    }
}
