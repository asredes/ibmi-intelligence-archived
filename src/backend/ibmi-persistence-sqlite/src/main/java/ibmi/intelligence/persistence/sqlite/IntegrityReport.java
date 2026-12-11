package ibmi.intelligence.persistence.sqlite;

import java.util.List;

/**
 * Informe de verificación dun snapshot gardado. {@link #ok()} só é verdadeiro se non hai ningún achado.
 *
 * @param checks comprobacións executadas (para que o informe diga tamén que se verificou)
 */
public record IntegrityReport(String snapshotId, List<Finding> findings, List<String> checks) {
    public record Finding(String code, String detail) {
    }

    public IntegrityReport {
        findings = List.copyOf(findings);
        checks = List.copyOf(checks);
    }

    public boolean ok() {
        return findings.isEmpty();
    }

    public boolean has(String code) {
        return findings.stream().anyMatch(f -> f.code().equals(code));
    }
}
