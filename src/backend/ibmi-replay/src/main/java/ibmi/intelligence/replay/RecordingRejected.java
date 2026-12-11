package ibmi.intelligence.replay;

/**
 * Un conxunto de gravacións non é válido. A carga é todo ou nada: unha soa gravación non válida rexeita o conxunto
 * enteiro, polo que nunca se serve un conxunto parcial.
 *
 * <p>{@link #rule()} identifica a regra incumprida (por exemplo {@code PATH_LINK} ou {@code PAYLOAD_HASH}), para que
 * os tests comproben a causa exacta e non só que houbo un erro.
 */
public final class RecordingRejected extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final String rule;
    private final String source;

    public RecordingRejected(String rule, String source, String message) {
        this(rule, source, message, null);
    }

    public RecordingRejected(String rule, String source, String message, Throwable cause) {
        super(rule + " [" + source + "]: " + message, cause);
        this.rule = rule;
        this.source = source;
    }

    /** Regra incumprida. */
    public String rule() {
        return rule;
    }

    /** Ficheiro ou elemento afectado. */
    public String source() {
        return source;
    }
}
