package ibmi.intelligence.domain.snapshot;

import static ibmi.intelligence.domain.TestSnapshots.ASSUMPTION;
import static ibmi.intelligence.domain.TestSnapshots.artifact;
import static ibmi.intelligence.domain.TestSnapshots.declaration;
import static ibmi.intelligence.domain.TestSnapshots.executed;
import static ibmi.intelligence.domain.TestSnapshots.profile;
import static ibmi.intelligence.domain.TestSnapshots.run;
import static ibmi.intelligence.domain.TestSnapshots.step;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.domain.C5bSnapshots;
import ibmi.intelligence.domain.TestSnapshots;
import ibmi.intelligence.domain.common.InvariantViolationException;
import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.coverage.CoverageBasis;
import ibmi.intelligence.domain.coverage.CoverageRecord;
import ibmi.intelligence.domain.coverage.CoverageScope;
import ibmi.intelligence.domain.coverage.CoverageState;
import ibmi.intelligence.domain.extraction.ExtractionCapability;
import ibmi.intelligence.domain.extraction.ExtractionStep;
import ibmi.intelligence.domain.extraction.NotAttemptedReason;
import ibmi.intelligence.domain.extraction.RunState;
import ibmi.intelligence.domain.extraction.StepExecution;
import ibmi.intelligence.domain.extraction.StepOutcome;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/**
 * C5d-0 (DC-2, R-3): motivo {@link NotAttemptedReason#PREREQUISITE_NOT_ESTABLISHED}. Só en I1-B3 e só nun
 * inventario de obxectos de ámbito biblioteca; I1-B2 non cambia. DATOS SINTÉTICOS.
 */
class PrerequisiteNotEstablishedTest {
    static final Instant T = CanonicalContentGoldenTest.T;
    static final String DETAIL = "SINTÉTICO: o prerrequisito do inventario non quedou establecido";

    static StepExecution.NotAttempted pne() {
        return new StepExecution.NotAttempted(NotAttemptedReason.PREREQUISITE_NOT_ESTABLISHED, null, DETAIL);
    }

    /**
     * Identidade e bibliotecas (pasos 1–2), TLIBA completa (paso 3) e TLIBB non intentada polo motivo PNE (paso 4).
     * {@code extra}, se non é nulo, engádese como paso 5.
     */
    static Snapshot snapshot(ContentModel model, ExtractionStep extra) {
        SnapshotBuilder b = new SnapshotBuilder("snap-pne", model);
        b.run(run("run-pne", T, RunState.FINISHED)).profile(profile()).assumption(ASSUMPTION).evidence(declaration());
        C5bSnapshots.identityAndLibraries(b, T);
        RawArtifact a3 = artifact("{\"synthetic\":true,\"rows\":[]}");
        b.artifact(a3).step(step(3, ExtractionCapability.OBJECT_INVENTORY, CoverageScope.library("TLIBA"),
                executed(a3, StepOutcome.COMPLETED, 0L, List.of(), T.plusMillis(3))));
        b.step(step(4, ExtractionCapability.OBJECT_INVENTORY, CoverageScope.library("TLIBB"), pne()));
        if (extra != null) {
            b.step(extra);
        }
        b.aggregateObjectInventory(2);
        return b.build();
    }

    private static void assertModelViolation(String fragment, Executable e) {
        InvariantViolationException x = assertThrows(InvariantViolationException.class, e);
        assertEquals(Require.MODEL, x.invariant(), x.getMessage());
        assertTrue(x.getMessage().contains(fragment), x.getMessage());
    }

    // 1
    @Test
    void i1b3AcceptsTheReasonInAnObjectInventoryOfLibraryScope() {
        Snapshot s = snapshot(ContentModel.I1_B3, null);
        assertEquals(ContentModel.I1_B3, s.data().contentModel());
        CoverageRecord c = s.data().coverage().stream()
                .filter(r -> r.basis() == CoverageBasis.STEP && r.stepOrdinal() == 4).findFirst().orElseThrow();
        assertEquals(CoverageState.SCOPE_NOT_ATTEMPTED, c.state());
        assertEquals("NOT_ATTEMPTED:PREREQUISITE_NOT_ESTABLISHED", c.reason());
        assertEquals(CoverageScope.library("TLIBB"), c.scope());
        // Non se trata como política nin como fallo previo.
        assertFalse(c.state() == CoverageState.SCOPE_UNAVAILABLE_BY_POLICY);
        // O agregado non pode ser completo cun fillo non intentado.
        CoverageRecord aggregate = s.data().coverage().stream()
                .filter(r -> r.basis() != CoverageBasis.STEP).findFirst().orElseThrow();
        assertFalse(aggregate.state() == CoverageState.SCOPE_COMPLETE);
    }

    // 2
    @Test
    void i1b3RejectsTheReasonInOtherOperations() {
        assertModelViolation("PREREQUISITE_NOT_ESTABLISHED", () -> snapshot(ContentModel.I1_B3,
                step(5, ExtractionCapability.SYSTEM_IDENTITY, CoverageScope.system(), pne())));
        assertModelViolation("PREREQUISITE_NOT_ESTABLISHED", () -> snapshot(ContentModel.I1_B3,
                step(5, ExtractionCapability.SYSTEM_PROFILE, CoverageScope.system(), pne())));
        assertModelViolation("PREREQUISITE_NOT_ESTABLISHED", () -> snapshot(ContentModel.I1_B3,
                step(5, ExtractionCapability.LIBRARY_INVENTORY, CoverageScope.system(), pne())));
    }

    // 3
    @Test
    void i1b3RejectsTheReasonInOtherScopes() {
        assertModelViolation("ámbito biblioteca", () -> snapshot(ContentModel.I1_B3,
                step(5, ExtractionCapability.OBJECT_INVENTORY, CoverageScope.system(), pne())));
    }

    // 4
    @Test
    void i1b2RejectsTheReason() {
        assertModelViolation("I1-B2", () -> snapshot(ContentModel.I1_B2, null));
        // Tamén no fixture histórico I1-B2 cun paso PNE engadido.
        assertModelViolation("I1-B2", () -> TestSnapshots.standardBuilder("snap-b2", "run-b2", T, ContentModel.I1_B2)
                .step(step(7, ExtractionCapability.OBJECT_INVENTORY, CoverageScope.library("TLIBA"), pne()))
                .build());
    }

    // 5
    @Test
    void existingReasonsAreUnchanged() {
        assertEquals(List.of("POLICY", "PRIOR_FAILURE", "CAPABILITY_UNAVAILABLE", "RUN_ABORTED",
                        "PREREQUISITE_NOT_ESTABLISHED"),
                java.util.Arrays.stream(NotAttemptedReason.values()).map(Enum::name).toList());
        // Os motivos existentes seguen admitidos en I1-B2 e en I1-B3 sen a restrición de ámbito de PNE.
        for (ContentModel m : List.of(ContentModel.I1_B2, ContentModel.I1_B3)) {
            for (NotAttemptedReason r : List.of(NotAttemptedReason.PRIOR_FAILURE,
                    NotAttemptedReason.CAPABILITY_UNAVAILABLE)) {
                SnapshotBuilder b = TestSnapshots.standardBuilder("snap-r", "run-r", T, m);
                b.step(step(7, ExtractionCapability.SYSTEM_PROFILE, CoverageScope.system(),
                        new StepExecution.NotAttempted(r, null, "SINTÉTICO")));
                Snapshot s = b.build();
                CoverageRecord c = s.data().coverage().stream()
                        .filter(x -> x.basis() == CoverageBasis.STEP && x.stepOrdinal() == 7).findFirst().orElseThrow();
                assertEquals(CoverageState.SCOPE_NOT_ATTEMPTED, c.state());
                assertEquals("NOT_ATTEMPTED:" + r.name(), c.reason());
            }
        }
    }

    // 6 — o golden I1-B2 compróbano tamén CanonicalContentGoldenTest e ContentModelDefaultTest (sen cambios).
    @Test
    void i1b2CanonicalFormIsUnchanged() throws Exception {
        String golden = java.nio.file.Files.readString(CanonicalContentGoldenTest.golden("domain-fixture.content.json"),
                java.nio.charset.StandardCharsets.UTF_8);
        assertEquals(golden, SnapshotCanonicalForm.contentJson(TestSnapshots.standard("snap-1", "run-1", T).data()));
        assertFalse(golden.contains("PREREQUISITE_NOT_ESTABLISHED"));
    }

    // 7
    @Test
    void i1b3CanonicalFormIncludesTheReasonDeterministically() {
        String a = SnapshotCanonicalForm.contentJson(snapshot(ContentModel.I1_B3, null).data());
        String b = SnapshotCanonicalForm.contentJson(snapshot(ContentModel.I1_B3, null).data());
        assertEquals(a, b);
        assertTrue(a.contains("\"PREREQUISITE_NOT_ESTABLISHED\""), a);
        assertTrue(a.contains("NOT_ATTEMPTED:PREREQUISITE_NOT_ESTABLISHED"), a);
        assertEquals(SnapshotCanonicalForm.contentHash(snapshot(ContentModel.I1_B3, null).data()),
                SnapshotCanonicalForm.contentHash(snapshot(ContentModel.I1_B3, null).data()));
    }
}
