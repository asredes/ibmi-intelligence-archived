package ibmi.intelligence.application.catalog.provider;

/**
 * Tipo de provedor. Na pista L só existe a reprodución de gravacións (C3); os provedores reais non se declaran antes
 * de abrir as portas de B9.2. O nome escríbese en {@code ProviderDescriptor.kind} do dominio.
 */
public enum ProviderKind {
    REPLAY
}
