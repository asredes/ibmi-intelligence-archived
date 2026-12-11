package ibmi.intelligence.domain.snapshot;

import static ibmi.intelligence.domain.C5bSnapshots.DECLARED_02;
import static ibmi.intelligence.domain.C5bSnapshots.SOURCE_02;
import static ibmi.intelligence.domain.C5bSnapshots.SOURCE_NEW;
import static ibmi.intelligence.domain.TestSnapshots.ASSUMPTION;
import static ibmi.intelligence.domain.TestSnapshots.CHANNEL;
import static ibmi.intelligence.domain.TestSnapshots.declaration;
import static ibmi.intelligence.domain.TestSnapshots.profile;
import static ibmi.intelligence.domain.TestSnapshots.run;
import static ibmi.intelligence.domain.TestSnapshots.step;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.domain.C5bSnapshots;
import ibmi.intelligence.domain.common.InvariantViolationException;
import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.coverage.CoverageBasis;
import ibmi.intelligence.domain.coverage.CoverageRecord;
import ibmi.intelligence.domain.coverage.CoverageScope;
import ibmi.intelligence.domain.coverage.ObjectTypeSelection;
import ibmi.intelligence.domain.diagnostic.Diagnostic;
import ibmi.intelligence.domain.diagnostic.DiagnosticSeverity;
import ibmi.intelligence.domain.extraction.DeliveryReport;
import ibmi.intelligence.domain.extraction.ExtractionCapability;
import ibmi.intelligence.domain.extraction.InterruptionCause;
import ibmi.intelligence.domain.extraction.NotAttemptedReason;
import ibmi.intelligence.domain.extraction.RunInterruption;
import ibmi.intelligence.domain.extraction.RunState;
import ibmi.intelligence.domain.extraction.StepExecution;
import ibmi.intelligence.domain.extraction.StepOutcome;
import ibmi.intelligence.domain.query.AbsenceAnswer;
import ibmi.intelligence.domain.query.InventoryQuery;
import ibmi.intelligence.domain.system.ConnectionProfile;
import ibmi.intelligence.domain.system.PolicyRule;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/**
 * Correccións da revisión de C5b (DATOS SINTÉTICOS):
 * <ul>
 *   <li>MINOR-1: unha interrupción NOT_SENT non representa bytes recibidos (C2-D14), igual ca un paso;</li>
 *   <li>MINOR-2: ningún paso anterior á interrupción queda sen intentar por RUN_ABORTED;</li>
 *   <li>MINOR-4: a interrupción só cita supostos da orixe da resposta; sen resposta non hai orixe;</li>
 *   <li>MINOR-6: interrupcións NOT_SENT, UNDETERMINED e PROVIDER_FAILURE nun snapshot, I1-B2 con UNDETERMINED,
 *       biblioteca que non é fillo do agregado e DB-4 con cero bytes.</li>
 * </ul>
 */
class C5bInterruptionContractTest {
    static final RawArtifact EMPTY = RawArtifact.of("application/octet-stream", new byte[0]);
    static final RawArtifact PARTIAL = RawArtifact.of("application/octet-stream",
            "{\"rows\":[[\"PGM0".getBytes(StandardCharsets.UTF_8));
    static final RawArtifact R2 = RawArtifact.of("application/json",
            C5bSnapshots.R2_RESPONSE.getBytes(StandardCharsets.UTF_8));

    private static void assertViolation(String invariant, Executable e) {
        InvariantViolationException x = assertThrows(InvariantViolationException.class, e);
        assertEquals(invariant, x.invariant(), x.getMessage());
    }

    static String text(String library) {
        return "SELECT ... " + library + " (sintético)";
    }

    /** Resposta non representable dunha listaxe de obxectos, coa entrega indicada e o seu texto. */
    static RunInterruption unrepresentable(int after, String library, DeliveryReport d) {
        String reason = switch (d) {
            case SENT -> "WARNING_STATE_WITHOUT_WARNING";
            case NOT_SENT -> "ASSUMPTION_CONFLICT";
            case UNDETERMINED -> "ASSUMPTION_CONFLICT";
        };
        return new RunInterruption(after, "TEST_OP_OBJECT_INVENTORY", ExtractionCapability.OBJECT_INVENTORY,
                CoverageScope.library(library), ObjectTypeSelection.allTypes(), C5bSnapshots.libraryParams(library),
                List.of(), InterruptionCause.UNREPRESENTABLE_RESPONSE, reason, "TEST-CLASSIFY-V1", d,
                d == DeliveryReport.SENT ? text(library) : null, d == DeliveryReport.SENT ? null : text(library),
                "SINTÉTICO: resposta non representable (" + d + ")", null);
    }

    static RunInterruption withoutResponse(int after, String library, InterruptionCause cause) {
        return new RunInterruption(after, "TEST_OP_OBJECT_INVENTORY", ExtractionCapability.OBJECT_INVENTORY,
                CoverageScope.library(library), ObjectTypeSelection.allTypes(), C5bSnapshots.libraryParams(library),
                List.of(), cause, null, null, DeliveryReport.UNDETERMINED, null, null,
                "SINTÉTICO: sen resposta (" + cause + ")", null);
    }

    /** Execución ABORTED: identidade e bibliotecas (pasos 1 e 2) e a interrupción despois do paso 2. */
    static SnapshotBuilder interruptedAfterLibraries(String id, ConnectionProfile profile, RunInterruption pending,
                                                     List<Assumption> origin, RawArtifact received) {
        SnapshotBuilder b = new SnapshotBuilder(id, ContentModel.I1_B3);
        b.run(run("run-" + id, CanonicalContentGoldenTest.T, RunState.ABORTED)).profile(profile)
                .assumption(ASSUMPTION).assumption(DECLARED_02).evidence(declaration());
        C5bSnapshots.identityAndLibraries(b, CanonicalContentGoldenTest.T);
        b.interruption(pending, origin, received).aggregateObjectInventory(2);
        return b;
    }

    /** UNREPRESENTABLE_RESPONSE NOT_SENT co artefacto baleiro da resposta (C2-D14). */
    static Snapshot notSentWithEmptyArtifact() {
        return interruptedAfterLibraries("snap-ns", profile(), unrepresentable(2, "TLIBB", DeliveryReport.NOT_SENT),
                List.of(SOURCE_NEW), EMPTY).build();
    }

    /** UNREPRESENTABLE_RESPONSE UNDETERMINED cos bytes parciais recibidos. */
    static Snapshot undeterminedWithPartialBytes() {
        return interruptedAfterLibraries("snap-un", profile(),
                unrepresentable(2, "TLIBB", DeliveryReport.UNDETERMINED), List.of(SOURCE_NEW), PARTIAL).build();
    }

    /** PROVIDER_FAILURE: sen resposta, sen orixe e sen bytes. */
    static Snapshot providerFailure() {
        return interruptedAfterLibraries("snap-pf", profile(),
                withoutResponse(2, "TLIBB", InterruptionCause.PROVIDER_FAILURE), List.of(), null).build();
    }

    /** DB-4 cunha resposta NOT_SENT: o único suposto da orixe está en conflito e o artefacto ten cero bytes. */
    static Snapshot notPreservedEmpty() {
        return interruptedAfterLibraries("snap-ne", profile(), unrepresentable(2, "TLIBB", DeliveryReport.NOT_SENT),
                List.of(SOURCE_02), EMPTY).build();
    }

    private static CoverageRecord aggregate(SnapshotData d) {
        return d.coverage().stream().filter(c -> c.basis() == CoverageBasis.AGGREGATE).findFirst().orElseThrow();
    }

    private static List<Diagnostic> withCode(SnapshotData d, String code) {
        return d.diagnostics().stream().filter(x -> code.equals(x.code())).toList();
    }

    // --- MINOR-1: NOT_SENT e artefacto ----------------------------------------------------------------------------

    @Test
    void aNotSentInterruptionWithoutArtifactIsValid() {
        SnapshotData d = interruptedAfterLibraries("snap-ns0", profile(),
                unrepresentable(2, "TLIBB", DeliveryReport.NOT_SENT), List.of(SOURCE_NEW), null).build().data();
        RunInterruption i = d.interruption();
        assertEquals(DeliveryReport.NOT_SENT, i.deliveryReport());
        assertNull(i.artifactHash(), "sen artefacto non hai referencia (non é o mesmo ca un artefacto baleiro)");
        assertNull(i.sentText());
        assertEquals(text("TLIBB"), i.attemptedText());
        assertFalse(d.artifact(EMPTY.hash().toString()).isPresent());
        assertTrue(withCode(d, SnapshotBuilder.NOT_PRESERVED_CODE).isEmpty(), "sen bytes non hai nada que perder");
    }

    @Test
    void aNotSentInterruptionWithAnEmptyArtifactIsValid() {
        SnapshotData d = notSentWithEmptyArtifact().data();
        RunInterruption i = d.interruption();
        assertEquals(EMPTY.hash(), i.artifactHash());
        assertEquals(0, d.artifact(EMPTY.hash().toString()).orElseThrow().size());
        assertEquals(List.of("PV-TEST-R2"), i.assumptionIds());
    }

    @Test
    void aNotSentInterruptionWithBytesIsRejected() {
        // No builder: antes de DB-4, que deixaría os bytes fóra do alcance do validador.
        assertViolation(StepExecution.Executed.DELIVERY_RULE, () -> interruptedAfterLibraries("snap-nsb", profile(),
                unrepresentable(2, "TLIBB", DeliveryReport.NOT_SENT), List.of(SOURCE_NEW), PARTIAL));
        assertViolation(StepExecution.Executed.DELIVERY_RULE, () -> interruptedAfterLibraries("snap-nsc", profile(),
                unrepresentable(2, "TLIBB", DeliveryReport.NOT_SENT), List.of(SOURCE_02), PARTIAL));
        // No validador: un contido construído sen o builder.
        SnapshotData d = C5bSnapshots.interrupted("snap-i", "run-i", CanonicalContentGoldenTest.T).data();
        RunInterruption sent = d.interruption();
        assertTrue(d.artifact(sent.artifactHash().toString()).orElseThrow().size() > 0);
        RunInterruption notSent = new RunInterruption(sent.afterOrdinal(), sent.operation(), sent.capability(),
                sent.scope(), sent.objectTypes(), sent.parameters(), sent.assumptionIds(), sent.cause(),
                sent.abstentionReason(), sent.classificationRule(), DeliveryReport.NOT_SENT, null, sent.sentText(),
                sent.detail(), sent.artifactHash());
        assertViolation(StepExecution.Executed.DELIVERY_RULE,
                () -> C5bModelTest.copy(d, ContentModel.I1_B3, notSent));
    }

    @Test
    void sentNoResponseInterruptedAndUndeterminedKeepTheirSemantics() {
        // SENT_NO_RESPONSE (C4 T2 → SENT): artefacto baleiro.
        RunInterruption sentEmpty = interruptedAfterLibraries("snap-se", profile(),
                unrepresentable(2, "TLIBB", DeliveryReport.SENT), List.of(SOURCE_NEW), EMPTY).build().data()
                .interruption();
        assertEquals(EMPTY.hash(), sentEmpty.artifactHash());
        assertEquals(text("TLIBB"), sentEmpty.sentText());
        // INTERRUPTED_DURING_RESPONSE (SENT): bytes parciais conservados.
        SnapshotData sentPartial = interruptedAfterLibraries("snap-sp", profile(),
                unrepresentable(2, "TLIBB", DeliveryReport.SENT), List.of(SOURCE_NEW), PARTIAL).build().data();
        assertEquals(PARTIAL.hash(), sentPartial.interruption().artifactHash());
        assertEquals(PARTIAL.size(), sentPartial.artifact(PARTIAL.hash().toString()).orElseThrow().size());
        // UNDETERMINED: bytes recibidos, se os hai, sen descodificar.
        RunInterruption undetermined = undeterminedWithPartialBytes().data().interruption();
        assertEquals(PARTIAL.hash(), undetermined.artifactHash());
        assertEquals(text("TLIBB"), undetermined.attemptedText());
        assertNull(undetermined.sentText());
    }

    // --- MINOR-2: RUN_ABORTED e afterOrdinal ----------------------------------------------------------------------

    private static StepExecution.NotAttempted runAborted() {
        return new StepExecution.NotAttempted(NotAttemptedReason.RUN_ABORTED, null, "execución interrompida");
    }

    private static StepExecution.NotAttempted policy() {
        return new StepExecution.NotAttempted(NotAttemptedReason.POLICY, PolicyRule.ALLOWED_LIBRARIES,
                "TLIBX non está en allowed_libraries");
    }

    private static SnapshotBuilder librariesOnly(String id) {
        SnapshotBuilder b = new SnapshotBuilder(id, ContentModel.I1_B3);
        b.run(run("run-" + id, CanonicalContentGoldenTest.T, RunState.ABORTED)).profile(profile())
                .assumption(ASSUMPTION).evidence(declaration());
        C5bSnapshots.identityAndLibraries(b, CanonicalContentGoldenTest.T);
        return b;
    }

    @Test
    void runAbortedAtTheOrdinalOfTheInterruptionIsRejected() {
        SnapshotBuilder b = librariesOnly("snap-ra3");
        b.step(step(3, ExtractionCapability.SYSTEM_PROFILE, CoverageScope.system(), runAborted()));
        b.interruption(unrepresentable(3, "TLIBA", DeliveryReport.SENT), List.of(SOURCE_NEW), R2);
        assertViolation(RunInterruption.RULE, b::build);
    }

    @Test
    void runAbortedBeforeTheInterruptionIsRejected() {
        SnapshotBuilder b = librariesOnly("snap-ra4");
        b.step(step(3, ExtractionCapability.SYSTEM_PROFILE, CoverageScope.system(), runAborted()));
        b.step(step(4, ExtractionCapability.OBJECT_INVENTORY, CoverageScope.library("TLIBX"), policy()));
        b.interruption(unrepresentable(4, "TLIBA", DeliveryReport.SENT), List.of(SOURCE_NEW), R2);
        assertViolation(RunInterruption.RULE, b::build);
    }

    @Test
    void policyBeforeAndRunAbortedAfterTheInterruptionAreValid() {
        SnapshotBuilder b = librariesOnly("snap-ok");
        b.step(step(3, ExtractionCapability.OBJECT_INVENTORY, CoverageScope.library("TLIBX"), policy()));
        b.interruption(unrepresentable(3, "TLIBA", DeliveryReport.SENT), List.of(SOURCE_NEW), R2);
        b.step(step(4, ExtractionCapability.SYSTEM_PROFILE, CoverageScope.system(), runAborted()));
        b.step(step(5, ExtractionCapability.OBJECT_INVENTORY, CoverageScope.library("TLIBX"), policy()));
        SnapshotData d = b.build().data();
        assertEquals(3, d.interruption().afterOrdinal());
        assertEquals(NotAttemptedReason.POLICY, ((StepExecution.NotAttempted) d.steps().get(2).execution()).reason());
        assertEquals(NotAttemptedReason.RUN_ABORTED,
                ((StepExecution.NotAttempted) d.steps().get(3).execution()).reason());
        // Os pasos posteriores seguen suxeitos á regra de sempre: un paso executado despois non se admite.
        SnapshotBuilder later = librariesOnly("snap-ko");
        later.interruption(unrepresentable(1, "TLIBA", DeliveryReport.SENT), List.of(SOURCE_NEW), R2);
        assertViolation(RunInterruption.RULE, later::build);
    }

    // --- MINOR-4: supostos da orixe da resposta --------------------------------------------------------------------

    @Test
    void withoutResponseThereIsNoOriginAndNoOriginAssumptions() {
        for (InterruptionCause cause : List.of(InterruptionCause.PROVIDER_FAILURE,
                InterruptionCause.PROVIDER_CANNOT_SERVE)) {
            assertViolation(RunInterruption.RULE, () -> librariesOnly("snap-no")
                    .interruption(withoutResponse(2, "TLIBB", cause), List.of(SOURCE_NEW), null));
        }
    }

    @Test
    void theInterruptionCitesOnlyItsOriginAssumptionsNotOtherDeclaredOnes() {
        // PV-TEST-01 está declarado polos pasos e PV-TEST-02 polo snapshot; a orixe só declara PV-TEST-R2.
        SnapshotData d = interruptedAfterLibraries("snap-or", profile(),
                unrepresentable(2, "TLIBB", DeliveryReport.SENT), List.of(SOURCE_NEW), R2).build().data();
        assertTrue(d.assumptions().contains(ASSUMPTION));
        assertTrue(d.steps().get(0).assumptionIds().contains(ASSUMPTION.id()));
        assertEquals(List.of("PV-TEST-R2"), d.interruption().assumptionIds());
    }

    @Test
    void assumptionsDeclaredElsewhereDoNotAvoidDb4() {
        // Os pasos citan PV-TEST-01, pero a orixe só declara PV-TEST-02, en conflito: DB-4.
        SnapshotData d = interruptedAfterLibraries("snap-db4", profile(),
                unrepresentable(2, "TLIBB", DeliveryReport.SENT), List.of(SOURCE_02), R2).build().data();
        assertTrue(d.steps().get(0).assumptionIds().contains(ASSUMPTION.id()));
        assertTrue(d.interruption().assumptionIds().isEmpty());
        assertNull(d.interruption().artifactHash());
        assertFalse(d.artifact(R2.hash().toString()).isPresent());
        assertEquals(1, withCode(d, SnapshotBuilder.NOT_PRESERVED_CODE).size());
        assertEquals(1, withCode(d, SnapshotBuilder.CONFLICT_CODE).size());
    }

    // --- MINOR-A: sen resposta non hai supostos citados, no propio construtor -----------------------------------

    /** Interrupción construída directamente, cos supostos citados xa resoltos. */
    private static RunInterruption direct(InterruptionCause cause, List<String> assumptionIds) {
        boolean response = cause == InterruptionCause.UNREPRESENTABLE_RESPONSE;
        return new RunInterruption(2, "TEST_OP_OBJECT_INVENTORY", ExtractionCapability.OBJECT_INVENTORY,
                CoverageScope.library("TLIBB"), ObjectTypeSelection.allTypes(), C5bSnapshots.libraryParams("TLIBB"),
                assumptionIds, cause, response ? "WARNING_STATE_WITHOUT_WARNING" : null,
                response ? "TEST-CLASSIFY-V1" : null, response ? DeliveryReport.SENT : DeliveryReport.UNDETERMINED,
                response ? text("TLIBB") : null, null, "SINTÉTICO: " + cause, null);
    }

    @Test
    void anInterruptionWithoutResponseIsValidWithoutAssumptions() {
        for (InterruptionCause cause : List.of(InterruptionCause.PROVIDER_FAILURE,
                InterruptionCause.PROVIDER_CANNOT_SERVE)) {
            RunInterruption i = direct(cause, List.of());
            assertEquals(cause, i.cause());
            assertTrue(i.assumptionIds().isEmpty());
        }
    }

    @Test
    void anInterruptionWithoutResponseCitingAssumptionsIsRejectedByTheDomain() {
        for (InterruptionCause cause : List.of(InterruptionCause.PROVIDER_FAILURE,
                InterruptionCause.PROVIDER_CANNOT_SERVE)) {
            assertViolation(RunInterruption.RULE, () -> direct(cause, List.of("PV-TEST-01")));
            // Tampouco por withResolution, o camiño que usa o builder.
            RunInterruption ok = direct(cause, List.of());
            assertViolation(RunInterruption.RULE, () -> ok.withResolution(List.of("PV-TEST-01"), null));
        }
    }

    @Test
    void anUnrepresentableResponseKeepsItsAssumptionBehaviour() {
        RunInterruption with = direct(InterruptionCause.UNREPRESENTABLE_RESPONSE, List.of("PV-TEST-R2", "PV-TEST-01"));
        assertEquals(List.of("PV-TEST-01", "PV-TEST-R2"), with.assumptionIds());
        RunInterruption without = direct(InterruptionCause.UNREPRESENTABLE_RESPONSE, List.of());
        assertTrue(without.assumptionIds().isEmpty());
        // Nun snapshot sintético sen artefacto segue sendo válida sen supostos (PD-12 só se aplica con bytes).
        SnapshotData d = interruptedAfterLibraries("snap-u0", profile(),
                unrepresentable(2, "TLIBB", DeliveryReport.SENT), List.of(), null).build().data();
        assertTrue(d.interruption().assumptionIds().isEmpty());
        assertNull(d.interruption().artifactHash());
    }

    // --- MINOR-B: unha abstención T1 de C4 represéntase como paso, non como interrupción ------------------------

    @Test
    void aT1AbstentionIsAStepAndTheRunCanContinue() {
        // NOT_SENT (artefacto baleiro) e UNDETERMINED (bytes sen descodificar) como pasos FAILED; a execución segue e
        // remata FINISHED, sen interrupción, e a cobertura do ámbito é SCOPE_FAILED (deseño aprobado, §5).
        SnapshotData d = C5bSnapshots.delivery("snap-t1", "run-t1", CanonicalContentGoldenTest.T).data();
        assertEquals(RunState.FINISHED, d.run().state());
        assertNull(d.interruption());
        for (int ordinal : List.of(3, 4)) {
            StepExecution.Executed e = d.steps().get(ordinal - 1).executedOrThrow();
            assertEquals(StepOutcome.FAILED, e.outcome());
            assertNull(e.sentText());
            assertTrue(e.attemptedText() != null && !e.attemptedText().isBlank());
            CoverageRecord c = d.coverage().stream()
                    .filter(r -> r.basis() == CoverageBasis.STEP && r.stepOrdinal() == ordinal).findFirst().orElseThrow();
            assertEquals(ibmi.intelligence.domain.coverage.CoverageState.SCOPE_FAILED, c.state());
        }
        assertEquals(DeliveryReport.NOT_SENT, d.steps().get(2).executedOrThrow().deliveryReport());
        assertEquals(0, d.artifact(d.steps().get(2).executedOrThrow().artifactHash().toString()).orElseThrow().size());
        assertEquals(DeliveryReport.UNDETERMINED, d.steps().get(3).executedOrThrow().deliveryReport());
    }

    // --- MINOR-6: casos que faltaban ------------------------------------------------------------------------------

    @Test
    void aProviderFailureInsideASnapshot() {
        SnapshotData d = providerFailure().data();
        RunInterruption i = d.interruption();
        assertEquals(InterruptionCause.PROVIDER_FAILURE, i.cause());
        assertEquals(DeliveryReport.UNDETERMINED, i.deliveryReport());
        assertTrue(i.assumptionIds().isEmpty());
        assertNull(i.artifactHash());
        assertNull(i.sentText());
        assertNull(i.attemptedText());
        assertTrue(aggregate(d).reason().contains("LIBRARY:TLIBB=SCOPE_FAILED(INTERRUPTED:PROVIDER_FAILURE)"),
                aggregate(d).reason());
        assertTrue(d.diagnostics().stream().noneMatch(x -> SnapshotBuilder.ASSUMPTIONS_RULE.equals(x.rule())));
    }

    @Test
    void anI1B2SnapshotRejectsAnUndeterminedStep() {
        SnapshotBuilder b = new SnapshotBuilder("snap-b2u", ContentModel.I1_B2);
        b.run(run("run-b2u", CanonicalContentGoldenTest.T, RunState.FINISHED)).profile(profile())
                .assumption(ASSUMPTION).evidence(declaration());
        C5bSnapshots.identityAndLibraries(b, CanonicalContentGoldenTest.T);
        b.artifact(PARTIAL).step(step(3, ExtractionCapability.SYSTEM_PROFILE, CoverageScope.system(),
                new StepExecution.Executed(CHANNEL, DeliveryReport.UNDETERMINED, null, text("SYS"),
                        StepOutcome.FAILED, "TEST-CLASSIFY-V1", null, null, null, List.of(),
                        CanonicalContentGoldenTest.T, 1, PARTIAL.hash())));
        assertViolation(Require.MODEL, b::build);
    }

    @Test
    void anInterruptedLibraryThatIsNotAnExpectedChildLeavesTheAggregateUnchanged() {
        // TLIBC está permitida pero a enumeración non a listou: non é fillo do agregado.
        SnapshotData d = interruptedAfterLibraries("snap-c", profile("TLIBA", "TLIBB", "TLIBC"),
                unrepresentable(2, "TLIBC", DeliveryReport.SENT), List.of(SOURCE_NEW), R2).build().data();
        CoverageRecord agg = aggregate(d);
        assertFalse(agg.childScopes().contains(CoverageScope.library("TLIBC")));
        CoverageRecord enumeration = d.coverage().stream()
                .filter(c -> c.basis() == CoverageBasis.STEP && c.stepOrdinal() == 2).findFirst().orElseThrow();
        List<CoverageRecord> stepBased = d.coverage().stream().filter(c -> c.basis() == CoverageBasis.STEP).toList();
        assertEquals(CoverageRecord.aggregate(enumeration, new java.util.TreeSet<>(agg.childScopes()), stepBased), agg,
                "o agregado é o mesmo que sen interrupción");
        assertFalse(agg.reason().contains("INTERRUPTED"));
        assertTrue(d.coverage().stream().noneMatch(c -> c.scope().equals(CoverageScope.library("TLIBC"))),
                "non se inventa ningún rexistro de cobertura para a interrupción");
        assertEquals(AbsenceAnswer.UNKNOWN, new InventoryQuery(d).findObject("TLIBC", "PGM009", "*PGM").answer());
    }

    @Test
    void db4WithAZeroByteArtifact() {
        SnapshotData d = notPreservedEmpty().data();
        assertNull(d.interruption().artifactHash());
        assertTrue(d.interruption().assumptionIds().isEmpty());
        assertFalse(d.artifact(EMPTY.hash().toString()).isPresent());
        Diagnostic lost = withCode(d, SnapshotBuilder.NOT_PRESERVED_CODE).get(0);
        assertEquals(DiagnosticSeverity.ERROR, lost.severity());
        assertEquals("C5-ASSUMPTIONS-V1: os bytes recibidos non se conservan no snapshot (ningún suposto da orixe é"
                + " citable); hash=" + EMPTY.hash() + "; tamaño=0", lost.messageLiteral());
    }

    @Test
    void theNewFixturesAreDeterministic() {
        assertEquals(notSentWithEmptyArtifact().contentHash(), notSentWithEmptyArtifact().contentHash());
        assertEquals(notPreservedEmpty().manifestHash(), notPreservedEmpty().manifestHash());
        assertEquals(new TreeMap<>(C5bSnapshots.libraryParams("TLIBB")),
                providerFailure().data().interruption().parameters());
    }
}
