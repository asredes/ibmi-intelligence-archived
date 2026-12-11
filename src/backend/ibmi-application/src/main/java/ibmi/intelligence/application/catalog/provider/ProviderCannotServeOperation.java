package ibmi.intelligence.application.catalog.provider;

/**
 * O provedor non pode servir a operación pedida (C5a). É unha causa distinta dun fallo inesperado do provedor: non
 * describe o sistema nin o transporte, senón un límite do propio provedor (por exemplo, un provedor de reprodución sen
 * gravación para esa operación).
 *
 * <p>Os provedores lánzana desde {@link CatalogQueryProvider#execute}; o gateway envólvea en
 * {@link ProviderInvocationException}, e quen chama identifícaa coa causa ({@code instanceof}).
 */
public abstract class ProviderCannotServeOperation extends RuntimeException {
    private static final long serialVersionUID = 1L;

    protected ProviderCannotServeOperation(String message) {
        super(message);
    }
}
