package ibmi.intelligence.domain.evidence;

import ibmi.intelligence.domain.common.Require;

/**
 * Proceso, regra e versión que produciron a evidencia (B5.5, {@code produced_by}; GOLD-FULL 3.2).
 *
 * @param rule regra versionada; obrigatoria para DERIVED (INV-EV-6)
 */
public record ProducedBy(String process, String rule, String version) {
    public ProducedBy {
        Require.nonBlank(process, "process");
        Require.nonBlank(version, "version");
        if (rule != null) {
            Require.nonBlank(rule, "rule");
        }
    }
}
