package ibmi.intelligence.application.catalog;

import static ibmi.intelligence.application.catalog.CatalogFixtures.fullPlan;
import static ibmi.intelligence.application.catalog.CatalogFixtures.labContext;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.application.catalog.operation.CatalogOperation;
import ibmi.intelligence.application.catalog.operation.ListObjects;
import ibmi.intelligence.application.catalog.policy.AuthorizationDecision;
import ibmi.intelligence.application.catalog.policy.OperationAllowlist;
import ibmi.intelligence.application.catalog.response.DeliveryState;
import ibmi.intelligence.application.catalog.response.LocalFailureReport;
import ibmi.intelligence.application.catalog.response.Responded;
import ibmi.intelligence.application.catalog.response.ResponseOrigin;
import ibmi.intelligence.application.catalog.response.TransportFailed;
import ibmi.intelligence.domain.TestSnapshots;
import ibmi.intelligence.domain.common.InvariantViolationException;
import ibmi.intelligence.domain.coverage.CoverageRecord;
import ibmi.intelligence.domain.coverage.CoverageState;
import ibmi.intelligence.domain.coverage.ObjectTypeSelection;
import ibmi.intelligence.domain.diagnostic.CodeKind;
import ibmi.intelligence.domain.diagnostic.Diagnostic;
import ibmi.intelligence.domain.extraction.ExtractionStep;
import ibmi.intelligence.domain.extraction.NotAttemptedReason;
import ibmi.intelligence.domain.extraction.StepExecution;
import ibmi.intelligence.domain.extraction.StepOutcome;
import ibmi.intelligence.domain.query.AbsenceAnswer;
import ibmi.intelligence.domain.query.InventoryAnswer;
import ibmi.intelligence.domain.query.InventoryQuery;
import ibmi.intelligence.domain.snapshot.Assumption;
import ibmi.intelligence.domain.snapshot.RawArtifact;
import ibmi.intelligence.domain.snapshot.Snapshot;
import ibmi.intelligence.domain.snapshot.SnapshotBuilder;
import ibmi.intelligence.domain.system.PolicyRule;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Integración co dominio existente, sen modificalo. Os pasos constrúense aquí só para comprobar a compatibilidade:
 * a clasificación dos resultados (StepOutcome) e a construción dos pasos no fluxo de extracción son de C4 e C5.
 * Datos SINTÉTICOS.
 */
class DomainIntegrationTest {
    private static final Instant T = Instant.parse("2026-11-27T10:00:00Z");
    private final OperationAllowlist allowlist = new OperationAllowlist();

    private static ExtractionStep step(int ordinal, CatalogOperation op, StepExecution execution) {
        return new ExtractionStep(ordinal, op.kind().id(), op.kind().capability(), op.scope(), op.objectTypes(),
                op.parameters(), TestSnapshots.PV, execution);
    }

    @Test
    void everyOperationProducesAStepThatTheDomainAccepts() {
        StepExecution notAttempted = new StepExecution.NotAttempted(NotAttemptedReason.PRIOR_FAILURE, null, "x");
        int ordinal = 1;
        for (CatalogOperation op : List.of(fullPlan().get(0), fullPlan().get(1), fullPlan().get(2),
                new ListObjects("TLIBA", ObjectTypeSelection.allTypes()),
                new ListObjects("TLIBA", ObjectTypeSelection.of("*PGM")))) {
            ExtractionStep s = step(ordinal++, op, notAttempted);
            assertEquals(op.kind().id(), s.operation());
            assertEquals(op.parameters(), s.parameters());
            // G-4: a cobertura copia exactamente os tipos pedidos.
            assertEquals(op.objectTypes(), CoverageRecord.fromStep(s).objectTypes());
        }
    }

    @Test
    void libraryNotAllowedMapsToPolicyAndScopeUnavailableByPolicy() {
        ListObjects op = new ListObjects("TLIBY", ObjectTypeSelection.allTypes());
        AuthorizationDecision.LibraryNotAllowed d = assertInstanceOf(AuthorizationDecision.LibraryNotAllowed.class,
                allowlist.evaluate(op, labContext()));
        StepExecution.NotAttempted na = d.toNotAttempted();
        assertEquals(NotAttemptedReason.POLICY, na.reason());
        assertEquals(PolicyRule.ALLOWED_LIBRARIES, na.policyRule());
        CoverageRecord c = CoverageRecord.fromStep(step(7, op, na));
        assertEquals(CoverageState.SCOPE_UNAVAILABLE_BY_POLICY, c.state());
        assertEquals("NOT_ATTEMPTED:POLICY:profile:allowed_libraries", c.reason());

        // No snapshot: o validador do dominio acepta o paso (a biblioteca non está no perfil) e a ausencia é UNKNOWN.
        SnapshotBuilder b = TestSnapshots.standardBuilder("snap-c2", "run-c2", T);
        b.step(step(7, op, na));
        Snapshot s = b.build();
        InventoryAnswer a = new InventoryQuery(s.data()).findObject("TLIBY", "PGMQ", null);
        assertEquals(AbsenceAnswer.UNKNOWN, a.answer());
        assertEquals(CoverageState.SCOPE_UNAVAILABLE_BY_POLICY, a.coverage().get(0).state());
    }

    @Test
    void allowlistAndDomainAgreeOnWhatIsAPolicyStep() {
        // Unha biblioteca permitida nunca dá LibraryNotAllowed, e o dominio tampouco aceptaría POLICY para ela.
        ListObjects allowed = new ListObjects("TLIBA", ObjectTypeSelection.allTypes());
        assertInstanceOf(AuthorizationDecision.Permitted.class, allowlist.evaluate(allowed, labContext()));
        SnapshotBuilder b = TestSnapshots.standardBuilder("snap-c2b", "run-c2b", T);
        b.step(step(7, allowed, new StepExecution.NotAttempted(NotAttemptedReason.POLICY, PolicyRule.ALLOWED_LIBRARIES,
                "falso")));
        assertEquals("INV-COV-4", assertThrows(InvariantViolationException.class, b::build).invariant());
    }

    @Test
    void receivedBytesServeAsTheLiteralResultOfAStep() {
        ListObjects op = new ListObjects("TLIBA", ObjectTypeSelection.of("*PGM"));
        Responded r = CatalogFixtures.responded("{\"synthetic\":true,\"rows\":[]}", List.of("OBJNAME"), List.of());
        SnapshotBuilder b = TestSnapshots.standardBuilder("snap-c2c", "run-c2c", T);
        // Clasificación só para este test (C4 definirá a regra real).
        b.artifact(r.received()).step(step(7, op, new StepExecution.Executed(r.channel(), r.sentText(),
                StepOutcome.COMPLETED, "TEST-CLASSIFY-V1", r.sqlState(), r.sqlCode(), (long) r.rowCount(), List.of(),
                T, 1, r.received().hash())));
        Snapshot s = b.build();
        assertTrue(s.data().artifact(r.received().hash().toString()).isPresent());
    }

    @Test
    void transportFailureWithoutBytesUsesAnEmptyArtifactAndAToolDiagnostic() {
        RawArtifact empty = RawArtifact.of("application/octet-stream", new byte[0]);
        TransportFailed f = new TransportFailed(empty, CatalogFixtures.ORIGIN, "REPLAY", "SELECT ... (sintético)",
                DeliveryState.SENT_NO_RESPONSE, new LocalFailureReport(CatalogFixtures.PROVIDER_ID, "1",
                "TRANSPORT_FAILURE", "SINTÉTICO: sen resposta", "TEST-TRANSPORT-V1"));
        ListObjects op = new ListObjects("TLIBA", ObjectTypeSelection.allTypes());
        Diagnostic diag = f.localReport().toDiagnostic(7);
        SnapshotBuilder b = TestSnapshots.standardBuilder("snap-c2d", "run-c2d", T);
        // SENT_NO_RESPONSE: o texto si se enviou. Con NOT_SENT non se faría así (pendente de C4/C5).
        b.artifact(f.received()).step(step(7, op, new StepExecution.Executed(f.channel(), f.attemptedText(),
                StepOutcome.FAILED, "TEST-CLASSIFY-V1", null, null, null, List.of(), T, 1, f.received().hash())))
                .diagnostic(diag);
        Snapshot s = b.build();
        assertEquals(0, s.data().artifact(empty.hash().toString()).orElseThrow().size());
        Diagnostic stored = s.data().diagnostics().stream().filter(x -> x.codeKind() == CodeKind.TOOL).findFirst()
                .orElseThrow();
        assertNull(stored.evidenceId());
        // Ningunha evidencia cita o artefacto baleiro: o informe local non se presenta como saída do sistema.
        assertTrue(s.data().evidence().stream().noneMatch(e -> empty.hash().equals(e.artifactHash())));
        assertEquals(CoverageState.SCOPE_FAILED, s.data().coverage().stream()
                .filter(c -> c.stepOrdinal() == 7).findFirst().orElseThrow().state());
    }

    @Test
    void sourceAssumptionsAreDomainAssumptionsUsableAsStepAssumptionIds() {
        // C3-D3: compatibilidade do contrato co dominio, sen construír o paso como o fará C4/C5 nin ningún snapshot.
        // Os supostos son o tipo Assumption do dominio (prefixo PV- comprobado por el) e os seus identificadores,
        // xa ordenados e sen repetir, quedan exactamente iguais ao pasar a ExtractionStep.assumptionIds.
        ResponseOrigin origin = new ResponseOrigin(ResponseOrigin.Kind.REPLAYED_RECORDING, "rec-c3", null,
                List.of(new Assumption("PV-SYN-Z", "SINTÉTICO: z"), TestSnapshots.ASSUMPTION));
        ListObjects op = new ListObjects("TLIBA", ObjectTypeSelection.allTypes());
        ExtractionStep s = new ExtractionStep(7, op.kind().id(), op.kind().capability(), op.scope(), op.objectTypes(),
                op.parameters(), origin.sourceAssumptionIds(),
                new StepExecution.NotAttempted(NotAttemptedReason.PRIOR_FAILURE, null, "x"));
        assertEquals(origin.sourceAssumptionIds(), s.assumptionIds());
        assertThrows(InvariantViolationException.class, () -> new Assumption("SYN-SEN-PREFIXO", "x"));
    }

    @Test
    void snapshotsUsingOperationIdentifiersAreReproducible() {
        ListObjects op = new ListObjects("TLIBY", ObjectTypeSelection.allTypes());
        StepExecution.NotAttempted na = ((AuthorizationDecision.LibraryNotAllowed) allowlist.evaluate(op, labContext()))
                .toNotAttempted();
        Snapshot a = TestSnapshots.standardBuilder("snap-x", "run-x", T).step(step(7, op, na)).build();
        Snapshot b = TestSnapshots.standardBuilder("snap-y", "run-y", T.plusSeconds(3600)).step(step(7, op, na)).build();
        assertEquals(a.contentHash(), b.contentHash());
        assertTrue(ibmi.intelligence.domain.snapshot.SnapshotCanonicalForm.contentJson(a.data())
                .contains("\"CATALOG.LIST_OBJECTS/1\""));
    }
}
