package ibmi.intelligence.domain.common;

/**
 * Orixe dos datos dunha execución e do seu snapshot (decisión D-5).
 * É inmutable: unha execución SYNTHETIC nunca pasa a REAL nin se mestura con datos REAL.
 */
public enum DataOrigin {
    /** Datos construídos a man para probar a nosa lóxica. Non proban o comportamento de IBM i (B4.12). */
    SYNTHETIC,
    /** Datos observados nun sistema IBM i real. A pista L non os produce. */
    REAL
}
