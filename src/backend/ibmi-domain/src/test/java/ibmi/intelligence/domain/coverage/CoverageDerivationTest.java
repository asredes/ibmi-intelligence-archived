package ibmi.intelligence.domain.coverage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.domain.TestSnapshots;
import ibmi.intelligence.domain.common.InvariantViolationException;
import ibmi.intelligence.domain.diagnostic.CodeKind;
import ibmi.intelligence.domain.extraction.ExtractionCapability;
import ibmi.intelligence.domain.extraction.ExtractionStep;
import ibmi.intelligence.domain.extraction.NotAttemptedReason;
import ibmi.intelligence.domain.extraction.StepExecution;
import ibmi.intelligence.domain.extraction.StepOutcome;
import ibmi.intelligence.domain.extraction.StepWarning;
import ibmi.intelligence.domain.hash.Sha256;
import ibmi.intelligence.domain.system.PolicyRule;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** D-3, INV-COV-2, INV-COV-3, INV-COV-4, E9 e G-4 a nivel de rexistro. */
class CoverageDerivationTest {
    private static final Instant T = Instant.parse("2026-11-27T10:00:00Z");
    private static final CoverageScope LIB = CoverageScope.library("TLIBA");
    private static final StepWarning AUTH = new StepWarning(CodeKind.SQLSTATE, "01548", "aviso", true, "W-1");

    private static ExtractionStep step(int n, CoverageScope scope, StepExecution ex) {
        return TestSnapshots.step(n, ExtractionCapability.OBJECT_INVENTORY, scope, ex);
    }

    private static ExtractionStep typedStep(int n, CoverageScope scope, ObjectTypeSelection types, StepExecution ex) {
        return TestSnapshots.step(n, ExtractionCapability.OBJECT_INVENTORY, scope, types, ex);
    }

    private static StepExecution.Executed executed(StepOutcome outcome, List<StepWarning> warnings) {
        return executed(outcome, null, warnings);
    }

    private static StepExecution.Executed executed(StepOutcome outcome, String sqlState, List<StepWarning> warnings) {
        return new StepExecution.Executed("REPLAY", "SELECT", outcome, "R-1", sqlState, null, 3L, warnings, T, 1,
                Sha256.of(new byte[] {9}));
    }

    @Test
    void executedOutcomesMapToCoverageStates() {
        assertEquals(CoverageState.SCOPE_COMPLETE,
                CoverageRecord.fromStep(step(1, LIB, executed(StepOutcome.COMPLETED, List.of()))).state());
        assertEquals(CoverageState.SCOPE_PARTIAL,
                CoverageRecord.fromStep(step(1, LIB, executed(StepOutcome.COMPLETED_WITH_WARNINGS, List.of(AUTH)))).state());
        assertEquals(CoverageState.SCOPE_UNAUTHORIZED,
                CoverageRecord.fromStep(step(1, LIB, executed(StepOutcome.UNAUTHORIZED, List.of()))).state());
        assertEquals(CoverageState.SCOPE_UNAVAILABLE,
                CoverageRecord.fromStep(step(1, LIB, executed(StepOutcome.UNAVAILABLE, List.of()))).state());
        assertEquals(CoverageState.SCOPE_FAILED,
                CoverageRecord.fromStep(step(1, LIB, executed(StepOutcome.FAILED, List.of()))).state());
    }

    @Test
    void invCov3AuthorizationWarningCannotBeComplete() {
        InvariantViolationException e = assertThrows(InvariantViolationException.class,
                () -> executed(StepOutcome.COMPLETED, List.of(AUTH)));
        assertEquals("INV-COV-3", e.invariant());
        CoverageRecord r = CoverageRecord.fromStep(step(1, LIB, executed(StepOutcome.COMPLETED_WITH_WARNINGS, List.of(AUTH))));
        assertEquals("EXECUTED:COMPLETED_WITH_WARNINGS:AUTHORIZATION_WARNING", r.reason());
    }

    @Test
    void pd4AnyWarningMakesCoveragePartial() {
        StepWarning other = new StepWarning(CodeKind.SQLSTATE, "01004", "aviso non de autorización", false, null);
        CoverageRecord r = CoverageRecord.fromStep(step(1, LIB, executed(StepOutcome.COMPLETED_WITH_WARNINGS, List.of(other))));
        assertEquals(CoverageState.SCOPE_PARTIAL, r.state());
    }

    @Test
    void e9WarningClassSqlStateRequiresARecordedWarning() {
        // E9 da auditoría: COMPLETED con SQLSTATE 01548 e sen avisos.
        assertEquals("E9", assertThrows(InvariantViolationException.class,
                () -> executed(StepOutcome.COMPLETED, "01548", List.of())).invariant());
        assertEquals("E9", assertThrows(InvariantViolationException.class,
                () -> executed(StepOutcome.FAILED, "01000", List.of())).invariant());
        // Co aviso rexistrado é válido e non pode ser COMPLETED.
        assertEquals(CoverageState.SCOPE_PARTIAL, CoverageRecord.fromStep(step(1, LIB,
                executed(StepOutcome.COMPLETED_WITH_WARNINGS, "01548", List.of(AUTH)))).state());
        // Outras clases de SQLSTATE non requiren aviso.
        executed(StepOutcome.COMPLETED, "00000", List.of());
        executed(StepOutcome.FAILED, "42704", List.of());
    }

    @Test
    void authorizationClassificationRequiresVersionedRule() {
        InvariantViolationException e = assertThrows(InvariantViolationException.class,
                () -> new StepWarning(CodeKind.SQLSTATE, "01548", "aviso", true, null));
        assertEquals("INV-COV-3", e.invariant());
    }

    @Test
    void d3PolicyNotAttemptedIsUnavailableByPolicy() {
        CoverageRecord r = CoverageRecord.fromStep(step(1, CoverageScope.library("TLIBX"),
                new StepExecution.NotAttempted(NotAttemptedReason.POLICY, PolicyRule.ALLOWED_LIBRARIES, "non permitida")));
        assertEquals(CoverageState.SCOPE_UNAVAILABLE_BY_POLICY, r.state());
        assertNull(r.rowCount());
    }

    @ParameterizedTest
    @EnumSource(value = NotAttemptedReason.class, names = {"PRIOR_FAILURE", "CAPABILITY_UNAVAILABLE", "RUN_ABORTED"})
    void d3OtherNotAttemptedReasonsAreNotAttempted(NotAttemptedReason reason) {
        CoverageRecord r = CoverageRecord.fromStep(step(1, LIB, new StepExecution.NotAttempted(reason, null, "x")));
        assertEquals(CoverageState.SCOPE_NOT_ATTEMPTED, r.state());
        assertEquals("NOT_ATTEMPTED:" + reason.name(), r.reason());
    }

    @Test
    void invCov4PolicyReasonRequiresProfileRuleAndOnlyPolicyMayCarryIt() {
        assertThrows(InvariantViolationException.class,
                () -> new StepExecution.NotAttempted(NotAttemptedReason.POLICY, null, "x"));
        assertThrows(InvariantViolationException.class,
                () -> new StepExecution.NotAttempted(NotAttemptedReason.PRIOR_FAILURE, PolicyRule.ALLOWED_LIBRARIES, "x"));
    }

    @Test
    void d3ExecutedStepMustKeepItsLiteralResult() {
        InvariantViolationException e = assertThrows(InvariantViolationException.class,
                () -> new StepExecution.Executed("REPLAY", "SELECT", StepOutcome.FAILED, "R-1", null, null, null,
                        List.of(), T, 1, null));
        assertEquals("D-3", e.invariant());
    }

    @Test
    void g4ObjectListingsDeclareTheirTypesAndCoverageCopiesThem() {
        assertEquals("G-4", assertThrows(InvariantViolationException.class, () -> TestSnapshots.step(1,
                ExtractionCapability.OBJECT_INVENTORY, LIB, null, executed(StepOutcome.COMPLETED, List.of()))).invariant());
        assertEquals("G-4", assertThrows(InvariantViolationException.class, () -> TestSnapshots.step(1,
                ExtractionCapability.LIBRARY_INVENTORY, CoverageScope.system(), ObjectTypeSelection.allTypes(),
                executed(StepOutcome.COMPLETED, List.of()))).invariant());
        CoverageRecord r = CoverageRecord.fromStep(typedStep(1, LIB, ObjectTypeSelection.of("*PGM", "*FILE"),
                executed(StepOutcome.COMPLETED, List.of())));
        assertEquals(ObjectTypeSelection.of("*FILE", "*PGM"), r.objectTypes());
        assertTrue(r.objectTypes().covers("*PGM"));
        assertFalse(r.objectTypes().covers("*DTAARA"));
        assertFalse(r.objectTypes().covers(null));
        assertTrue(ObjectTypeSelection.allTypes().covers(null));
    }

    @Test
    void typeSelectionValidation() {
        assertThrows(InvariantViolationException.class, () -> new ObjectTypeSelection(true, List.of("*PGM")));
        assertThrows(InvariantViolationException.class, () -> new ObjectTypeSelection(false, List.of()));
        assertThrows(InvariantViolationException.class, () -> ObjectTypeSelection.of("*PGM", "*PGM"));
    }

    private static CoverageRecord enumeration(StepOutcome outcome, List<StepWarning> w) {
        return CoverageRecord.fromStep(TestSnapshots.step(1, ExtractionCapability.LIBRARY_INVENTORY,
                CoverageScope.system(), executed(outcome, w)));
    }

    @Test
    void invCov2ParentIsCompleteOnlyIfEnumerationAndAllExpectedChildrenAre() {
        CoverageScope a = CoverageScope.library("TLIBA");
        CoverageScope b = CoverageScope.library("TLIBB");
        CoverageRecord enumOk = enumeration(StepOutcome.COMPLETED, List.of());
        CoverageRecord enumPartial = enumeration(StepOutcome.COMPLETED_WITH_WARNINGS, List.of(AUTH));
        CoverageRecord aOk = CoverageRecord.fromStep(step(2, a, executed(StepOutcome.COMPLETED, List.of())));
        CoverageRecord bOk = CoverageRecord.fromStep(step(3, b, executed(StepOutcome.COMPLETED, List.of())));
        CoverageRecord bPartial = CoverageRecord.fromStep(step(3, b, executed(StepOutcome.COMPLETED_WITH_WARNINGS, List.of(AUTH))));
        CoverageRecord bFailed = CoverageRecord.fromStep(step(3, b, executed(StepOutcome.FAILED, List.of())));
        Set<CoverageScope> children = Set.of(a, b);

        assertEquals(CoverageState.SCOPE_COMPLETE, CoverageRecord.aggregate(enumOk, children, List.of(aOk, bOk)).state());
        assertEquals(CoverageState.SCOPE_PARTIAL, CoverageRecord.aggregate(enumOk, children, List.of(aOk, bPartial)).state());
        assertEquals(CoverageState.SCOPE_PARTIAL, CoverageRecord.aggregate(enumOk, children, List.of(aOk, bFailed)).state());
        assertEquals(CoverageState.SCOPE_PARTIAL, CoverageRecord.aggregate(enumPartial, children, List.of(aOk, bOk)).state());
        CoverageRecord missing = CoverageRecord.aggregate(enumOk, children, List.of(aOk));
        assertEquals(CoverageState.SCOPE_PARTIAL, missing.state());
        assertEquals("AGGREGATE:enumeration=SCOPE_COMPLETE;LIBRARY:TLIBA=SCOPE_COMPLETE;LIBRARY:TLIBB=SCOPE_NOT_ATTEMPTED",
                missing.reason());
    }

    @Test
    void invCov2ChildCompleteOnlyForSomeTypesDoesNotMakeTheParentComplete() {
        CoverageScope a = CoverageScope.library("TLIBA");
        CoverageRecord pgmOnly = CoverageRecord.fromStep(typedStep(2, a, ObjectTypeSelection.of("*PGM"),
                executed(StepOutcome.COMPLETED, List.of())));
        CoverageRecord agg = CoverageRecord.aggregate(enumeration(StepOutcome.COMPLETED, List.of()), Set.of(a), List.of(pgmOnly));
        assertEquals(CoverageState.SCOPE_PARTIAL, agg.state());
        assertTrue(agg.reason().contains("COMPLETE_ONLY_FOR_SOME_TYPES"));
    }

    @Test
    void e8bAggregateEnumerationMustBeALibraryInventoryStep() {
        CoverageRecord identity = CoverageRecord.fromStep(TestSnapshots.step(1, ExtractionCapability.SYSTEM_IDENTITY,
                CoverageScope.system(), executed(StepOutcome.COMPLETED, List.of())));
        assertEquals("INV-COV-2", assertThrows(InvariantViolationException.class,
                () -> CoverageRecord.aggregate(identity, Set.of(), List.of())).invariant());
        CoverageRecord child = CoverageRecord.fromStep(step(2, LIB, executed(StepOutcome.COMPLETED, List.of())));
        assertThrows(InvariantViolationException.class, () -> CoverageRecord.aggregate(child, Set.of(), List.of()));
    }

    @Test
    void scopeValidation() {
        assertThrows(InvariantViolationException.class, () -> new CoverageScope(ScopeKind.SYSTEM, "X"));
        assertThrows(InvariantViolationException.class, () -> new CoverageScope(ScopeKind.LIBRARY, null));
    }
}
