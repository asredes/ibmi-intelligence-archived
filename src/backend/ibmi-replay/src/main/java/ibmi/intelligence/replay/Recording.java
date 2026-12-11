package ibmi.intelligence.replay;

import ibmi.intelligence.application.catalog.operation.OperationKind;
import ibmi.intelligence.application.catalog.response.DeliveryState;
import ibmi.intelligence.domain.hash.HashValue;
import ibmi.intelligence.domain.snapshot.Assumption;
import ibmi.intelligence.domain.snapshot.RawArtifact;
import java.util.List;
import java.util.SortedMap;

/**
 * Gravación cargada e validada. Inmutable.
 *
 * @param recordingId identificador (nome do sobre sen o sufixo)
 * @param envelopeHash SHA-256 dos bytes do sobre tal como se leron
 * @param assumptions supostos PV- declarados
 * @param operation operación de C2
 * @param parameters parámetros exactos (clave de busca xunto coa operación)
 * @param channel canle literal
 * @param sentText texto literal (sintético)
 * @param outcome resultado gravado
 * @param received bytes do artefacto: o contido sen cambios, ou baleiro se a gravación non ten contido
 * @param payloadHash hash declarado e comprobado do contido; null se o sobre non ten contido
 * @param decoded contido descodificado; só con {@link RecordingFormat.Outcome#RESPONDED}
 * @param delivery estado de entrega; só con {@link RecordingFormat.Outcome#TRANSPORT_FAILED}
 * @param failureCode código do informe local; só con fallo de transporte
 * @param failureMessage mensaxe do informe local (simula o erro do cliente local, non do sistema)
 */
public record Recording(String recordingId, HashValue envelopeHash, List<Assumption> assumptions,
                        OperationKind operation, SortedMap<String, String> parameters, String channel, String sentText,
                        RecordingFormat.Outcome outcome, RawArtifact received, HashValue payloadHash,
                        RecordingFormat.DecodedResult decoded, DeliveryState delivery, String failureCode,
                        String failureMessage) {

    public Recording {
        assumptions = List.copyOf(assumptions);
    }
}
