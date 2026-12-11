package ibmi.intelligence.application.catalog.response;

import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.snapshot.RawArtifact;

/**
 * Fallo de transporte: non houbo unha resposta completa do sistema (C2-D14).
 *
 * <ul>
 *   <li>{@code received} contén só os bytes chegados antes do fallo. Se non chegou nada, é un artefacto baleiro
 *       (o dominio xa o admite como resultado literal dun paso). Nunca se inventan bytes.</li>
 *   <li>A descrición do fallo vai en {@code localReport}, que é local e non procede do sistema.</li>
 *   <li>Con NOT_SENT ou SENT_NO_RESPONSE non se pode ter recibido nada: o artefacto debe estar baleiro.</li>
 *   <li>Unhas filas recibidas en parte nunca se presentan como resultado: este tipo non ten filas.</li>
 * </ul>
 *
 * @param attemptedText texto que se ía enviar ou que se enviou. Con NOT_SENT <b>non</b> se enviou
 */
public record TransportFailed(RawArtifact received, ResponseOrigin origin, String channel, String attemptedText,
                              DeliveryState delivery, LocalFailureReport localReport) implements ProviderResponse {
    public TransportFailed {
        Require.notNull(received, "received");
        Require.notNull(origin, "origin");
        Require.nonBlank(channel, "channel");
        Require.nonBlank(attemptedText, "attemptedText");
        Require.notNull(delivery, "delivery");
        Require.notNull(localReport, "localReport");
        if (delivery == DeliveryState.NOT_SENT || delivery == DeliveryState.SENT_NO_RESPONSE) {
            Require.that(received.size() == 0, "C2-D14",
                    "con " + delivery + " non se recibiu nada: o artefacto debe estar baleiro");
        }
    }
}
