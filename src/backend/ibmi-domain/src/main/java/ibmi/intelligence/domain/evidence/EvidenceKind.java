package ibmi.intelligence.domain.evidence;

/**
 * Tipos de evidencia de B5.5 usados en I-1. SOURCE_SPAN, COMPILED_REFERENCE e COMPILER_LISTING
 * dependen de incrementos posteriores (I-5, I-6) e non se declaran aínda.
 */
public enum EvidenceKind {
    /** Fila dun resultado de catálogo (canle CATALOG de GOLD-FULL 3.1). */
    CATALOG_ROW,
    /** Saída dunha orde ou resultado non tabular (por exemplo, un erro de conexión). */
    COMMAND_OUTPUT,
    /** Declaración dunha persoa. */
    HUMAN_DECLARATION,
    /** Resultado dunha normalización ou derivación, que referencia a evidencia orixinal e a regra (INV-EV-6). */
    DERIVED
}
