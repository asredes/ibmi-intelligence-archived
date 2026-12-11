package ibmi.intelligence.application.catalog.response;

import ibmi.intelligence.domain.snapshot.RawArtifact;

/**
 * Resposta dun provedor a unha operación autorizada (C2-D3, C2-D14). Distingue unha resposta recibida
 * ({@link Responded}) dun fallo de transporte ({@link TransportFailed}). Unha operación non executada non é unha
 * resposta: o provedor non se chega a chamar.
 *
 * <p>Non leva clasificación (StepOutcome, avisos de autorización): esa é a regra de C4.
 */
public sealed interface ProviderResponse permits Responded, TransportFailed {

    /**
     * Bytes recibidos da canle, exactamente, sen ningún texto local engadido (C2-D4). Se non se recibiu nada, é un
     * artefacto baleiro. Nunca contén texto xerado pola ferramenta.
     */
    RawArtifact received();

    /** De onde proceden os bytes recibidos. */
    ResponseOrigin origin();

    /** Canle literal usada polo provedor. */
    String channel();
}
