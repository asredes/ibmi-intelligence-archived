package ibmi.intelligence.domain.extraction;

/** Causa dunha {@link RunInterruption} (C5b, modelo I1-B3). */
public enum InterruptionCause {
    /** O provedor fallou de forma inesperada na chamada: non hai resposta. */
    PROVIDER_FAILURE,
    /** O provedor declarou que non pode servir a operación (por exemplo, unha gravación inexistente). */
    PROVIDER_CANNOT_SERVE,
    /** Recibiuse unha resposta que a regra de clasificación non pode representar como paso. */
    UNREPRESENTABLE_RESPONSE
}
