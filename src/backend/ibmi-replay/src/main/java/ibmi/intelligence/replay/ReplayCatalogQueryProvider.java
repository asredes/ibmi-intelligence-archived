package ibmi.intelligence.replay;

import ibmi.intelligence.application.catalog.operation.CatalogOperation;
import ibmi.intelligence.application.catalog.policy.OperationAllowlist;
import ibmi.intelligence.application.catalog.provider.CatalogContract;
import ibmi.intelligence.application.catalog.provider.CatalogQueryProvider;
import ibmi.intelligence.application.catalog.provider.ProviderKind;
import ibmi.intelligence.application.catalog.provider.ProviderManifest;
import ibmi.intelligence.application.catalog.response.LocalFailureReport;
import ibmi.intelligence.application.catalog.response.ProviderResponse;
import ibmi.intelligence.application.catalog.response.Responded;
import ibmi.intelligence.application.catalog.response.ResponseOrigin;
import ibmi.intelligence.application.catalog.response.TransportFailed;
import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.extraction.ProviderDescriptor;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Provedor de reprodución de gravacións SINTÉTICAS (C3). Implementa o contrato de C2 sen cambiar a súa semántica.
 *
 * <p><b>Tres fases separadas:</b>
 * <ol>
 *   <li><b>Carga</b> ({@link RecordingLoader}, antes de construír o provedor): le e valida todo o conxunto, tamén as
 *       gravacións de bibliotecas que despois non se permitan. Ler ficheiros sintéticos non é executar unha consulta:
 *       non se serve nada.</li>
 *   <li><b>Preflight</b> (gateway de C2): puro; só usa o manifesto, que aquí se constrúe unha vez.</li>
 *   <li><b>Execución</b> ({@link #execute}): só a través do gateway, cun elemento autorizado. Serve desde memoria, sen
 *       acceder ao sistema de ficheiros. Non consome nin reconstrúe o elemento: verificalo é do gateway.</li>
 * </ol>
 *
 * <p>Sen gravación para a operación e os parámetros exactos lanza {@link RecordingNotFound} (C3-D2).
 */
public final class ReplayCatalogQueryProvider implements CatalogQueryProvider {
    public static final String FOOTPRINT = "Sen pegada: le só ficheiros locais ao iniciar (reprodución sintética)";
    /** Regra do informe local dun fallo gravado. */
    public static final String FAILURE_RULE = RecordingFormat.FORMAT;
    public static final List<String> LIMITATIONS = List.of(
            "SINTÉTICO: reproduce gravacións sintéticas; non valida o comportamento de IBM i (B4.12)",
            "SYN-RESULT-V1 é un formato propio; non representa ningún formato de transporte de IBM i",
            "As operacións declaradas son as que teñen gravación; non son capacidades comprobadas");

    private final ProviderManifest manifest;
    private final Map<RecordingSet.Key, ProviderResponse> responses;

    public ReplayCatalogQueryProvider(RecordingSet recordings, String providerId, String version) {
        Objects.requireNonNull(recordings, "recordings");
        this.manifest = new ProviderManifest(new ProviderDescriptor(providerId, version, ProviderKind.REPLAY.name(),
                FOOTPRINT), CatalogContract.VERSION, ProviderKind.REPLAY, DataOrigin.SYNTHETIC, recordings.operations(),
                LIMITATIONS, recordings.fingerprint());
        Map<RecordingSet.Key, ProviderResponse> m = new LinkedHashMap<>();
        for (Recording r : recordings.recordings()) {
            m.put(new RecordingSet.Key(r.operation().id(), r.parameters()), response(r, providerId, version));
        }
        this.responses = Collections.unmodifiableMap(m);
    }

    private static ProviderResponse response(Recording r, String providerId, String version) {
        ResponseOrigin origin = new ResponseOrigin(ResponseOrigin.Kind.REPLAYED_RECORDING, r.recordingId(),
                r.envelopeHash(), r.assumptions());
        if (r.outcome() == RecordingFormat.Outcome.RESPONDED) {
            RecordingFormat.DecodedResult d = r.decoded();
            return new Responded(r.received(), origin, r.channel(), r.sentText(), RecordingFormat.RESULT_FORMAT,
                    d.columns(), d.rows(), d.sqlState(), d.sqlCode(), d.warnings(), d.errors());
        }
        // Fallo de transporte: os bytes (baleiros ou parciais) non se descodifican nunca.
        return new TransportFailed(r.received(), origin, r.channel(), r.sentText(), r.delivery(),
                new LocalFailureReport(providerId, version, r.failureCode(), r.failureMessage(), FAILURE_RULE));
    }

    @Override
    public ProviderManifest manifest() {
        return manifest;
    }

    @Override
    public ProviderResponse execute(OperationAllowlist.AuthorizedOperation operation) {
        Require.notNull(operation, "operation");
        CatalogOperation op = operation.operation();
        ProviderResponse r = responses.get(new RecordingSet.Key(op.kind().id(), op.parameters()));
        if (r == null) {
            throw new RecordingNotFound(op.kind().id(), op.parameters());
        }
        return r;
    }
}
