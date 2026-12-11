package ibmi.intelligence.domain.system;

/** Papel dun identificador en {@code expected_identity} (A1.2.2, regra 3). */
public enum IdentifierRole {
    /** Obrigatorio (ID-SYS e ID-SER se as capacidades o permiten). */
    MANDATORY,
    /** Discriminador de partición (ID-PART se está dispoñible). */
    PARTITION_DISCRIMINATOR,
    /** Identificador da canle (ID-SSH). */
    CHANNEL,
    /** Informativo (ID-RDB, ID-HOST, ID-VSER). */
    INFORMATIVE;

    /** Os papeis cuxa discrepancia obriga a deter. */
    public boolean mustMatch() {
        return this != INFORMATIVE;
    }
}
