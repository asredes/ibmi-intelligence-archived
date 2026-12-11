package ibmi.intelligence.domain.system;

import ibmi.intelligence.domain.common.Require;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * {@code expected_identity} dun perfil (A1.2.2, regra 3): un conxunto de identificadores, non un nome.
 * Non se actualiza automaticamente (regra 6): un cambio require unha nova declaración humana.
 *
 * @param declarationEvidenceId evidencia HUMAN_DECLARATION que rexistra quen fixou a identidade (opcional)
 */
public record ExpectedIdentity(SystemId systemId, List<ExpectedIdentifier> identifiers, String declarationEvidenceId) {
    public ExpectedIdentity {
        Require.notNull(systemId, "systemId");
        identifiers = List.copyOf(Require.noNullElements(identifiers, "identifiers"));
        Set<IdentifierType> seen = new HashSet<>();
        for (ExpectedIdentifier e : identifiers) {
            Require.that(seen.add(e.type()), "A1.2.2-3", "tipo de identificador esperado duplicado: " + e.type().label());
        }
        Require.that(identifiers.stream().anyMatch(e -> e.role() == IdentifierRole.MANDATORY), "A1.2.2-3",
                "expected_identity debe ter polo menos un identificador obrigatorio");
        if (declarationEvidenceId != null) {
            Require.nonBlank(declarationEvidenceId, "declarationEvidenceId");
        }
    }

    public Optional<ExpectedIdentifier> of(IdentifierType type) {
        return identifiers.stream().filter(e -> e.type() == type).findFirst();
    }
}
