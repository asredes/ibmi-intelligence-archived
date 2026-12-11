package ibmi.intelligence.replay;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.application.catalog.CatalogGateway;
import ibmi.intelligence.application.catalog.GatewayResult;
import ibmi.intelligence.application.catalog.operation.CatalogOperation;
import ibmi.intelligence.application.catalog.operation.ListLibraries;
import ibmi.intelligence.application.catalog.operation.ListObjects;
import ibmi.intelligence.application.catalog.operation.OperationKind;
import ibmi.intelligence.application.catalog.operation.SystemIdentity;
import ibmi.intelligence.application.catalog.operation.SystemProfileProbe;
import ibmi.intelligence.application.catalog.policy.OperationAllowlist;
import ibmi.intelligence.application.catalog.policy.PreflightResult;
import ibmi.intelligence.application.catalog.provider.CatalogContract;
import ibmi.intelligence.application.catalog.provider.ProviderCannotServeOperation;
import ibmi.intelligence.application.catalog.provider.ProviderInvocationException;
import ibmi.intelligence.application.catalog.provider.ProviderKind;
import ibmi.intelligence.application.catalog.provider.ProviderManifest;
import ibmi.intelligence.application.catalog.response.Cell;
import ibmi.intelligence.application.catalog.response.DeliveryState;
import ibmi.intelligence.application.catalog.response.ProviderResponse;
import ibmi.intelligence.application.catalog.response.Responded;
import ibmi.intelligence.application.catalog.response.ResponseOrigin;
import ibmi.intelligence.application.catalog.response.TransportFailed;
import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.coverage.ObjectTypeSelection;
import ibmi.intelligence.domain.diagnostic.CodeKind;
import ibmi.intelligence.domain.diagnostic.Diagnostic;
import ibmi.intelligence.domain.hash.Sha256;
import ibmi.intelligence.domain.system.ConnectionProfile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.EnumSet;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * O provedor REPLAY cumpre o contrato de C2. Todas as chamadas pasan polo gateway (preflight + execución), que é a
 * única vía cun elemento autorizado. Datos SINTÉTICOS do conxunto {@code replay-c3}.
 */
class ReplayCatalogQueryProviderTest {
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-30T10:00:00Z"), ZoneOffset.UTC);
    private static final String PV1 = "PV-SYN-C3-01";
    private static final String PV2 = "PV-SYN-C3-02";

    private final RecordingSet set = ReplayFixtures.repositorySet();
    private final ReplayCatalogQueryProvider provider = ReplayFixtures.provider(set);

    /** Executa unha operación a través do gateway cun perfil que permite as bibliotecas indicadas. */
    private ProviderResponse run(CatalogOperation op, String... allowed) {
        ConnectionProfile profile = ReplayFixtures.profile(allowed);
        CatalogGateway gateway = new CatalogGateway(new OperationAllowlist(), provider, CLOCK);
        PreflightResult.Approved a = assertInstanceOf(PreflightResult.Approved.class,
                gateway.preflight(List.of(op), profile, DataOrigin.SYNTHETIC));
        return assertInstanceOf(GatewayResult.Sent.class, gateway.execute(a.plan(), 0)).response();
    }

    private static byte[] file(String name) throws IOException {
        return Files.readAllBytes(ReplayFixtures.syntheticBase().resolve(ReplayFixtures.SET).resolve(name));
    }

    @Test
    void manifestDescribesASyntheticReplayProviderWithoutFootprint() {
        ProviderManifest m = provider.manifest();
        assertEquals(ProviderKind.REPLAY, m.kind());
        assertEquals("REPLAY", m.descriptor().kind());
        assertEquals(ReplayFixtures.PROVIDER_ID, m.providerId());
        assertEquals(CatalogContract.VERSION, m.contractVersion());
        assertEquals(DataOrigin.SYNTHETIC, m.declaredOrigin());
        assertEquals(ReplayCatalogQueryProvider.FOOTPRINT, m.descriptor().footprintStatement());
        assertEquals(EnumSet.allOf(OperationKind.class), m.declaredOperations());
        assertTrue(m.declaredLimitations().stream().anyMatch(l -> l.contains("non valida o comportamento de IBM i")));
        assertEquals(set.fingerprint(), m.fingerprint());
    }

    @Test
    void declaredOperationsAreOnlyThoseWithARecording() throws IOException {
        Path base = Files.createTempDirectory("replay-ops");
        try {
            ReplayFixtures.singleSet(base, "one", ReplayFixtures.sysidEnvelope("r.json", ReplayFixtures.SIMPLE_RESULT),
                    "r.json", ReplayFixtures.SIMPLE_RESULT);
            ReplayCatalogQueryProvider p = ReplayFixtures.provider(RecordingLoader.load(base, "one"));
            assertEquals(EnumSet.of(OperationKind.SYSTEM_IDENTITY), p.manifest().declaredOperations());
        } finally {
            deleteTree(base);
        }
    }

    @Test
    void respondedServesTheExactBytesAndTheLiteralValues() throws IOException {
        Responded r = assertInstanceOf(Responded.class, run(new ListObjects("SYNLIBA", ObjectTypeSelection.allTypes()),
                "SYNLIBA"));
        byte[] payload = file("objects-synliba-all.json");
        assertArrayEquals(payload, r.received().bytes());
        assertEquals(Sha256.of(payload), r.received().hash());
        assertEquals("application/json", r.received().mediaType());
        assertEquals(RecordingFormat.RESULT_FORMAT, r.decodingRule());
        assertEquals("REPLAY", r.channel());
        assertEquals("SINTÉTICO: listaxe de obxectos (CATALOG.LIST_OBJECTS/1, SYNLIBA, ALL)", r.sentText());
        // Columna repetida conservada por posición.
        assertEquals(List.of("OBJNAME", "OBJTYPE", "OBJTEXT", "OBJNAME"),
                r.columns().stream().map(c -> c.nameLiteral()).toList());
        assertEquals(List.of(0, 1, 2, 3), r.columns().stream().map(c -> c.position()).toList());
        // Cadea baleira ≠ NULL; espazos e minúsculas literais.
        assertEquals(Cell.value(""), r.rows().get(0).get(2));
        assertEquals(Cell.sqlNull(), r.rows().get(1).get(2));
        assertEquals(Cell.value(" texto  con espazos "), r.rows().get(2).get(2));
        assertEquals(Cell.value("synpgm02"), r.rows().get(2).get(3));
        assertEquals("00000", r.sqlState());
        assertEquals(0L, r.sqlCode());
    }

    @Test
    void theOriginIdentifiesTheRecordingAndCarriesItsAssumptions() throws IOException {
        Responded r = assertInstanceOf(Responded.class, run(new SystemIdentity()));
        ResponseOrigin o = r.origin();
        assertEquals(ResponseOrigin.Kind.REPLAYED_RECORDING, o.kind());
        assertEquals("sysid", o.sourceId());
        assertEquals(Sha256.of(file("sysid.rec.json")), o.sourceHash());
        assertEquals(List.of(PV1), o.sourceAssumptionIds());
        // Os metadatos do sobre non entran no artefacto.
        String artifact = new String(r.received().bytes(), java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(!artifact.contains("PV-") && !artifact.contains("REPLAY-REC-V1"), artifact);
    }

    @Test
    void warningsAndErrorsAreLiteralAndUnclassified() {
        Responded w = assertInstanceOf(Responded.class, run(new ListObjects("SYNLIBX", ObjectTypeSelection.allTypes()),
                "SYNLIBX"));
        assertEquals("01548", w.sqlState());
        assertEquals(1, w.warnings().size());
        assertEquals(CodeKind.SQLSTATE, w.warnings().get(0).codeKind());
        assertEquals("01548", w.warnings().get(0).code());
        assertEquals("SINTÉTICO: aviso de autorización", w.warnings().get(0).messageLiteral());

        Responded e = assertInstanceOf(Responded.class, run(new ListObjects("SYNLIBA", ObjectTypeSelection.of("*PGM")),
                "SYNLIBA"));
        assertEquals(0, e.rowCount());
        assertEquals("42704", e.sqlState());
        assertEquals(-204L, e.sqlCode());
        assertEquals("42704", e.errors().get(0).code());
    }

    @Test
    void otherOperationsAreServed() {
        Responded profile = assertInstanceOf(Responded.class, run(new SystemProfileProbe()));
        assertEquals(Cell.sqlNull(), profile.rows().get(0).get(1));
        Responded libs = assertInstanceOf(Responded.class, run(new ListLibraries()));
        assertEquals(3, libs.rowCount());
    }

    // --- Fallos de transporte ------------------------------------------------------------------------------------------

    private TransportFailed failure(String library) {
        return assertInstanceOf(TransportFailed.class, run(new ListObjects(library, ObjectTypeSelection.allTypes()),
                library));
    }

    @Test
    void notSentAndSentNoResponseHaveAnEmptyArtifact() {
        for (String[] c : List.of(new String[] {"SYNLIBB", "NOT_SENT", "SYN-CONNECT-REFUSED"},
                new String[] {"SYNLIBC", "SENT_NO_RESPONSE", "SYN-READ-TIMEOUT"})) {
            TransportFailed f = failure(c[0]);
            assertEquals(DeliveryState.valueOf(c[1]), f.delivery());
            assertEquals(0, f.received().size());
            assertEquals(RecordingFormat.EMPTY_MEDIA_TYPE, f.received().mediaType());
            assertEquals(c[2], f.localReport().code());
            assertEquals(List.of(PV2), f.origin().sourceAssumptionIds());
        }
    }

    @Test
    void interruptedResponseKeepsExactlyThePartialBytesWithoutDecoding() throws IOException {
        TransportFailed f = failure("SYNLIBD");
        assertEquals(DeliveryState.INTERRUPTED_DURING_RESPONSE, f.delivery());
        assertArrayEquals(file("fail-interrupted.part"), f.received().bytes());
        assertEquals("application/octet-stream", f.received().mediaType());
    }

    @Test
    void anInterruptedResponseWithZeroBytesIsReplayedAsAnEmptyArtifact() throws IOException {
        // C5a: interrompida antes de recibir ningún byte. Conxunto temporal; o do repositorio non se modifica.
        byte[] none = new byte[0];
        String envelope = "{\"format\":\"REPLAY-REC-V1\",\"recordingId\":\"sysid\",\"origin\":\"SYNTHETIC\","
                + "\"assumptions\":[{\"id\":\"PV-SYN-T\",\"statement\":\"SINTÉTICO: test\"}],"
                + "\"operation\":\"CATALOG.SYSTEM_IDENTITY/1\",\"parameters\":{},\"channel\":\"REPLAY\","
                + "\"sentText\":\"SINTÉTICO\",\"outcome\":\"TRANSPORT_FAILED\",\"payload\":{\"file\":\"p.bin\","
                + "\"mediaType\":\"application/octet-stream\",\"sha256\":\"" + Sha256.of(none) + "\"},"
                + "\"transport\":{\"delivery\":\"INTERRUPTED_DURING_RESPONSE\","
                + "\"localReport\":{\"code\":\"SYN-CUT\",\"message\":\"SINTÉTICO: corte\"}}}";
        Path base = Files.createTempDirectory("replay-int0");
        try {
            ReplayFixtures.singleSet(base, "int0", envelope, "p.bin", none);
            ReplayCatalogQueryProvider p = ReplayFixtures.provider(RecordingLoader.load(base, "int0"));
            CatalogGateway gateway = new CatalogGateway(new OperationAllowlist(), p, CLOCK);
            PreflightResult.Approved a = assertInstanceOf(PreflightResult.Approved.class,
                    gateway.preflight(List.of(new SystemIdentity()), ReplayFixtures.profile(), DataOrigin.SYNTHETIC));
            TransportFailed f = assertInstanceOf(TransportFailed.class,
                    assertInstanceOf(GatewayResult.Sent.class, gateway.execute(a.plan(), 0)).response());
            assertEquals(DeliveryState.INTERRUPTED_DURING_RESPONSE, f.delivery());
            assertArrayEquals(none, f.received().bytes());
            assertEquals(0, f.received().size());
            assertEquals(Sha256.of(none), f.received().hash());
            assertEquals("application/octet-stream", f.received().mediaType());
            assertEquals("SYN-CUT", f.localReport().code());
        } finally {
            deleteTree(base);
        }
    }

    @Test
    void undeterminedFailureIsNeverDecodedEvenIfTheBytesAreAValidResult() throws IOException {
        byte[] bytes = file("fail-undetermined.json");
        // Os mesmos bytes descodifícanse sen erro como resposta: o provedor non o fai porque é un fallo.
        assertEquals(1, RecordingFormat.decodeResult(bytes, "test").rows().size());
        TransportFailed f = failure("SYNLIBE");
        assertEquals(DeliveryState.UNDETERMINED, f.delivery());
        assertArrayEquals(bytes, f.received().bytes());
    }

    @Test
    void theLocalReportIsAToolDiagnosticOfTheProviderNotSystemOutput() {
        TransportFailed f = failure("SYNLIBB");
        assertEquals(ReplayFixtures.PROVIDER_ID, f.localReport().providerId());
        assertEquals(ReplayFixtures.VERSION, f.localReport().providerVersion());
        assertEquals(ReplayCatalogQueryProvider.FAILURE_RULE, f.localReport().rule());
        assertEquals("SINTÉTICO: non se puido establecer a conexión", f.localReport().messageLiteral());
        Diagnostic d = f.localReport().toDiagnostic(3);
        assertEquals(CodeKind.TOOL, d.codeKind());
        assertNull(d.evidenceId());
        // O informe local nunca entra nos bytes do artefacto (que só conteñen o recibido), en ningún dos catro estados.
        // Nos estados con bytes (SYNLIBD parciais, SYNLIBE completos) esta comprobación fallaría se o provedor
        // engadise o código ou a mensaxe local ao artefacto.
        for (String library : List.of("SYNLIBB", "SYNLIBC", "SYNLIBD", "SYNLIBE")) {
            TransportFailed t = failure(library);
            String bytes = new String(t.received().bytes(), java.nio.charset.StandardCharsets.UTF_8);
            assertTrue(!bytes.contains(t.localReport().code()) && !bytes.contains(t.localReport().messageLiteral()),
                    library + ": o informe local aparece nos bytes recibidos");
        }
    }

    // --- Gravación inexistente e busca literal -----------------------------------------------------------------------

    /**
     * C5a: o gateway envolve a excepción do provedor. A causa inmediata é a {@link RecordingNotFound} orixinal, que se
     * recoñece como {@link ProviderCannotServeOperation}. Como {@code run} lanza, non hai resposta: nin baleira nin
     * {@code TransportFailed}.
     */
    private RecordingNotFound notFound(CatalogOperation op, String... allowed) {
        ProviderInvocationException e = assertThrows(ProviderInvocationException.class, () -> run(op, allowed));
        assertInstanceOf(ProviderCannotServeOperation.class, e.getCause());
        return assertInstanceOf(RecordingNotFound.class, e.getCause());
    }

    @Test
    void aMissingRecordingIsATypedErrorNotAnEmptyResultNorATransportFailure() {
        ListObjects op = new ListObjects("SYNLIBA", ObjectTypeSelection.of("*FILE"));
        RecordingNotFound e = notFound(op, "SYNLIBA");
        assertEquals("CATALOG.LIST_OBJECTS/1", e.operationId());
        assertEquals(op.parameters(), e.parameters());
    }

    @Test
    void lookupIsExactAndLiteral() {
        // "synliba" non é "SYNLIBA": non hai normalización de maiúsculas.
        notFound(new ListObjects("synliba", ObjectTypeSelection.allTypes()), "synliba");
        // "LIST:*PGM" non é "ALL".
        assertInstanceOf(Responded.class, run(new ListObjects("SYNLIBA", ObjectTypeSelection.of("*PGM")), "SYNLIBA"));
    }

    static void deleteTree(Path p) throws IOException {
        try (var s = Files.walk(p)) {
            for (Path x : s.sorted(java.util.Comparator.reverseOrder()).toList()) {
                Files.delete(x);
            }
        }
    }
}
