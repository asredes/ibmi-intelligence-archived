package ibmi.intelligence.application.catalog.response;

import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.diagnostic.CodeKind;
import ibmi.intelligence.domain.diagnostic.Diagnostic;
import ibmi.intelligence.domain.diagnostic.DiagnosticSeverity;

/**
 * Informe local dun fallo de transporte, xerado pola ferramenta. <b>Non é unha resposta do sistema</b> e nunca vai
 * nos bytes do RawArtifact: intégrase como un {@link Diagnostic} de tipo TOOL (en C4/C5).
 *
 * @param providerId provedor que o xerou
 * @param providerVersion versión do provedor
 * @param code código da ferramenta (CodeKind TOOL)
 * @param messageLiteral mensaxe literal
 * @param rule regra versionada que o emitiu
 */
public record LocalFailureReport(String providerId, String providerVersion, String code, String messageLiteral,
                                 String rule) {
    public LocalFailureReport {
        Require.nonBlank(providerId, "providerId");
        Require.nonBlank(providerVersion, "providerVersion");
        Require.nonBlank(code, "code");
        Require.nonBlank(messageLiteral, "messageLiteral");
        Require.nonBlank(rule, "rule");
    }

    /**
     * Diagnóstico TOOL equivalente. Non cita ningunha evidencia: o informe non se apoia en ningún artefacto do
     * sistema.
     *
     * @param stepOrdinal paso ao que se refire, se xa se coñece; opcional
     */
    public Diagnostic toDiagnostic(Integer stepOrdinal) {
        return Diagnostic.of(DiagnosticSeverity.ERROR, CodeKind.TOOL, code,
                messageLiteral + " [provedor " + providerId + " " + providerVersion + "]", stepOrdinal, null, rule);
    }
}
