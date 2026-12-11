package ibmi.intelligence.application.catalog.provider;

import java.util.Objects;

/**
 * O provedor lanzou unha excepción na chamada {@link CatalogQueryProvider#execute} (C5a). {@code CatalogGateway}
 * envolve <b>só</b> esa chamada: os erros propios do gateway (plan alleo, índice, elemento autorizado, resposta nula)
 * non se envolven, e os {@link Error} tampouco.
 *
 * <p>A excepción do provedor consérvase sen cambios como {@link #getCause() causa}. Se é un
 * {@link ProviderCannotServeOperation}, o provedor indica que non pode servir esa operación; calquera outra é un fallo
 * inesperado do provedor (o contrato pide devolver sempre {@code Responded} ou {@code TransportFailed}).
 *
 * <p>Non contén ningunha información do plan de extracción: a posición do elemento pertence a quen planifica.
 */
public final class ProviderInvocationException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    /** Mensaxe fixa e determinista: os detalles están na causa. */
    public static final String MESSAGE = "C2-GATEWAY: o provedor lanzou unha excepción na chamada execute";

    public ProviderInvocationException(RuntimeException cause) {
        super(MESSAGE, Objects.requireNonNull(cause, "cause"));
    }

    @Override
    public synchronized RuntimeException getCause() {
        return (RuntimeException) super.getCause();
    }
}
