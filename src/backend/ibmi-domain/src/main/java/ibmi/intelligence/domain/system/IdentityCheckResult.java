package ibmi.intelligence.domain.system;

import ibmi.intelligence.domain.common.Require;
import java.util.List;

/** Resultado da garda de identidade. */
public record IdentityCheckResult(IdentityCheckStatus status, List<IdentityFinding> findings) {
    public IdentityCheckResult {
        Require.notNull(status, "status");
        findings = List.copyOf(Require.noNullElements(findings, "findings"));
    }
}
