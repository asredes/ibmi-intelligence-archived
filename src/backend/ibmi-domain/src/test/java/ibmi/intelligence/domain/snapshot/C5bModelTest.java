package ibmi.intelligence.domain.snapshot;

import static ibmi.intelligence.domain.C5bSnapshots.DECLARED_02;
import static ibmi.intelligence.domain.C5bSnapshots.SOURCE_02;
import static ibmi.intelligence.domain.C5bSnapshots.SOURCE_NEW;
import static ibmi.intelligence.domain.TestSnapshots.ASSUMPTION;
import static ibmi.intelligence.domain.TestSnapshots.CHANNEL;
import static ibmi.intelligence.domain.TestSnapshots.SYSTEM;
import static ibmi.intelligence.domain.TestSnapshots.artifact;
import static ibmi.intelligence.domain.TestSnapshots.declaration;
import static ibmi.intelligence.domain.TestSnapshots.executed;
import static ibmi.intelligence.domain.TestSnapshots.profile;
import static ibmi.intelligence.domain.TestSnapshots.run;
import static ibmi.intelligence.domain.TestSnapshots.step;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.domain.C5bSnapshots;
import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.common.InvariantViolationException;
import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.coverage.CoverageBasis;
import ibmi.intelligence.domain.coverage.CoverageRecord;
import ibmi.intelligence.domain.coverage.CoverageScope;
import ibmi.intelligence.domain.coverage.ObjectTypeSelection;
import ibmi.intelligence.domain.diagnostic.CodeKind;
import ibmi.intelligence.domain.diagnostic.Diagnostic;
import ibmi.intelligence.domain.diagnostic.DiagnosticSeverity;
import ibmi.intelligence.domain.evidence.Preservation;
import ibmi.intelligence.domain.extraction.DeliveryReport;
import ibmi.intelligence.domain.extraction.ExtractionCapability;
import ibmi.intelligence.domain.extraction.ExtractionRun;
import ibmi.intelligence.domain.extraction.InterruptionCause;
import ibmi.intelligence.domain.extraction.NotAttemptedReason;
import ibmi.intelligence.domain.extraction.ProviderDescriptor;
import ibmi.intelligence.domain.extraction.RunInterruption;
import ibmi.intelligence.domain.extraction.RunState;
import ibmi.intelligence.domain.extraction.StepExecution;
import ibmi.intelligence.domain.extraction.StepOutcome;
import ibmi.intelligence.domain.extraction.StepWarning;
import ibmi.intelligence.domain.hash.Sha256;
import ibmi.intelligence.domain.object.ObjectKey;
import ibmi.intelligence.domain.object.ObservedValue;
import ibmi.intelligence.domain.query.AbsenceAnswer;
import ibmi.intelligence.domain.query.InventoryAnswer;
import ibmi.intelligence.domain.query.InventoryQuery;
import ibmi.intelligence.domain.system.PolicyRule;
import ibmi.intelligence.domain.system.ProfileMode;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.TreeMap;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/**
 * Modelo I1-B3 (C5b): entrega declarada dos pasos, interrupción da execución, PD-12 estendida, resolución
 * determinista dos supostos (C5-ASSUMPTIONS-V1) e agregado con interrupción. DATOS SINTÉTICOS.
 */
class C5bModelTest {
    static final Instant T = CanonicalContentGoldenTest.T;
    static final String TEXT = "SELECT ... (sintético)";
    static final RawArtifact EMPTY = RawArtifact.of("application/octet-stream", new byte[0]);
    static final RawArtifact R2 = RawArtifact.of("application/json",
            C5bSnapshots.R2_RESPONSE.getBytes(StandardCharsets.UTF_8));

    private static void assertViolation(String invariant, Executable e) {
        InvariantViolationException x = assertThrows(InvariantViolationException.class, e);
        assertEquals(invariant, x.invariant(), x.getMessage());
    }

    private static StepExecution.Executed failed(DeliveryReport d, String sent, String attempted, RawArtifact a) {
        return new StepExecution.Executed(CHANNEL, d, sent, attempted, StepOutcome.FAILED, "TEST-CLASSIFY-V1", null,
                null, null, List.of(), T, 1, a.hash());
    }

    /** Interrupción non representable (SENT) dunha listaxe de obxectos. */
    static RunInterruption unrepresentable(int after, String library) {
        return new RunInterruption(after, "TEST_OP_OBJECT_INVENTORY", ExtractionCapability.OBJECT_INVENTORY,
                CoverageScope.library(library), ObjectTypeSelection.allTypes(), C5bSnapshots.libraryParams(library),
                List.of(), InterruptionCause.UNREPRESENTABLE_RESPONSE, "WARNING_STATE_WITHOUT_WARNING",
                "TEST-CLASSIFY-V1", DeliveryReport.SENT, TEXT, null, "SINTÉTICO: non representable", null);
    }

    /** Interrupción sen resposta (o provedor non pode servir a operación). */
    static RunInterruption cannotServe(int after, ExtractionCapability cap, CoverageScope scope) {
        TreeMap<String, String> params = new TreeMap<>();
        if (scope.library() != null) {
            params.put("library", scope.library());
        }
        ObjectTypeSelection types = cap == ExtractionCapability.OBJECT_INVENTORY ? ObjectTypeSelection.allTypes() : null;
        if (types != null) {
            params.put("types", types.key());
        }
        return new RunInterruption(after, "TEST_OP_" + cap.name(), cap, scope, types, params, List.of(),
                InterruptionCause.PROVIDER_CANNOT_SERVE, null, null, DeliveryReport.UNDETERMINED, null, null,
                "SINTÉTICO: non hai gravación", null);
    }

    /** Snapshot I1-B3 con identidade e bibliotecas (pasos 1 e 2), no estado indicado. */
    static SnapshotBuilder base(RunState state) {
        SnapshotBuilder b = new SnapshotBuilder("snap-t", ContentModel.I1_B3);
        b.run(run("run-t", T, state)).profile(profile()).assumption(ASSUMPTION).evidence(declaration());
        C5bSnapshots.identityAndLibraries(b, T);
        return b;
    }

    private static void assertBuildViolation(String invariant, Consumer<SnapshotBuilder> change) {
        SnapshotBuilder b = base(RunState.ABORTED);
        change.accept(b);
        assertViolation(invariant, b::build);
    }

    // --- Entrega dos pasos (Executed) ----------------------------------------------------------------------------

    @Test
    void theI1B2ConstructorCreatesASentStep() {
        StepExecution.Executed e = executed(artifact("{}"), StepOutcome.COMPLETED, 0L, List.of(), T);
        assertEquals(DeliveryReport.SENT, e.deliveryReport());
        assertEquals(TEXT, e.sentText());
        assertNull(e.attemptedText());
    }

    @Test
    void deliveryCombinationsAreChecked() {
        String rule = StepExecution.Executed.DELIVERY_RULE;
        assertViolation(rule, () -> failed(DeliveryReport.SENT, TEXT, TEXT, EMPTY));
        assertViolation(rule, () -> failed(DeliveryReport.NOT_SENT, TEXT, TEXT, EMPTY));
        assertViolation(rule, () -> failed(DeliveryReport.UNDETERMINED, TEXT, null, EMPTY));
        assertThrows(InvariantViolationException.class, () -> failed(DeliveryReport.NOT_SENT, null, null, EMPTY));
        assertThrows(InvariantViolationException.class, () -> failed(DeliveryReport.SENT, null, null, EMPTY));
        // NOT_SENT e UNDETERMINED: só FAILED, sen SQLSTATE, SQLCODE, filas nin avisos.
        assertViolation(rule, () -> new StepExecution.Executed(CHANNEL, DeliveryReport.NOT_SENT, null, TEXT,
                StepOutcome.UNAVAILABLE, "R", null, null, null, List.of(), T, 1, EMPTY.hash()));
        assertViolation(rule, () -> new StepExecution.Executed(CHANNEL, DeliveryReport.UNDETERMINED, null, TEXT,
                StepOutcome.FAILED, "R", "08001", null, null, List.of(), T, 1, EMPTY.hash()));
        assertViolation(rule, () -> new StepExecution.Executed(CHANNEL, DeliveryReport.NOT_SENT, null, TEXT,
                StepOutcome.FAILED, "R", null, null, 0L, List.of(), T, 1, EMPTY.hash()));
        assertViolation(rule, () -> new StepExecution.Executed(CHANNEL, DeliveryReport.UNDETERMINED, null, TEXT,
                StepOutcome.FAILED, "R", null, null, null,
                List.of(new StepWarning(CodeKind.TOOL, "W", "SINTÉTICO", false, null)), T, 1, EMPTY.hash()));
        StepExecution.Executed ok = failed(DeliveryReport.UNDETERMINED, null, TEXT, EMPTY);
        assertEquals(TEXT, ok.attemptedText());
        assertNull(ok.sentText());
    }

    @Test
    void e9IsUnchanged() {
        assertViolation("E9", () -> new StepExecution.Executed(CHANNEL, TEXT, StepOutcome.FAILED, "R", "01000", null,
                null, List.of(), T, 1, EMPTY.hash()));
    }

    @Test
    void aNotSentStepCannotHaveReceivedBytes() {
        RawArtifact bytes = artifact("{\"x\":1}");
        SnapshotBuilder b = base(RunState.FINISHED);
        b.artifact(bytes).step(step(3, ExtractionCapability.SYSTEM_PROFILE, CoverageScope.system(),
                failed(DeliveryReport.NOT_SENT, null, TEXT, bytes)));
        assertViolation(StepExecution.Executed.DELIVERY_RULE, b::build);
    }

    // --- I1-B2 conxelado ------------------------------------------------------------------------------------------

    @Test
    void anI1B2SnapshotOnlyAcceptsSentStepsAndNoInterruption() {
        SnapshotBuilder b2 = new SnapshotBuilder("snap-b2", ContentModel.I1_B2);
        b2.run(run("run-b2", T, RunState.FINISHED)).profile(profile()).assumption(ASSUMPTION).evidence(declaration());
        C5bSnapshots.identityAndLibraries(b2, T);
        b2.artifact(EMPTY).step(step(3, ExtractionCapability.SYSTEM_PROFILE, CoverageScope.system(),
                failed(DeliveryReport.NOT_SENT, null, TEXT, EMPTY)));
        assertViolation(Require.MODEL, b2::build);

        assertViolation(Require.MODEL, () -> new SnapshotBuilder("snap-b2b", ContentModel.I1_B2)
                .interruption(unrepresentable(0, "TLIBA"), List.of(), null));

        SnapshotData d = C5bSnapshots.interrupted("snap-i", "run-i", T).data();
        assertViolation(Require.MODEL, () -> copy(d, ContentModel.I1_B2, d.interruption()));
    }

    // --- RunInterruption: regras locais -------------------------------------------------------------------------

    @Test
    void anInterruptionWithoutResponseHasNoTextsArtifactOrClassification() {
        String rule = RunInterruption.RULE;
        RunInterruption ok = cannotServe(0, ExtractionCapability.SYSTEM_IDENTITY, CoverageScope.system());
        assertEquals(DeliveryReport.UNDETERMINED, ok.deliveryReport());
        assertViolation(rule, () -> new RunInterruption(0, "OP", ExtractionCapability.SYSTEM_IDENTITY,
                CoverageScope.system(), null, new TreeMap<>(), List.of(), InterruptionCause.PROVIDER_FAILURE, null,
                null, DeliveryReport.UNDETERMINED, null, TEXT, "d", null));
        assertViolation(rule, () -> new RunInterruption(0, "OP", ExtractionCapability.SYSTEM_IDENTITY,
                CoverageScope.system(), null, new TreeMap<>(), List.of(), InterruptionCause.PROVIDER_FAILURE, null,
                null, DeliveryReport.NOT_SENT, null, null, "d", null));
        assertViolation(rule, () -> new RunInterruption(0, "OP", ExtractionCapability.SYSTEM_IDENTITY,
                CoverageScope.system(), null, new TreeMap<>(), List.of(), InterruptionCause.PROVIDER_FAILURE, null,
                null, DeliveryReport.UNDETERMINED, null, null, "d", EMPTY.hash()));
        assertViolation(rule, () -> new RunInterruption(0, "OP", ExtractionCapability.SYSTEM_IDENTITY,
                CoverageScope.system(), null, new TreeMap<>(), List.of(), InterruptionCause.PROVIDER_CANNOT_SERVE,
                "WHY", "R", DeliveryReport.UNDETERMINED, null, null, "d", null));
        assertViolation(rule, () -> new RunInterruption(-1, "OP", ExtractionCapability.SYSTEM_IDENTITY,
                CoverageScope.system(), null, new TreeMap<>(), List.of(), InterruptionCause.PROVIDER_FAILURE, null,
                null, DeliveryReport.UNDETERMINED, null, null, "d", null));
    }

    @Test
    void anUnrepresentableResponseNamesTheAbstentionAndHasACoherentText() {
        String rule = RunInterruption.RULE;
        assertViolation(rule, () -> new RunInterruption(0, "OP", ExtractionCapability.SYSTEM_IDENTITY,
                CoverageScope.system(), null, new TreeMap<>(), List.of(), InterruptionCause.UNREPRESENTABLE_RESPONSE,
                null, "R", DeliveryReport.SENT, TEXT, null, "d", null));
        assertViolation(rule, () -> new RunInterruption(0, "OP", ExtractionCapability.SYSTEM_IDENTITY,
                CoverageScope.system(), null, new TreeMap<>(), List.of(), InterruptionCause.UNREPRESENTABLE_RESPONSE,
                "WHY", "R", DeliveryReport.SENT, null, TEXT, "d", null));
        assertViolation(rule, () -> new RunInterruption(0, "OP", ExtractionCapability.SYSTEM_IDENTITY,
                CoverageScope.system(), null, new TreeMap<>(), List.of(), InterruptionCause.UNREPRESENTABLE_RESPONSE,
                "WHY", "R", DeliveryReport.UNDETERMINED, TEXT, null, "d", null));
    }

    // --- Interrupción no snapshot ------------------------------------------------------------------------------------

    @Test
    void theInterruptionIsNotAStepAndHasNoStepCoverage() {
        SnapshotData d = C5bSnapshots.interrupted("snap-i", "run-i", T).data();
        assertEquals(5, d.steps().size());
        assertEquals(List.of(1, 2, 3, 4, 5), d.steps().stream().map(s -> s.ordinal()).toList());
        assertTrue(d.coverage().stream().noneMatch(c -> c.basis() == CoverageBasis.STEP
                && c.scope().equals(CoverageScope.library("TLIBB"))));
        assertEquals(d.steps().size(), d.coverage().stream().filter(c -> c.basis() == CoverageBasis.STEP).count());
        assertTrue(d.evidence().stream().noneMatch(e -> d.interruption().artifactHash().equals(e.artifactHash())),
                "non se crea ningunha evidencia para os bytes da interrupción");
        // Sen cobertura do ámbito interrompido, a consulta non conclúe ausencia.
        InventoryAnswer a = new InventoryQuery(d).findObject("TLIBB", "PGM009", "*PGM");
        assertEquals(AbsenceAnswer.UNKNOWN, a.answer());
        assertEquals("NO_COVERAGE_FOR_SCOPE", a.reason());
    }

    @Test
    void theRunMustBeAbortedAndTheInterruptionMustFollowExistingSteps() {
        SnapshotBuilder finished = base(RunState.FINISHED);
        finished.interruption(unrepresentable(2, "TLIBA"), List.of(SOURCE_NEW), R2);
        assertViolation(RunInterruption.RULE, finished::build);
        assertBuildViolation(RunInterruption.RULE, b -> b.interruption(unrepresentable(3, "TLIBA"), List.of(SOURCE_NEW), R2));
    }

    @Test
    void laterStepsCanOnlyBeRunAbortedOrPolicy() {
        assertBuildViolation(RunInterruption.RULE, b -> {
            b.interruption(unrepresentable(1, "TLIBA"), List.of(SOURCE_NEW), R2);
        });
        assertBuildViolation(RunInterruption.RULE, b -> {
            b.interruption(unrepresentable(2, "TLIBA"), List.of(SOURCE_NEW), R2);
            b.step(step(3, ExtractionCapability.OBJECT_INVENTORY, CoverageScope.library("TLIBB"),
                    new StepExecution.NotAttempted(NotAttemptedReason.PRIOR_FAILURE, null, "o anterior fallou")));
        });
        SnapshotBuilder ok = base(RunState.ABORTED);
        ok.interruption(unrepresentable(2, "TLIBA"), List.of(SOURCE_NEW), R2);
        ok.step(step(3, ExtractionCapability.OBJECT_INVENTORY, CoverageScope.library("TLIBB"),
                new StepExecution.NotAttempted(NotAttemptedReason.RUN_ABORTED, null, "interrompida")));
        assertEquals(2, ok.build().data().interruption().afterOrdinal());
    }

    @Test
    void anInterruptionOnALibraryOutsideTheProfileIsRejected() {
        assertBuildViolation("B2.2-5", b -> b.interruption(unrepresentable(2, "TLIBX"), List.of(SOURCE_NEW), R2));
    }

    @Test
    void withoutConfirmedIdentityOnlyTheIdentityCanBeInterrupted() {
        SnapshotBuilder b = new SnapshotBuilder("snap-u", ContentModel.I1_B3);
        b.run(run("run-u", T, RunState.ABORTED)).profile(profile()).assumption(ASSUMPTION).evidence(declaration())
                .interruption(cannotServe(0, ExtractionCapability.LIBRARY_INVENTORY, CoverageScope.system()),
                        List.of(), null);
        assertViolation("B2.2-2", b::build);

        SnapshotBuilder ok = new SnapshotBuilder("snap-u2", ContentModel.I1_B3);
        ok.run(run("run-u2", T, RunState.ABORTED)).profile(profile()).assumption(ASSUMPTION).evidence(declaration())
                .interruption(cannotServe(0, ExtractionCapability.SYSTEM_IDENTITY, CoverageScope.system()),
                        List.of(), null);
        RunInterruption i = ok.build().data().interruption();
        assertEquals(InterruptionCause.PROVIDER_CANNOT_SERVE, i.cause());
        assertTrue(i.assumptionIds().isEmpty(), "sen artefacto non hai obriga de supostos (DB-1)");
        assertNull(i.artifactHash());
    }

    @Test
    void anInterruptionIsGivenUnresolvedAndAtMostOnce() {
        RunInterruption resolved = unrepresentable(2, "TLIBA").withResolution(List.of("PV-TEST-01"), null);
        assertViolation(RunInterruption.RULE, () -> base(RunState.ABORTED).interruption(resolved, List.of(), null));
        assertViolation(RunInterruption.RULE, () -> base(RunState.ABORTED)
                .interruption(cannotServe(2, ExtractionCapability.SYSTEM_PROFILE, CoverageScope.system()), List.of(), R2));
        SnapshotBuilder twice = base(RunState.ABORTED).interruption(unrepresentable(2, "TLIBA"), List.of(), null);
        assertViolation(RunInterruption.RULE, () -> twice.interruption(unrepresentable(2, "TLIBA"), List.of(), null));
    }

    // --- Artefacto, supostos e PD-12 ------------------------------------------------------------------------------

    @Test
    void anArtifactReferencedOnlyByTheInterruptionIsAReferencedArtifact() {
        SnapshotData d = C5bSnapshots.interrupted("snap-i", "run-i", T).data();
        RunInterruption i = d.interruption();
        assertEquals(R2.hash(), i.artifactHash());
        assertTrue(d.artifact(R2.hash().toString()).isPresent());
        // Sen a referencia da interrupción, o artefacto quedaría sen referencias.
        assertViolation(Require.MODEL, () -> copy(d, d.contentModel(), i.withResolution(i.assumptionIds(), null)));
        // A referencia debe apuntar a un artefacto do snapshot.
        assertViolation(RunInterruption.RULE, () -> copy(d, d.contentModel(),
                i.withResolution(i.assumptionIds(), Sha256.of("outro".getBytes(StandardCharsets.UTF_8)))));
        // Os supostos citados deben estar declarados.
        assertViolation("B4.12", () -> copy(d, d.contentModel(),
                i.withResolution(List.of("PV-NON-DECLARADO"), i.artifactHash())));
    }

    @Test
    void pd12ASyntheticInterruptionWithBytesCitesAtLeastOneAssumption() {
        SnapshotData d = C5bSnapshots.interrupted("snap-i", "run-i", T).data();
        RunInterruption i = d.interruption();
        assertViolation("PD-12", () -> copy(d, d.contentModel(), i.withResolution(List.of(), i.artifactHash())));
    }

    @Test
    void citableAssumptionsAndConflictsFollowC5AssumptionsV1() {
        SnapshotData d = C5bSnapshots.interrupted("snap-i", "run-i", T).data();
        // PV-TEST-01: xa declarado co mesmo enunciado; PV-TEST-R2: novo; PV-TEST-02: conflito.
        assertEquals(List.of("PV-TEST-01", "PV-TEST-R2"), d.interruption().assumptionIds());
        assertTrue(d.assumptions().contains(SOURCE_NEW));
        assertTrue(d.assumptions().contains(DECLARED_02));
        assertFalse(d.assumptions().contains(SOURCE_02));
        List<Diagnostic> conflicts = d.diagnostics().stream()
                .filter(x -> SnapshotBuilder.CONFLICT_CODE.equals(x.code())).toList();
        assertEquals(1, conflicts.size());
        Diagnostic c = conflicts.get(0);
        assertEquals(DiagnosticSeverity.WARNING, c.severity());
        assertEquals(CodeKind.TOOL, c.codeKind());
        assertNull(c.stepOrdinal());
        assertNull(c.evidenceId());
        assertEquals(SnapshotBuilder.ASSUMPTIONS_RULE, c.rule());
        assertEquals("C5-ASSUMPTIONS-V1: o suposto \"PV-TEST-02\" non se cita na interrupción por conflito;"
                + " enunciado declarado=\"SINTÉTICO: enunciado declarado polo snapshot\";"
                + " enunciado da orixe=\"SINTÉTICO: enunciado distinto declarado pola orixe\"", c.messageLiteral());
    }

    @Test
    void repeatedSourceAssumptionsAreProcessedOnceOrRejected() {
        SnapshotBuilder same = base(RunState.ABORTED)
                .interruption(unrepresentable(2, "TLIBA"), List.of(SOURCE_NEW, SOURCE_NEW, ASSUMPTION), R2);
        assertEquals(List.of("PV-TEST-01", "PV-TEST-R2"), same.build().data().interruption().assumptionIds());
        assertBuildViolation(Require.MODEL, b -> b.interruption(unrepresentable(2, "TLIBA"),
                List.of(SOURCE_NEW, new Assumption(SOURCE_NEW.id(), "SINTÉTICO: outro enunciado")), R2));
    }

    @Test
    void db4WithoutCitableAssumptionsTheBytesAreNotKeptAndTheirHashIsRecorded() {
        SnapshotData d = C5bSnapshots.notPreserved("snap-n", "run-n", T).data();
        RawArtifact lostBytes = RawArtifact.of("application/json",
                "{\"synthetic\":true,\"rows\":[[\"TLIBA\"]]}".getBytes(StandardCharsets.UTF_8));
        assertNull(d.interruption().artifactHash());
        assertTrue(d.interruption().assumptionIds().isEmpty());
        assertFalse(d.artifact(lostBytes.hash().toString()).isPresent(), "os bytes non se conservan no snapshot");
        Diagnostic lost = d.diagnostics().stream()
                .filter(x -> SnapshotBuilder.NOT_PRESERVED_CODE.equals(x.code())).findFirst().orElseThrow();
        assertEquals(DiagnosticSeverity.ERROR, lost.severity());
        assertEquals(CodeKind.TOOL, lost.codeKind());
        assertNull(lost.stepOrdinal());
        assertEquals(SnapshotBuilder.ASSUMPTIONS_RULE, lost.rule());
        assertEquals("C5-ASSUMPTIONS-V1: os bytes recibidos non se conservan no snapshot (ningún suposto da orixe é"
                + " citable); hash=" + lostBytes.hash() + "; tamaño=" + lostBytes.size(), lost.messageLiteral());
    }

    @Test
    void aRealSnapshotKeepsTheBytesEvenWithoutCitableAssumptions() {
        ExtractionRun real = new ExtractionRun("run-r", SYSTEM, ibmi.intelligence.domain.TestSnapshots.PROFILE_ID, ProfileMode.LAB,
                DataOrigin.REAL, "0.1.0-test", List.of(new ProviderDescriptor("replay-test", "1", "REPLAY",
                        "Reprodución local: sen conexión")), T, T.plusSeconds(10), RunState.ABORTED);
        SnapshotBuilder b = new SnapshotBuilder("snap-r", ContentModel.I1_B3);
        b.run(real).profile(profile()).assumption(ASSUMPTION).assumption(DECLARED_02).evidence(declaration());
        C5bSnapshots.identityAndLibraries(b, T);
        b.interruption(unrepresentable(2, "TLIBA"), List.of(SOURCE_02), R2);
        RunInterruption i = b.build().data().interruption();
        assertEquals(R2.hash(), i.artifactHash());
        assertTrue(i.assumptionIds().isEmpty());
    }

    @Test
    void theResultDoesNotDependOnTheOrderOfTheCalls() {
        Snapshot reference = C5bSnapshots.interrupted("snap-i", "run-i", T);
        // Mesmo contido con outra orde: a interrupción antes que os pasos e os supostos, a orixe en orde inversa,
        // os pasos posteriores primeiro e a declaración do suposto en conflito ao final.
        SnapshotBuilder b = new SnapshotBuilder("snap-i", ContentModel.I1_B3);
        b.interruption(new RunInterruption(3, "TEST_OP_OBJECT_INVENTORY", ExtractionCapability.OBJECT_INVENTORY,
                        CoverageScope.library("TLIBB"), ObjectTypeSelection.allTypes(),
                        C5bSnapshots.libraryParams("TLIBB"), List.of(), InterruptionCause.UNREPRESENTABLE_RESPONSE,
                        "WARNING_STATE_WITHOUT_WARNING", "TEST-CLASSIFY-V1", DeliveryReport.SENT,
                        "SELECT ... TLIBB (sintético)", null, "SINTÉTICO: SQLSTATE de aviso sen avisos (E9)", null),
                List.of(ASSUMPTION, SOURCE_02, SOURCE_NEW), R2);
        b.step(step(5, ExtractionCapability.SYSTEM_PROFILE, CoverageScope.system(),
                new StepExecution.NotAttempted(NotAttemptedReason.RUN_ABORTED, null, "execución interrompida")));
        b.step(step(4, ExtractionCapability.OBJECT_INVENTORY, CoverageScope.library("TLIBX"),
                new StepExecution.NotAttempted(NotAttemptedReason.POLICY, PolicyRule.ALLOWED_LIBRARIES,
                        "TLIBX non está en allowed_libraries")));
        b.aggregateObjectInventory(2);
        b.diagnostic(Diagnostic.of(DiagnosticSeverity.ERROR, CodeKind.TOOL,
                "TEST-CLASSIFY-V1:WARNING_STATE_WITHOUT_WARNING",
                "TEST-CLASSIFY-V1: abstención (WARNING_STATE_WITHOUT_WARNING)", null, null, "TEST-CLASSIFY-V1"));
        b.run(run("run-i", T, RunState.ABORTED)).profile(profile()).evidence(declaration());
        RawArtifact a3 = artifact("{\"synthetic\":true,\"rows\":[[\"PGM001\",\"*PGM\"]]}");
        b.artifact(a3).step(step(3, ExtractionCapability.OBJECT_INVENTORY, CoverageScope.library("TLIBA"),
                executed(a3, StepOutcome.COMPLETED, 1L, List.of(), T.plusMillis(3))));
        ibmi.intelligence.domain.TestSnapshots.observe(b, a3, 3, 0, new ObjectKey(SYSTEM, ObjectKey.SYSBAS, "TLIBA", "PGM001", "*PGM"),
                ObservedValue.present("2026-02-01-09.00.00.000000"), Preservation.PRIMARY_PRESERVED);
        C5bSnapshots.identityAndLibraries(b, T);
        b.assumption(DECLARED_02).assumption(ASSUMPTION);
        Snapshot reordered = b.build();
        assertEquals(reference.contentHash(), reordered.contentHash());
        assertEquals(reference.manifestHash(), reordered.manifestHash());
        assertEquals(SnapshotCanonicalForm.contentJson(reference.data()),
                SnapshotCanonicalForm.contentJson(reordered.data()));
    }

    @Test
    void aFailedBuildLeavesTheBuilderUnchanged() {
        SnapshotBuilder b = base(RunState.FINISHED);
        b.interruption(unrepresentable(2, "TLIBA"), List.of(SOURCE_NEW), R2);
        assertViolation(RunInterruption.RULE, b::build);
        b.run(run("run-t", T, RunState.ABORTED));
        Snapshot s = b.build();
        assertEquals(List.of("PV-TEST-R2"), s.data().interruption().assumptionIds());
        assertEquals(1, s.data().assumptions().stream().filter(a -> a.id().equals("PV-TEST-R2")).count());
    }

    // --- Agregado ---------------------------------------------------------------------------------------------------

    @Test
    void anInterruptedChildOfTheAggregateIsFailedOrPartialWithANote() {
        CoverageRecord agg = aggregate(C5bSnapshots.interrupted("snap-i", "run-i", T).data());
        assertTrue(agg.reason().contains("LIBRARY:TLIBB=SCOPE_FAILED(INTERRUPTED:UNREPRESENTABLE_RESPONSE)"),
                agg.reason());
        assertTrue(agg.childScopes().contains(CoverageScope.library("TLIBB")));

        // Con outro rexistro do mesmo fillo (só *PGM, completo), o fillo queda PARTIAL coa nota.
        SnapshotBuilder b = base(RunState.ABORTED);
        RawArtifact pgm = artifact("{\"synthetic\":true,\"rows\":[]}");
        b.artifact(pgm).step(step(3, ExtractionCapability.OBJECT_INVENTORY, CoverageScope.library("TLIBB"),
                ObjectTypeSelection.of("*PGM"), executed(pgm, StepOutcome.COMPLETED, 0L, List.of(), T)));
        b.interruption(unrepresentable(3, "TLIBB"), List.of(SOURCE_NEW), R2).aggregateObjectInventory(2);
        CoverageRecord partial = aggregate(b.build().data());
        assertTrue(partial.reason().contains("LIBRARY:TLIBB=SCOPE_PARTIAL(INTERRUPTED:UNREPRESENTABLE_RESPONSE)"),
                partial.reason());
    }

    @Test
    void withoutInterruptionTheAggregateIsTheSameAsBefore() {
        SnapshotData d = C5bSnapshots.delivery("snap-d", "run-d", T).data();
        CoverageRecord agg = aggregate(d);
        CoverageRecord enumeration = d.coverage().stream()
                .filter(c -> c.basis() == CoverageBasis.STEP && c.stepOrdinal() == 2).findFirst().orElseThrow();
        List<CoverageRecord> stepBased = d.coverage().stream().filter(c -> c.basis() == CoverageBasis.STEP).toList();
        assertEquals(CoverageRecord.aggregate(enumeration, new java.util.TreeSet<>(agg.childScopes()), stepBased), agg);
        assertFalse(agg.reason().contains("INTERRUPTED"));
    }

    private static CoverageRecord aggregate(SnapshotData d) {
        return d.coverage().stream().filter(c -> c.basis() == CoverageBasis.AGGREGATE).findFirst().orElseThrow();
    }

    /** Copia do contido co modelo e a interrupción indicados (a validación faise de novo no construtor). */
    static SnapshotData copy(SnapshotData d, ContentModel model, RunInterruption interruption) {
        return new SnapshotData(d.snapshotId(), d.run(), d.profile(), d.observedIdentity(), d.identityCheck(),
                d.systemProfile(), d.capabilities(), d.steps(), d.artifacts(), d.evidence(), d.coverage(),
                d.observations(), d.diagnostics(), d.assumptions(), model, interruption);
    }

    @Test
    void theC5DiagnosticsHaveNoStepNorEvidence() {
        for (SnapshotData d : List.of(C5bSnapshots.interrupted("snap-i", "run-i", T).data(),
                C5bSnapshots.notPreserved("snap-n", "run-n", T).data())) {
            assertNotNull(d.interruption());
            List<Diagnostic> c5 = d.diagnostics().stream()
                    .filter(x -> SnapshotBuilder.ASSUMPTIONS_RULE.equals(x.rule())).toList();
            assertFalse(c5.isEmpty());
            assertTrue(c5.stream().allMatch(x -> x.stepOrdinal() == null && x.evidenceId() == null));
        }
    }
}
