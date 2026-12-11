package ibmi.intelligence.domain.system;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Garda de identidade (A1.2.2). Lóxica pura: non se conecta a ningún sistema.
 *
 * <ul>
 *   <li>Regra 1: o mesmo identificador por canles distintas con valores distintos → deter.</li>
 *   <li>Regra 2: identificadores de tipos distintos nunca se comparan entre si.</li>
 *   <li>Regras 3 e 6: un identificador que debe coincidir e ten outro valor → deter.</li>
 *   <li>Regra 5: un identificador requirido UNAVAILABLE → identidade debilitada, sen substitución.</li>
 *   <li>Regra 4: {@link #checkSeparation} entre dous perfís.</li>
 * </ul>
 * A comparación de valores é literal (sen normalizar maiúsculas nin espazos).
 */
public final class IdentityGuard {
    private IdentityGuard() {
    }

    public static IdentityCheckResult check(ExpectedIdentity expected, ObservedSystemIdentity observed) {
        List<IdentityFinding> findings = new ArrayList<>();
        boolean mismatch = false;
        boolean weakened = false;
        int mandatoryConfirmed = 0;

        // Regra 1: discrepancias entre canles do mesmo tipo, para todos os tipos observados.
        for (IdentifierType type : IdentifierType.values()) {
            Set<String> values = new LinkedHashSet<>();
            for (ObservedIdentifier o : observed.ofType(type)) {
                if (o.availability() == IdentifierAvailability.OBSERVED) {
                    values.add(o.value());
                }
            }
            if (values.size() > 1) {
                mismatch = true;
                findings.add(new IdentityFinding(IdentityFinding.Code.CROSS_CHANNEL_DISCREPANCY, type,
                        type.label() + " ten valores distintos segundo a canle: " + values.stream().sorted().toList()));
            }
        }

        // Regras 3, 5 e 6: comparación de cada identificador esperado co observado do mesmo tipo.
        for (ExpectedIdentifier e : expected.identifiers()) {
            List<ObservedIdentifier> obs = observed.ofType(e.type());
            List<ObservedIdentifier> withValue = obs.stream()
                    .filter(o -> o.availability() == IdentifierAvailability.OBSERVED).toList();
            if (e.role().mustMatch()) {
                if (obs.isEmpty()) {
                    weakened = true;
                    findings.add(new IdentityFinding(IdentityFinding.Code.REQUIRED_IDENTIFIER_NOT_OBSERVED, e.type(),
                            e.type().label() + " (" + e.role() + ") non aparece na identidade observada"));
                } else if (withValue.isEmpty()) {
                    weakened = true;
                    findings.add(new IdentityFinding(IdentityFinding.Code.REQUIRED_IDENTIFIER_UNAVAILABLE, e.type(),
                            e.type().label() + " (" + e.role() + ") non se puido obter (UNAVAILABLE)"));
                }
                boolean allEqual = !withValue.isEmpty();
                for (ObservedIdentifier o : withValue) {
                    if (!o.value().equals(e.value())) {
                        mismatch = true;
                        allEqual = false;
                        findings.add(new IdentityFinding(IdentityFinding.Code.EXPECTED_VALUE_MISMATCH, e.type(),
                                e.type().label() + " observado pola canle " + o.channel() + " non coincide co esperado"));
                    }
                }
                if (allEqual && e.role() == IdentifierRole.MANDATORY) {
                    mandatoryConfirmed++;
                }
            } else {
                for (ObservedIdentifier o : withValue) {
                    if (!o.value().equals(e.value())) {
                        findings.add(new IdentityFinding(IdentityFinding.Code.INFORMATIVE_VALUE_DIFFERS, e.type(),
                                e.type().label() + " (informativo) difire do valor rexistrado no perfil"));
                    }
                }
            }
        }

        // G-3 / PD-1 modificada: sen ningún obrigatorio confirmado, a identidade non está confirmada e bloquea.
        boolean unconfirmed = !mismatch && mandatoryConfirmed == 0;
        if (unconfirmed) {
            IdentifierType first = expected.identifiers().stream()
                    .filter(e -> e.role() == IdentifierRole.MANDATORY).map(ExpectedIdentifier::type)
                    .sorted().findFirst().orElseThrow();
            findings.add(new IdentityFinding(IdentityFinding.Code.NO_MANDATORY_CONFIRMED, first,
                    "ningún identificador obrigatorio quedou confirmado: non se pode verificar o sistema"));
        }
        findings.sort(Comparator.comparing((IdentityFinding f) -> f.code().name())
                .thenComparing(f -> f.type().name()).thenComparing(IdentityFinding::detail));
        IdentityCheckStatus status = mismatch ? IdentityCheckStatus.MISMATCH
                : unconfirmed ? IdentityCheckStatus.UNCONFIRMED
                : weakened ? IdentityCheckStatus.WEAKENED : IdentityCheckStatus.MATCH;
        return new IdentityCheckResult(status, findings);
    }

    /** Resultado da regra 4 de A1.2.2. */
    public enum SeparationResult {
        /** Os dous perfís difiren en ID-SYS. */
        DISTINCT,
        /** Non se pode garantir a separación: deter e decidir con intervención humana. */
        HUMAN_DECISION_REQUIRED
    }

    /**
     * Regra 4: os perfís de dúas máquinas deben diferir polo menos en ID-SYS.
     * Interpretación conservadora (pendente PD-2): se ID-SYS coincide ou falta nalgún perfil,
     * sempre se require decisión humana, aínda que outro discriminador difira.
     */
    public static SeparationResult checkSeparation(ExpectedIdentity a, ExpectedIdentity b) {
        Optional<ExpectedIdentifier> sysA = a.of(IdentifierType.ID_SYS);
        Optional<ExpectedIdentifier> sysB = b.of(IdentifierType.ID_SYS);
        if (sysA.isPresent() && sysB.isPresent() && !sysA.get().value().equals(sysB.get().value())) {
            return SeparationResult.DISTINCT;
        }
        return SeparationResult.HUMAN_DECISION_REQUIRED;
    }
}
