package ibmi.intelligence.replay;

import ibmi.intelligence.application.catalog.provider.ProviderCannotServeOperation;
import java.util.Collections;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Non hai gravación para unha operación autorizada (C3-D2). É un erro do conxunto de proba, <b>non</b> un feito do
 * transporte nin un resultado baleiro: por iso non se representa como {@code TransportFailed} nin como unha resposta
 * sen filas.
 *
 * <p>C5a: é un {@link ProviderCannotServeOperation}. O gateway envólvea en {@code ProviderInvocationException}, que a
 * conserva sen cambios como causa.
 */
public final class RecordingNotFound extends ProviderCannotServeOperation {
    private static final long serialVersionUID = 1L;

    private final String operationId;
    private final transient SortedMap<String, String> parameters;

    public RecordingNotFound(String operationId, SortedMap<String, String> parameters) {
        super("non hai gravación para " + operationId + " " + parameters);
        this.operationId = operationId;
        this.parameters = Collections.unmodifiableSortedMap(new TreeMap<>(parameters));
    }

    public String operationId() {
        return operationId;
    }

    public SortedMap<String, String> parameters() {
        return parameters;
    }
}
