package ibmi.intelligence.domain.extraction;

/**
 * Resultado clasificado dun paso executado. A clasificación faina unha regra versionada
 * ({@code classificationRule} en {@link StepExecution.Executed}); o resultado literal consérvase no RawArtifact.
 */
public enum StepOutcome {
    /** Rematou sen avisos. */
    COMPLETED,
    /** Rematou con avisos. Calquera aviso fai a cobertura, como mínimo, parcial (INV-COV-3). */
    COMPLETED_WITH_WARNINGS,
    /** Rexeitada por falta de autoridade. */
    UNAUTHORIZED,
    /** O servizo ou a función non está dispoñible no sistema. */
    UNAVAILABLE,
    /** Erro (conexión, sintaxe, outro). */
    FAILED
}
