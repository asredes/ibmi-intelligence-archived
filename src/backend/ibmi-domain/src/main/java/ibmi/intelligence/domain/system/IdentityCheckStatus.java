package ibmi.intelligence.domain.system;

/**
 * Resultado global da garda de identidade (A1.2.2; B2.2, regra 2; G-3/PD-1 da Etapa B′).
 * Só MATCH e WEAKENED permiten continuar a extracción.
 */
public enum IdentityCheckStatus {
    /** Confirmada: todos os identificadores que deben coincidir observáronse e coinciden. */
    MATCH,
    /** Debilitada: sen discrepancias, polo menos un obrigatorio confirmado e algún requirido sen obter (regra 5). */
    WEAKENED,
    /** Non confirmada: sen discrepancias, pero ningún identificador obrigatorio confirmado. Bloquea. */
    UNCONFIRMED,
    /** Incompatible: discrepancia (regras 1 e 6). Bloquea. */
    MISMATCH;

    /** Permite executar operacións despois da comprobación de identidade. */
    public boolean allowsExtraction() {
        return this == MATCH || this == WEAKENED;
    }
}
