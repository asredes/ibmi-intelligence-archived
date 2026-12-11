package ibmi.intelligence.persistence.sqlite;

/** Erro de persistencia. {@link #rule()} identifica a regra afectada (por exemplo D-5 ou B5.4) cando procede. */
public class PersistenceException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    private final String rule;

    public PersistenceException(String rule, String message) {
        super("[" + rule + "] " + message);
        this.rule = rule;
    }

    public PersistenceException(String rule, String message, Throwable cause) {
        super("[" + rule + "] " + message, cause);
        this.rule = rule;
    }

    public String rule() {
        return rule;
    }
}
