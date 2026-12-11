package ibmi.intelligence.domain.query;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.domain.TestSnapshots;
import ibmi.intelligence.domain.common.InvariantViolationException;
import ibmi.intelligence.domain.coverage.CoverageScope;
import ibmi.intelligence.domain.coverage.CoverageState;
import ibmi.intelligence.domain.coverage.ObjectTypeSelection;
import ibmi.intelligence.domain.extraction.ExtractionCapability;
import ibmi.intelligence.domain.extraction.RunState;
import ibmi.intelligence.domain.extraction.StepOutcome;
import ibmi.intelligence.domain.object.ObjectIncarnation;
import ibmi.intelligence.domain.snapshot.RawArtifact;
import ibmi.intelligence.domain.snapshot.SnapshotBuilder;
import ibmi.intelligence.domain.snapshot.SnapshotData;
import ibmi.intelligence.domain.system.IdentifierType;
import ibmi.intelligence.domain.system.ObservedSystemIdentity;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/** INV-COV-5, G-4, PD-5 e PD-10: non se conclúe a ausencia se a cobertura do ámbito non a sustenta. */
class InventoryQueryTest {
    private static final Instant T = Instant.parse("2026-11-27T10:00:00Z");
    private static final SnapshotData DATA = TestSnapshots.standard("snap-1", "run-1", T).data();
    private final InventoryQuery q = new InventoryQuery(DATA);

    /** Snapshot cuxa única listaxe de TLIBA pide os tipos indicados e non devolve filas. */
    private static InventoryQuery onlyListing(ObjectTypeSelection types, StepOutcome outcome) {
        SnapshotBuilder b = new SnapshotBuilder("s-types");
        RawArtifact a1 = TestSnapshots.artifact("{\"synthetic\":true,\"types\":\"" + types.key() + "\",\"rows\":[]}");
        b.run(TestSnapshots.run("r-types", T, RunState.FINISHED)).profile(TestSnapshots.profile())
                .assumption(TestSnapshots.ASSUMPTION).evidence(TestSnapshots.declaration())
                .observedIdentity(new ObservedSystemIdentity(List.of(TestSnapshots.observedId(IdentifierType.ID_SYS, "TSTSYS"),
                        TestSnapshots.observedId(IdentifierType.ID_SER, "TSER0001"))))
                .artifact(a1).step(TestSnapshots.step(1, ExtractionCapability.OBJECT_INVENTORY,
                        CoverageScope.library("TLIBA"), types, TestSnapshots.executed(a1, outcome, 0L, List.of(), T)));
        return new InventoryQuery(b.build().data());
    }

    @Test
    void librariesAndObjectsAreListed() {
        assertEquals(List.of("TLIBA", "TLIBB"), q.libraries().stream().map(o -> o.key().name()).toList());
        assertEquals(List.of("PGM001", "FILE01"), q.objectsIn("TLIBA").stream().map(o -> o.key().name()).toList());
        assertEquals(List.of("PGM002"), q.objectsIn("TLIBB").stream().map(o -> o.key().name()).toList());
    }

    @Test
    void presentObjectIsFound() {
        InventoryAnswer a = q.findObject("TLIBA", "PGM001", "*PGM");
        assertEquals(AbsenceAnswer.PRESENT, a.answer());
        assertEquals("FOUND", a.reason());
    }

    @Test
    void absenceIsAffirmedOnlyWithCompleteCoverageOfAllTypes() {
        InventoryAnswer a = q.findObject("TLIBA", "PGMQ", "*PGM");
        assertEquals(AbsenceAnswer.ABSENT, a.answer());
        assertEquals(CoverageState.SCOPE_COMPLETE, a.coverage().get(0).state());
        assertEquals(AbsenceAnswer.ABSENT, q.findObject("TLIBA", "PGMQ", null).answer());
    }

    @Test
    void absenceIsUnknownWithPartialCoverage() {
        InventoryAnswer a = q.findObject("TLIBB", "PGMQ", "*PGM");
        assertEquals(AbsenceAnswer.UNKNOWN, a.answer());
        assertEquals("SCOPE_NOT_COMPLETE", a.reason());
        assertEquals(CoverageState.SCOPE_PARTIAL, a.coverage().get(0).state());
    }

    @Test
    void absenceIsUnknownWhenExcludedByPolicy() {
        InventoryAnswer a = q.findObject("TLIBX", "PGMQ", null);
        assertEquals(AbsenceAnswer.UNKNOWN, a.answer());
        assertEquals(CoverageState.SCOPE_UNAVAILABLE_BY_POLICY, a.coverage().get(0).state());
    }

    @Test
    void absenceIsUnknownWithoutAnyCoverage() {
        InventoryAnswer a = q.findObject("NOTPLANNED", "X", null);
        assertEquals(AbsenceAnswer.UNKNOWN, a.answer());
        assertEquals("NO_COVERAGE_FOR_SCOPE", a.reason());
    }

    @Test
    void e7bPgmOnlyListingCannotAffirmAbsenceOfAFile() {
        InventoryQuery pgmOnly = onlyListing(ObjectTypeSelection.of("*PGM"), StepOutcome.COMPLETED);
        InventoryAnswer file = pgmOnly.findObject("TLIBA", "FILE01", "*FILE");
        assertEquals(AbsenceAnswer.UNKNOWN, file.answer());
        assertEquals("TYPES_NOT_COVERED", file.reason());
        assertEquals(AbsenceAnswer.ABSENT, pgmOnly.findObject("TLIBA", "PGMQ", "*PGM").answer());
        // Sen tipo ("calquera tipo") só o cobre unha listaxe de todos os tipos.
        assertEquals("TYPES_NOT_COVERED", pgmOnly.findObject("TLIBA", "PGMQ", null).reason());
    }

    @Test
    void multiTypeListingCoversOnlyItsTypes() {
        InventoryQuery multi = onlyListing(ObjectTypeSelection.of("*PGM", "*SRVPGM"), StepOutcome.COMPLETED);
        assertEquals(AbsenceAnswer.ABSENT, multi.findObject("TLIBA", "X", "*PGM").answer());
        assertEquals(AbsenceAnswer.ABSENT, multi.findObject("TLIBA", "X", "*SRVPGM").answer());
        assertEquals(AbsenceAnswer.UNKNOWN, multi.findObject("TLIBA", "X", "*FILE").answer());
        assertEquals(AbsenceAnswer.UNKNOWN, multi.findObject("TLIBA", "X", null).answer());
        InventoryQuery failed = onlyListing(ObjectTypeSelection.of("*PGM"), StepOutcome.FAILED);
        assertEquals("SCOPE_NOT_COMPLETE", failed.findObject("TLIBA", "X", "*PGM").reason());
    }

    @Test
    void e12NonValidatedNamesNeverProduceAbsent() {
        InventoryAnswer lower = q.findObject("TLIBA", "pgm001", "*PGM");
        assertEquals(AbsenceAnswer.UNKNOWN, lower.answer());
        assertEquals("NAME_NOT_VALIDATED", lower.reason());
        assertEquals("NAME_NOT_VALIDATED", q.findObject("TLIBA", "NOMEMOITOLONGO", "*PGM").reason());
        assertEquals("NAME_NOT_VALIDATED", q.findObject("tliba", "PGMQ", "*PGM").reason());
        assertEquals("NAME_NOT_VALIDATED", q.findObject("TLIBA", "PGMQ", "PGM").reason());
        assertEquals("NAME_NOT_VALIDATED", q.findLibrary("tlibz").reason());
        // Unha coincidencia literal segue sendo PRESENT.
        assertEquals(AbsenceAnswer.PRESENT, q.findObject("TLIBA", "PGM001", "*PGM").answer());
    }

    @Test
    void nameRuleIsConservative() {
        assertTrue(IbmiNameRule.validName("PGM001"));
        assertTrue(IbmiNameRule.validName("$A#B@C_1"));
        assertFalse(IbmiNameRule.validName("pgm001"));
        assertFalse(IbmiNameRule.validName("1PGM"));
        assertFalse(IbmiNameRule.validName("ABCDEFGHIJK"));
        assertFalse(IbmiNameRule.validName("A.B"));
        assertFalse(IbmiNameRule.validName("\"Quoted\""));
        assertTrue(IbmiNameRule.validType("*PGM"));
        assertFalse(IbmiNameRule.validType("PGM"));
        assertFalse(IbmiNameRule.validType("*pgm"));
    }

    @Test
    void e13RetryAfterFailureStaysUnknown() {
        // PD-5: un intento fallido e un reintento completo sobre o mesmo ámbito → UNKNOWN.
        SnapshotBuilder b = TestSnapshots.standardBuilder("s13", "r13", T);
        RawArtifact a = TestSnapshots.artifact("{\"synthetic\":true,\"err\":\"conexion\"}");
        b.artifact(a).step(TestSnapshots.step(7, ExtractionCapability.OBJECT_INVENTORY, CoverageScope.library("TLIBA"),
                TestSnapshots.executed(a, StepOutcome.FAILED, null, List.of(), T)));
        InventoryAnswer r = new InventoryQuery(b.build().data()).findObject("TLIBA", "PGMQ", "*PGM");
        assertEquals(AbsenceAnswer.UNKNOWN, r.answer());
        assertEquals("SCOPE_NOT_COMPLETE", r.reason());
    }

    @Test
    void libraryAbsenceUsesTheSystemEnumeration() {
        assertEquals(AbsenceAnswer.PRESENT, q.findLibrary("TLIBA").answer());
        assertEquals(AbsenceAnswer.ABSENT, q.findLibrary("TLIBZ").answer());
    }

    @Test
    void partialAuthorizationLeavesIncarnationUnknown() {
        assertEquals(ObjectIncarnation.Unknown.class, q.objectsIn("TLIBB").get(0).incarnation().getClass());
    }

    @Test
    void parentAggregateIsPartialBecauseOneChildIsPartial() {
        assertEquals(CoverageState.SCOPE_PARTIAL, DATA.coverage().stream()
                .filter(c -> c.scope().equals(CoverageScope.system())
                        && c.capability() == ExtractionCapability.OBJECT_INVENTORY)
                .findFirst().orElseThrow().state());
    }

    @Test
    void answerTypeEnforcesTheRule() {
        assertThrows(InvariantViolationException.class, () -> new InventoryAnswer(AbsenceAnswer.ABSENT, List.of(),
                q.coverage(CoverageScope.library("TLIBB"), ExtractionCapability.OBJECT_INVENTORY), "x"));
        assertThrows(InvariantViolationException.class,
                () -> new InventoryAnswer(AbsenceAnswer.ABSENT, List.of(), List.of(), "x"));
    }
}
