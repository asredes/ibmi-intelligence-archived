package ibmi.intelligence.domain.extraction;

import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.diagnostic.CodeKind;

/**
 * Aviso devolto pola canle nun paso executado (B4.10).
 *
 * @param authorizationRelated se unha regra versionada o clasificou como aviso de autorización (por exemplo 01548)
 * @param classificationRule regra que fixo a clasificación; obrigatoria se {@code authorizationRelated}
 */
public record StepWarning(CodeKind codeKind, String code, String messageLiteral, boolean authorizationRelated,
                          String classificationRule) {
    public StepWarning {
        Require.notNull(codeKind, "codeKind");
        Require.nonBlank(code, "code");
        Require.notNull(messageLiteral, "messageLiteral");
        if (authorizationRelated) {
            Require.that(classificationRule != null && !classificationRule.isBlank(), "INV-COV-3",
                    "un aviso clasificado como de autorización debe indicar a regra versionada que o clasificou");
        }
    }
}
