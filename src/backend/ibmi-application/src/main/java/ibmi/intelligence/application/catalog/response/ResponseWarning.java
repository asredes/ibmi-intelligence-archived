package ibmi.intelligence.application.catalog.response;

import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.diagnostic.CodeKind;

/**
 * Aviso literal devolto pola canle, sen clasificar. A clasificación (por exemplo, se 01548 é un aviso de
 * autorización) é de C4.
 */
public record ResponseWarning(CodeKind codeKind, String code, String messageLiteral) {
    public ResponseWarning {
        Require.notNull(codeKind, "codeKind");
        Require.nonBlank(code, "code");
        Require.notNull(messageLiteral, "messageLiteral");
    }
}
