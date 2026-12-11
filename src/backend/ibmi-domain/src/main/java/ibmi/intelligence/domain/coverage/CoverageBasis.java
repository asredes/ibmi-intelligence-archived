package ibmi.intelligence.domain.coverage;

/** Orixe dun CoverageRecord. */
public enum CoverageBasis {
    /** Derivado dun único ExtractionStep (INV-COV-1). */
    STEP,
    /** Agregado dun ámbito pai a partir da súa enumeración e dos fillos esperados (INV-COV-2). */
    AGGREGATE
}
