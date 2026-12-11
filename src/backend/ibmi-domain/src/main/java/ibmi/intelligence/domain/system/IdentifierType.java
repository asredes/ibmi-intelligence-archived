package ibmi.intelligence.domain.system;

/**
 * Tipos de identificador de A1.2.1. Cada tipo identifica unha cousa distinta e
 * só se compara co mesmo tipo (A1.2.2, regras 1 e 2).
 */
public enum IdentifierType {
    /** Nome do sistema IBM i (atributo de rede SYSNAME). */
    ID_SYS("ID-SYS"),
    /** Nome da base de datos relacional local (*LOCAL). */
    ID_RDB("ID-RDB"),
    /** Hostname TCP/IP. Non se compara con ID-SYS. */
    ID_HOST("ID-HOST"),
    /** Número de serie (máquina física; non identifica unha partición por si só). */
    ID_SER("ID-SER"),
    /** Número de serie virtual. */
    ID_VSER("ID-VSER"),
    /** Identificador da partición. */
    ID_PART("ID-PART"),
    /** Chave de host SSH: identifica a canle, non o sistema. */
    ID_SSH("ID-SSH");

    private final String label;

    IdentifierType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
