package ibmi.intelligence.application.catalog.response;

/**
 * Ata onde chegou a operación cando fallou o transporte. Consérvase para que C4/C5 non afirmen un envío que non
 * houbo: {@code StepExecution.Executed.sentText} significa "texto exacto enviado", e un {@link #NOT_SENT} non se pode
 * converter nun paso executado cun texto inventado. A correspondencia co dominio está pendente de C4/C5.
 */
public enum DeliveryState {
    /** Non se enviou nada (por exemplo, non se puido establecer a conexión). */
    NOT_SENT,
    /** Enviouse e non chegou ningunha resposta. */
    SENT_NO_RESPONSE,
    /** A resposta interrompeuse mentres se recibía. */
    INTERRUPTED_DURING_RESPONSE,
    /** O provedor non pode determinar o estado. */
    UNDETERMINED
}
