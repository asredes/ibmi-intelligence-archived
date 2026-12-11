package ibmi.intelligence.domain.hash;

/** Algoritmo de hash. Inv. 6.8.1 §26.5.1 propón SHA-256 e esixe rexistrar o algoritmo co resultado. */
public enum HashAlgorithm {
    SHA_256("sha256", "SHA-256", 64);

    private final String prefix;
    private final String jcaName;
    private final int hexLength;

    HashAlgorithm(String prefix, String jcaName, int hexLength) {
        this.prefix = prefix;
        this.jcaName = jcaName;
        this.hexLength = hexLength;
    }

    public String prefix() {
        return prefix;
    }

    public String jcaName() {
        return jcaName;
    }

    public int hexLength() {
        return hexLength;
    }

    public static HashAlgorithm fromPrefix(String prefix) {
        for (HashAlgorithm a : values()) {
            if (a.prefix.equals(prefix)) {
                return a;
            }
        }
        throw new IllegalArgumentException("Algoritmo de hash descoñecido: " + prefix);
    }
}
