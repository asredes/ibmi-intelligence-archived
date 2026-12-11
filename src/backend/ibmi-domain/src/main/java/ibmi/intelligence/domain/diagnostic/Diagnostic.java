package ibmi.intelligence.domain.diagnostic;

import ibmi.intelligence.domain.canonical.CanonicalJson;
import ibmi.intelligence.domain.common.InvariantViolationException;
import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.hash.Sha256;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Diagnóstico mínimo (D-8): erro, aviso ou información, co código literal se existe.
 * Non hai catálogo de códigos: non se interpreta o código máis aló do que indique a regra citada.
 * O identificador derívase do contido ({@code dg:} + SHA-256 coa etiqueta {@code DIAGNOSTIC-ID-V1}).
 *
 * @param codeKind e {@code code} van xuntos ou ambos nulos
 * @param messageLiteral mensaxe literal (da canle ou da ferramenta)
 * @param stepOrdinal paso ao que se refire; opcional
 * @param evidenceId evidencia que o sustenta; opcional
 * @param rule regra versionada que o emitiu; opcional
 */
public record Diagnostic(String id, DiagnosticSeverity severity, CodeKind codeKind, String code, String messageLiteral,
                         Integer stepOrdinal, String evidenceId, String rule) {
    public static final String ID_RULE = "DIAGNOSTIC-ID-V1";

    public Diagnostic {
        Require.notNull(severity, "severity");
        Require.that((codeKind == null) == (code == null), Require.MODEL, "codeKind e code van xuntos");
        if (code != null) {
            Require.nonBlank(code, "code");
        }
        Require.nonBlank(messageLiteral, "messageLiteral");
        Require.that(stepOrdinal == null || stepOrdinal >= 1, Require.MODEL, "stepOrdinal comeza en 1");
        String computed = "dg:" + Sha256.ofLabelled(ID_RULE, CanonicalJson.writeUtf8(
                content(severity, codeKind, code, messageLiteral, stepOrdinal, evidenceId, rule))).hex();
        if (id == null) {
            id = computed;
        } else if (!id.equals(computed)) {
            throw new InvariantViolationException(Require.MODEL, "o identificador do diagnóstico non corresponde ao contido");
        }
    }

    public static Diagnostic of(DiagnosticSeverity severity, CodeKind codeKind, String code, String messageLiteral,
                                Integer stepOrdinal, String evidenceId, String rule) {
        return new Diagnostic(null, severity, codeKind, code, messageLiteral, stepOrdinal, evidenceId, rule);
    }

    public Map<String, Object> canonical() {
        Map<String, Object> m = content(severity, codeKind, code, messageLiteral, stepOrdinal, evidenceId, rule);
        m.put("id", id);
        return m;
    }

    private static Map<String, Object> content(DiagnosticSeverity severity, CodeKind codeKind, String code,
                                               String messageLiteral, Integer stepOrdinal, String evidenceId,
                                               String rule) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("severity", severity.name());
        m.put("codeKind", codeKind == null ? null : codeKind.name());
        m.put("code", code);
        m.put("message", messageLiteral);
        m.put("step", stepOrdinal == null ? null : stepOrdinal.longValue());
        m.put("evidenceId", evidenceId);
        m.put("rule", rule);
        return m;
    }
}
