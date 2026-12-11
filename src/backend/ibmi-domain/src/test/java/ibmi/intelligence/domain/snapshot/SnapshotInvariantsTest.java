package ibmi.intelligence.domain.snapshot;

import static ibmi.intelligence.domain.TestSnapshots.SYSTEM;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import ibmi.intelligence.domain.TestSnapshots;
import ibmi.intelligence.domain.common.InvariantViolationException;
import ibmi.intelligence.domain.coverage.CoverageBasis;
import ibmi.intelligence.domain.coverage.CoverageRecord;
import ibmi.intelligence.domain.coverage.CoverageScope;
import ibmi.intelligence.domain.coverage.CoverageState;
import ibmi.intelligence.domain.coverage.ObjectTypeSelection;
import ibmi.intelligence.domain.evidence.Evidence;
import ibmi.intelligence.domain.evidence.Preservation;
import ibmi.intelligence.domain.extraction.ExtractionCapability;
import ibmi.intelligence.domain.extraction.ExtractionStep;
import ibmi.intelligence.domain.extraction.NotAttemptedReason;
import ibmi.intelligence.domain.extraction.RunState;
import ibmi.intelligence.domain.extraction.StepExecution;
import ibmi.intelligence.domain.extraction.StepOutcome;
import ibmi.intelligence.domain.object.ObjectIncarnation;
import ibmi.intelligence.domain.object.ObjectKey;
import ibmi.intelligence.domain.object.ObjectObservation;
import ibmi.intelligence.domain.object.ObservedValue;
import ibmi.intelligence.domain.system.Capability;
import ibmi.intelligence.domain.system.CapabilityState;
import ibmi.intelligence.domain.system.IdentityCheckResult;
import ibmi.intelligence.domain.system.IdentityCheckStatus;
import ibmi.intelligence.domain.system.IdentifierType;
import ibmi.intelligence.domain.system.ObservedIdentifier;
import ibmi.intelligence.domain.system.ObservedSystemIdentity;
import ibmi.intelligence.domain.system.PolicyRule;
import ibmi.intelligence.domain.system.SystemId;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/** Invariantes que relacionan entidades do snapshot. Cada caso comproba a regra que debe saltar. */
class SnapshotInvariantsTest {
    private static final Instant T = Instant.parse("2026-11-27T10:00:00Z");

    private static SnapshotBuilder base() {
        return TestSnapshots.standardBuilder("snap-1", "run-1", T);
    }

    private static SnapshotData data() {
        return TestSnapshots.standard("snap-1", "run-1", T).data();
    }

    private static void assertViolation(String invariant, Executable e) {
        InvariantViolationException ex = assertThrows(InvariantViolationException.class, e);
        assertEquals(invariant, ex.invariant(), ex.getMessage());
    }

    private static void assertBuildViolation(String invariant, Consumer<SnapshotBuilder> change) {
        SnapshotBuilder b = base();
        change.accept(b);
        assertViolation(invariant, b::build);
    }

    private static SnapshotData withCoverage(SnapshotData d, List<CoverageRecord> coverage) {
        return new SnapshotData(d.snapshotId(), d.run(), d.profile(), d.observedIdentity(), d.identityCheck(),
                d.systemProfile(), d.capabilities(), d.steps(), d.artifacts(), d.evidence(), coverage, d.observations(),
                d.diagnostics(), d.assumptions());
    }

    private static SnapshotData withObservations(SnapshotData d, List<ObjectObservation> obs) {
        return new SnapshotData(d.snapshotId(), d.run(), d.profile(), d.observedIdentity(), d.identityCheck(),
                d.systemProfile(), d.capabilities(), d.steps(), d.artifacts(), d.evidence(), d.coverage(), obs,
                d.diagnostics(), d.assumptions());
    }

    private static List<CoverageRecord> replaceAggregate(SnapshotData d, UnaryOperator<CoverageRecord> f) {
        return d.coverage().stream().map(c -> c.basis() == CoverageBasis.AGGREGATE ? f.apply(c) : c).toList();
    }

    @Test
    void fixturesAreValid() {
        Snapshot s = TestSnapshots.standard("snap-1", "run-1", T);
        assertEquals(6, s.data().steps().size());
        assertEquals(IdentityCheckStatus.MATCH, s.data().identityCheck().status());
        TestSnapshots.extended("snap-e", "run-e", T);
        assertEquals(IdentityCheckStatus.UNCONFIRMED,
                TestSnapshots.abortedUnconfirmed("snap-u", "run-u", T).data().identityCheck().status());
    }

    @Test
    void invCov1EveryStepHasExactlyOneDerivedRecordAndForgedStatesAreRejected() {
        SnapshotData d = data();
        List<CoverageRecord> forged = new ArrayList<>();
        for (CoverageRecord c : d.coverage()) {
            if (c.basis() == CoverageBasis.STEP && c.stepOrdinal() == 5) {
                forged.add(new CoverageRecord(c.scope(), c.capability(), c.objectTypes(), CoverageState.SCOPE_COMPLETE,
                        c.basis(), c.stepOrdinal(), c.rowCount(), c.childScopes(), c.reason()));
            } else {
                forged.add(c);
            }
        }
        assertViolation("INV-COV-1", () -> withCoverage(d, forged));
        List<CoverageRecord> missing = d.coverage().stream()
                .filter(c -> !(c.basis() == CoverageBasis.STEP && c.stepOrdinal() == 6)).toList();
        assertViolation("INV-COV-1", () -> withCoverage(d, missing));
        List<CoverageRecord> duplicated = new ArrayList<>(d.coverage());
        duplicated.add(d.coverage().stream().filter(c -> c.basis() == CoverageBasis.STEP).findFirst().orElseThrow());
        assertViolation("INV-COV-1", () -> withCoverage(d, duplicated));
    }

    @Test
    void invCov1ForgedTypesInCoverageAreRejected() {
        SnapshotData d = data();
        List<CoverageRecord> forged = d.coverage().stream().map(c -> c.basis() == CoverageBasis.STEP && c.stepOrdinal() == 5
                ? new CoverageRecord(c.scope(), c.capability(), ObjectTypeSelection.of("*PGM"), c.state(), c.basis(),
                c.stepOrdinal(), c.rowCount(), c.childScopes(), c.reason()) : c).toList();
        assertViolation("INV-COV-1", () -> withCoverage(d, forged));
    }

    @Test
    void invCov2ForgedAggregateStateIsRejected() {
        SnapshotData d = data();
        assertViolation("INV-COV-2", () -> withCoverage(d, replaceAggregate(d, c -> new CoverageRecord(c.scope(),
                c.capability(), c.objectTypes(), CoverageState.SCOPE_COMPLETE, c.basis(), c.stepOrdinal(), null,
                c.childScopes(), c.reason()))));
    }

    @Test
    void e8aAggregateOmittingAnExpectedChildIsRejected() {
        SnapshotData d = data();
        CoverageRecord enumeration = d.coverage().stream().filter(c -> c.stepOrdinal() == 3 && c.basis() == CoverageBasis.STEP)
                .findFirst().orElseThrow();
        // O agregado que daría COMPLETE omitindo TLIBB (parcial).
        CoverageRecord omitted = CoverageRecord.aggregate(enumeration,
                java.util.Set.of(CoverageScope.library("TLIBA")), d.coverage());
        assertEquals(CoverageState.SCOPE_COMPLETE, omitted.state());
        assertViolation("INV-COV-2", () -> withCoverage(d, replaceAggregate(d, c -> omitted)));
    }

    @Test
    void e8bAggregateOverAnotherCapabilityStepIsRejected() {
        SnapshotData d = data();
        assertViolation("INV-COV-2", () -> withCoverage(d, replaceAggregate(d, c -> new CoverageRecord(c.scope(),
                c.capability(), c.objectTypes(), c.state(), c.basis(), 1, null, c.childScopes(), c.reason()))));
        assertBuildViolation("INV-COV-2", b -> b.aggregateObjectInventory(1));
    }

    @Test
    void invCov4PolicyOnlyIfTheProfileReallyExcludesTheLibrary() {
        assertBuildViolation("INV-COV-4", b -> b.step(TestSnapshots.step(7, ExtractionCapability.OBJECT_INVENTORY,
                CoverageScope.library("TLIBA"),
                new StepExecution.NotAttempted(NotAttemptedReason.POLICY, PolicyRule.ALLOWED_LIBRARIES, "falso"))));
        assertBuildViolation("INV-COV-4", b -> b.step(TestSnapshots.step(7, ExtractionCapability.SYSTEM_PROFILE,
                CoverageScope.system(),
                new StepExecution.NotAttempted(NotAttemptedReason.POLICY, PolicyRule.ALLOWED_LIBRARIES, "falso"))));
    }

    @Test
    void e10NotAllowedLibraryCannotBeMarkedPriorFailure() {
        for (NotAttemptedReason r : List.of(NotAttemptedReason.PRIOR_FAILURE, NotAttemptedReason.CAPABILITY_UNAVAILABLE)) {
            assertBuildViolation("E10", b -> b.step(TestSnapshots.step(7, ExtractionCapability.OBJECT_INVENTORY,
                    CoverageScope.library("TLIBY"), new StepExecution.NotAttempted(r, null, "x"))));
        }
    }

    @Test
    void b22ExecutedStepOnALibraryNotAllowedByTheProfileIsRejected() {
        RawArtifact a = TestSnapshots.artifact("{\"synthetic\":true,\"x\":7}");
        assertBuildViolation("B2.2-5", b -> b.artifact(a).step(TestSnapshots.step(7,
                ExtractionCapability.OBJECT_INVENTORY, CoverageScope.library("TLIBX"),
                TestSnapshots.executed(a, StepOutcome.COMPLETED, 0L, List.of(), T))));
    }

    @Test
    void d3ObservationsOnlyFromExecutedSteps() {
        ObjectKey k = new ObjectKey(SYSTEM, ObjectKey.SYSBAS, "TLIBX", "P", "*PGM");
        assertBuildViolation("D-3", b -> b.observation(new ObjectObservation(6, 0, k,
                new ObjectIncarnation.Unknown(k, 6, 0), new TreeMap<>(), null, TestSnapshots.declaration().id())));
    }

    @Test
    void d3ExecutedStepMustReferenceAStoredArtifact() {
        RawArtifact notAdded = TestSnapshots.artifact("{\"synthetic\":true,\"x\":8}");
        assertBuildViolation("D-3", b -> b.step(TestSnapshots.step(7, ExtractionCapability.OBJECT_INVENTORY,
                CoverageScope.library("TLIBA"), TestSnapshots.executed(notAdded, StepOutcome.COMPLETED, 0L, List.of(), T))));
    }

    @Test
    void invEv5EvidenceFromAnotherSystemCannotSupportThisSnapshot() {
        Evidence foreign = Evidence.humanDeclaration(new SystemId("SYN-OTHER"), "outro sistema", "SYN-TESTER", T,
                TestSnapshots.RECORDER);
        assertBuildViolation("INV-EV-5", b -> b.evidence(foreign));
    }

    @Test
    void invEv6EvidenceLocatedInANotAttemptedStepIsRejected() {
        RawArtifact a = TestSnapshots.artifact("{\"synthetic\":true,\"x\":12}");
        assertBuildViolation("INV-EV-6", b -> b.artifact(a)
                .evidence(Evidence.commandOutput(SYSTEM, Preservation.PRIMARY_PRESERVED, a.hash(), 6, TestSnapshots.RECORDER)));
        assertBuildViolation("INV-EV-6", b -> b.artifact(a)
                .evidence(Evidence.commandOutput(SYSTEM, Preservation.PRIMARY_PRESERVED, a.hash(), 99, TestSnapshots.RECORDER)));
    }

    @Test
    void invEv2DerivedEvidenceCannotBeStrongerThanItsSource() {
        RawArtifact a = TestSnapshots.artifact("{\"synthetic\":true,\"x\":9}");
        assertBuildViolation("INV-EV-2", b -> {
            b.artifact(a).step(TestSnapshots.step(7, ExtractionCapability.OBJECT_INVENTORY, CoverageScope.library("TLIBA"),
                    TestSnapshots.executed(a, StepOutcome.COMPLETED, 1L, List.of(), T)));
            Evidence transcribed = Evidence.catalogRow(SYSTEM, Preservation.TRANSCRIBED, a.hash(), 7, 0, List.of(),
                    TestSnapshots.RECORDER);
            b.evidence(transcribed).evidence(Evidence.derived(SYSTEM, Preservation.PRIMARY_PRESERVED, a.hash(),
                    List.of(transcribed.id()), TestSnapshots.NORMALIZER));
        });
    }

    @Test
    void invEv6DerivedEvidenceMustPointToTheOriginalArtifactOfItsSource() {
        RawArtifact other = TestSnapshots.artifact("{\"synthetic\":true,\"x\":10}");
        Evidence anySource = data().evidence().stream().filter(e -> e.locator().rowIndex() != null).findFirst().orElseThrow();
        assertBuildViolation("INV-EV-6", b -> b.artifact(other).evidence(Evidence.derived(SYSTEM,
                Preservation.PRIMARY_PRESERVED, other.hash(), List.of(anySource.id()), TestSnapshots.NORMALIZER)));
    }

    @Test
    void invEv6ObservationEvidenceMustTraceBackToItsRow() {
        SnapshotData d = data();
        ObjectKey k = new ObjectKey(SYSTEM, ObjectKey.SYSBAS, "TLIBA", "PGM009", "*PGM");
        String row0Evidence = d.observations().stream().filter(o -> o.stepOrdinal() == 4 && o.rowIndex() == 0)
                .findFirst().orElseThrow().evidenceId();
        List<ObjectObservation> obs = new ArrayList<>(d.observations().stream()
                .filter(o -> !(o.stepOrdinal() == 4 && o.rowIndex() == 1)).toList());
        obs.add(new ObjectObservation(4, 1, k, new ObjectIncarnation.Unknown(k, 4, 1), new TreeMap<>(), null, row0Evidence));
        assertViolation("INV-EV-6", () -> withObservations(d, obs));
    }

    @Test
    void b42ObjectObservationMustBelongToTheStepLibrary() {
        SnapshotData d = data();
        ObjectObservation o = d.observations().stream().filter(x -> x.stepOrdinal() == 4 && x.rowIndex() == 0)
                .findFirst().orElseThrow();
        ObjectKey wrong = new ObjectKey(SYSTEM, ObjectKey.SYSBAS, "TLIBB", o.key().name(), o.key().type());
        ObjectIncarnation.Known known = (ObjectIncarnation.Known) o.incarnation();
        List<ObjectObservation> obs = new ArrayList<>(d.observations());
        obs.remove(o);
        obs.add(new ObjectObservation(4, 0, wrong, new ObjectIncarnation.Known(wrong, known.observedCreationRaw()),
                o.attributes(), o.creationAttribute(), o.evidenceId()));
        assertViolation("B4.2", () -> withObservations(d, obs));
    }

    @Test
    void g4ListingCanOnlyObserveRequestedTypes() {
        SnapshotBuilder b = new SnapshotBuilder("s-g4");
        RawArtifact a1 = TestSnapshots.artifact("{\"synthetic\":true,\"types\":\"*PGM\",\"rows\":[[\"FILE01\",\"*FILE\"]]}");
        Evidence row = Evidence.catalogRow(SYSTEM, Preservation.PRIMARY_PRESERVED, a1.hash(), 1, 0, List.of(), TestSnapshots.RECORDER);
        ObjectKey file = new ObjectKey(SYSTEM, ObjectKey.SYSBAS, "TLIBA", "FILE01", "*FILE");
        b.run(TestSnapshots.run("r-g4", T, RunState.FINISHED)).profile(TestSnapshots.profile())
                .assumption(TestSnapshots.ASSUMPTION).evidence(TestSnapshots.declaration())
                .observedIdentity(new ObservedSystemIdentity(List.of(TestSnapshots.observedId(IdentifierType.ID_SYS, "TSTSYS"),
                        TestSnapshots.observedId(IdentifierType.ID_SER, "TSER0001"))))
                .artifact(a1).evidence(row)
                .step(TestSnapshots.step(1, ExtractionCapability.OBJECT_INVENTORY, CoverageScope.library("TLIBA"),
                        ObjectTypeSelection.of("*PGM"), TestSnapshots.executed(a1, StepOutcome.COMPLETED, 1L, List.of(), T)))
                .observation(new ObjectObservation(1, 0, file, new ObjectIncarnation.Unknown(file, 1, 0), new TreeMap<>(),
                        null, row.id()));
        assertViolation("G-4", b::build);
    }

    @Test
    void b412SyntheticExecutedStepsMustDeclareAssumptions() {
        RawArtifact a = TestSnapshots.artifact("{\"synthetic\":true,\"x\":11}");
        assertBuildViolation("B4.12", b -> b.artifact(a).step(new ExtractionStep(7, "OP",
                ExtractionCapability.OBJECT_INVENTORY, CoverageScope.library("TLIBA"), ObjectTypeSelection.allTypes(),
                new TreeMap<>(), List.of(), TestSnapshots.executed(a, StepOutcome.COMPLETED, 0L, List.of(), T))));
    }

    @Test
    void pd12SyntheticCapabilitiesAndIdentifiersMustDeclareAssumptions() {
        assertBuildViolation("PD-12", b -> b.capability(new Capability("CATALOG.SEN_SUPOSTO", CapabilityState.UNKNOWN,
                null, List.of(), List.of())));
        assertBuildViolation("PD-12", b -> b.observedIdentity(new ObservedSystemIdentity(List.of(
                ObservedIdentifier.observed(IdentifierType.ID_SYS, "TSTSYS", "REPLAY", "q", null, List.of()),
                TestSnapshots.observedId(IdentifierType.ID_SER, "TSER0001")))));
        assertBuildViolation("B4.12", b -> b.capability(new Capability("CATALOG.SUPOSTO_INEXISTENTE",
                CapabilityState.UNKNOWN, null, List.of(), List.of("PV-NON-DECLARADO"))));
    }

    @Test
    void e6bUnconfirmedIdentityWithExecutedStepsIsRejected() {
        assertBuildViolation("B2.2-2", b -> b.observedIdentity(new ObservedSystemIdentity(List.of())));
        assertBuildViolation("B2.2-2", b -> b.observedIdentity(new ObservedSystemIdentity(List.of(
                ObservedIdentifier.unavailable(IdentifierType.ID_SYS, "REPLAY", "q", null, TestSnapshots.PV),
                ObservedIdentifier.unavailable(IdentifierType.ID_SER, "REPLAY", "q", null, TestSnapshots.PV)))));
    }

    @Test
    void b22IdentityMismatchForbidsLaterExecution() {
        assertBuildViolation("B2.2-2", b -> b.observedIdentity(new ObservedSystemIdentity(List.of(
                TestSnapshots.observedId(IdentifierType.ID_SYS, "OTHERSYS"),
                TestSnapshots.observedId(IdentifierType.ID_SER, "TSER0001")))));
    }

    @Test
    void identityCheckStoredResultMustBeTheComputedOne() {
        SnapshotData d = data();
        assertViolation("A1.2.2", () -> new SnapshotData(d.snapshotId(), d.run(), d.profile(), d.observedIdentity(),
                new IdentityCheckResult(IdentityCheckStatus.WEAKENED, List.of()), d.systemProfile(), d.capabilities(),
                d.steps(), d.artifacts(), d.evidence(), d.coverage(), d.observations(), d.diagnostics(), d.assumptions()));
    }

    @Test
    void runAbortedReasonRequiresAbortedRun() {
        assertBuildViolation("MODEL", b -> b.step(TestSnapshots.step(7, ExtractionCapability.OBJECT_INVENTORY,
                CoverageScope.library("TLIBA"), new StepExecution.NotAttempted(NotAttemptedReason.RUN_ABORTED, null, "x"))));
    }

    @Test
    void unconfirmedRunIsValidWhenAbortedAndNothingElseExecuted() {
        Snapshot s = TestSnapshots.abortedUnconfirmed("snap-u", "run-u", T);
        assertEquals(RunState.ABORTED, s.data().run().state());
        assertEquals(CoverageState.SCOPE_FAILED, s.data().coverage().stream()
                .filter(c -> c.stepOrdinal() == 1).findFirst().orElseThrow().state());
        assertEquals(CoverageState.SCOPE_NOT_ATTEMPTED, s.data().coverage().stream()
                .filter(c -> c.stepOrdinal() == 2).findFirst().orElseThrow().state());
    }

    @Test
    void unreferencedArtifactsAreRejected() {
        assertBuildViolation("MODEL", b -> b.artifact(TestSnapshots.artifact("{\"orphan\":true}")));
    }

    @Test
    void extendedAggregateIsPartialWithPerChildDetail() {
        CoverageRecord agg = TestSnapshots.extended("snap-e", "run-e", T).data().coverage().stream()
                .filter(c -> c.basis() == CoverageBasis.AGGREGATE).findFirst().orElseThrow();
        assertEquals(CoverageState.SCOPE_PARTIAL, agg.state());
        assertEquals(List.of(CoverageScope.library("TLIBA"), CoverageScope.library("TLIBC"), CoverageScope.library("TLIBD")),
                agg.childScopes());
        assertEquals("AGGREGATE:enumeration=SCOPE_COMPLETE;LIBRARY:TLIBA=SCOPE_PARTIAL(COMPLETE_ONLY_FOR_SOME_TYPES);"
                + "LIBRARY:TLIBC=SCOPE_UNAUTHORIZED;LIBRARY:TLIBD=SCOPE_NOT_ATTEMPTED", agg.reason());
        assertEquals(ObservedValue.Kind.COLUMN_ABSENT, TestSnapshots.extended("snap-e", "run-e", T).data().observations()
                .stream().filter(o -> o.stepOrdinal() == 4).findFirst().orElseThrow().attributes().get("OBJCREATED").kind());
    }
}
