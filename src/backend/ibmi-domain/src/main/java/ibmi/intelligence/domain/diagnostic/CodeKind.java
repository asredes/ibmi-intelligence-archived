package ibmi.intelligence.domain.diagnostic;

/**
 * Sistema ao que pertence un código literal (D-8). Non hai catálogo de códigos:
 * o código gárdase tal como o devolveu a canle ou, se é TOOL, como o emite a nosa ferramenta.
 */
public enum CodeKind {
    SQLSTATE,
    SQLCODE,
    MESSAGE_ID,
    TOOL
}
