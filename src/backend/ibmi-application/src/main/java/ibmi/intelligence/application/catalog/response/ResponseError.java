package ibmi.intelligence.application.catalog.response;

import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.diagnostic.CodeKind;

/** Erro literal devolto pola canle, sen clasificar (a clasificación é de C4). */
public record ResponseError(CodeKind codeKind, String code, String messageLiteral) {
    public ResponseError {
        Require.notNull(codeKind, "codeKind");
        Require.nonBlank(code, "code");
        Require.notNull(messageLiteral, "messageLiteral");
    }
}
