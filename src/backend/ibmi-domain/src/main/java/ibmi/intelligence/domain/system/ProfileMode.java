package ibmi.intelligence.domain.system;

/**
 * Modo da ferramenta (capa L1, B6.2). Vai no perfil, non nun parámetro da orde (B2.2, regra 4).
 * {@code STRICT_READ_ONLY} non garante nada no servidor: é un control do noso cliente.
 */
public enum ProfileMode {
    LAB,
    STRICT_READ_ONLY
}
