package ibmi.intelligence.domain.evidence;

/**
 * Conservación da evidencia (B5.5). A orde de forza úsase para INV-EV-2 (non elevar) e INV-EV-6
 * (unha evidencia derivada non pode ser máis forte que as súas orixes).
 */
public enum Preservation {
    /** Afirmación sen artefacto. */
    DECLARED(1),
    /** Copiado por unha persoa. */
    TRANSCRIBED(2),
    /** Artefacto orixinal conservado co seu hash. */
    PRIMARY_PRESERVED(3);

    private final int strength;

    Preservation(int strength) {
        this.strength = strength;
    }

    public int strength() {
        return strength;
    }

    public boolean isStrongerThan(Preservation other) {
        return strength > other.strength;
    }
}
