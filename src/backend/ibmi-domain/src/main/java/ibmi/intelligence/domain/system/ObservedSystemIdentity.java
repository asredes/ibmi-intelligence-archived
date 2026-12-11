package ibmi.intelligence.domain.system;

import ibmi.intelligence.domain.common.Require;
import java.util.List;

/**
 * Identidade observada nunha sesión (B5.1): conxunto de identificadores, cada un coa súa canle.
 * Pode haber varios valores do mesmo tipo obtidos por canles distintas (A1.2.2, regra 1).
 */
public record ObservedSystemIdentity(List<ObservedIdentifier> identifiers) {
    public ObservedSystemIdentity {
        identifiers = List.copyOf(Require.noNullElements(identifiers, "identifiers"));
    }

    public List<ObservedIdentifier> ofType(IdentifierType type) {
        return identifiers.stream().filter(i -> i.type() == type).toList();
    }
}
