package ibmi.intelligence.application.extraction;

/**
 * Un pedido produciría dous elementos do plan coa mesma clave canónica (PS-2, I-1_C5D.md §2.2). O planificador
 * rexéitao antes do preflight e sen chamar ao provedor; nunca fusiona nin elimina elementos en silencio.
 *
 * <p>Esta política só se aplica ao pedido que se vai executar. O dominio admite claves repetidas nun snapshot
 * (reintentos, PD-5): a clave canónica é descritiva, non un identificador único.
 */
public final class DuplicatePlanElement extends RuntimeException {
    private final String canonicalKey;
    private final int firstPosition;
    private final int secondPosition;

    /**
     * @param canonicalKey clave canónica repetida ({@link ExtractionPlanner#canonicalKey})
     * @param firstPosition posición no plan (desde 1) do primeiro elemento coa clave
     * @param secondPosition posición no plan do elemento repetido
     */
    public DuplicatePlanElement(String canonicalKey, int firstPosition, int secondPosition) {
        super("C5D-PLAN: o pedido repite un elemento do plan (posicións " + firstPosition + " e " + secondPosition
                + "): " + canonicalKey);
        this.canonicalKey = canonicalKey;
        this.firstPosition = firstPosition;
        this.secondPosition = secondPosition;
    }

    public String canonicalKey() {
        return canonicalKey;
    }

    public int firstPosition() {
        return firstPosition;
    }

    public int secondPosition() {
        return secondPosition;
    }
}
