package ibmi.intelligence.domain.extraction;

/**
 * Entrega dun paso segundo a declaración do provedor (C5b, modelo I1-B3).
 *
 * <p>É o que o provedor declara, non unha confirmación: ningún valor garante que o sistema recibise nin procesase o
 * texto. Nun provedor de reprodución, SENT significa que a gravación declara o envío; non houbo ningún envío real.
 */
public enum DeliveryReport {
    /** O provedor declara que enviou o texto ({@code sentText}). */
    SENT,
    /** O provedor declara que non enviou nada; consérvase o texto que se intentaba enviar ({@code attemptedText}). */
    NOT_SENT,
    /** O provedor non sabe se se enviou; consérvase o texto intentado ({@code attemptedText}). */
    UNDETERMINED
}
