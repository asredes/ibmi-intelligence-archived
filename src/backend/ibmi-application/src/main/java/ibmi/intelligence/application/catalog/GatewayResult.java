package ibmi.intelligence.application.catalog;

import ibmi.intelligence.application.catalog.operation.CatalogOperation;
import ibmi.intelligence.application.catalog.policy.AuthorizationDecision;
import ibmi.intelligence.application.catalog.response.ProviderResponse;
import ibmi.intelligence.domain.common.Require;
import java.time.Instant;

/** Resultado de executar unha operación dun plan aprobado. */
public sealed interface GatewayResult {

    int planIndex();

    /**
     * A operación enviouse ao provedor unha vez.
     *
     * @param startedAt inicio (reloxo inxectado no gateway)
     * @param durationMillis duración medida co mesmo reloxo
     */
    record Sent(int planIndex, CatalogOperation operation, ProviderResponse response, Instant startedAt,
                long durationMillis, String allowlistVersion) implements GatewayResult {
        public Sent {
            Require.notNull(operation, "operation");
            Require.notNull(response, "response");
            Require.notNull(startedAt, "startedAt");
            Require.that(durationMillis >= 0, Require.MODEL, "durationMillis non pode ser negativo");
            Require.nonBlank(allowlistVersion, "allowlistVersion");
        }
    }

    /**
     * A operación non se enviou porque a biblioteca non está permitida. No fluxo de extracción (C5) é exclusivamente
     * {@code NotAttempted(POLICY, ALLOWED_LIBRARIES)} ({@link AuthorizationDecision.LibraryNotAllowed#toNotAttempted}).
     */
    record NotSentByLibraryPolicy(int planIndex, AuthorizationDecision.LibraryNotAllowed decision)
            implements GatewayResult {
        public NotSentByLibraryPolicy {
            Require.notNull(decision, "decision");
        }
    }
}
