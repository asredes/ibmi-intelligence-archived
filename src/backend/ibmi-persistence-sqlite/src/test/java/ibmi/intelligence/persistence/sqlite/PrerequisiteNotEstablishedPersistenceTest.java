package ibmi.intelligence.persistence.sqlite;

import static ibmi.intelligence.domain.TestSnapshots.ASSUMPTION;
import static ibmi.intelligence.domain.TestSnapshots.artifact;
import static ibmi.intelligence.domain.TestSnapshots.declaration;
import static ibmi.intelligence.domain.TestSnapshots.executed;
import static ibmi.intelligence.domain.TestSnapshots.profile;
import static ibmi.intelligence.domain.TestSnapshots.run;
import static ibmi.intelligence.domain.TestSnapshots.step;
import static ibmi.intelligence.persistence.sqlite.SqlFixtures.assertRejected;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.domain.C5bSnapshots;
import ibmi.intelligence.domain.TestSnapshots;
import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.common.InvariantViolationException;
import ibmi.intelligence.domain.coverage.CoverageScope;
import ibmi.intelligence.domain.extraction.ExtractionCapability;
import ibmi.intelligence.domain.extraction.NotAttemptedReason;
import ibmi.intelligence.domain.extraction.RunState;
import ibmi.intelligence.domain.extraction.StepExecution;
import ibmi.intelligence.domain.extraction.StepOutcome;
import ibmi.intelligence.domain.snapshot.ContentModel;
import ibmi.intelligence.domain.snapshot.RawArtifact;
import ibmi.intelligence.domain.snapshot.Snapshot;
import ibmi.intelligence.domain.snapshot.SnapshotBuilder;
import java.nio.file.Path;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Persistencia do motivo {@code PREREQUISITE_NOT_ESTABLISHED} con V005 (C5d-0, D-3, D-4, D-6, D-8, D-9): ida e volta en
 * I1-B3, barreira SQL de modelo e de ámbito (cada inserción cumpre os demais triggers, para que só poida fallar o
 * trigger probado), e detección na carga e en {@link IntegrityChecker} dunha base manipulada. DATOS SINTÉTICOS.
 */
class PrerequisiteNotEstablishedPersistenceTest {
    static final Instant T = Instant.parse("2026-11-27T10:00:00Z");

    @TempDir
    Path dir;

    static StepExecution.NotAttempted pne() {
        return new StepExecution.NotAttempted(NotAttemptedReason.PREREQUISITE_NOT_ESTABLISHED, null,
                "SINTÉTICO: o prerrequisito do inventario non quedou establecido");
    }

    /** Identidade e bibliotecas, TLIBA completa e TLIBB non intentada co motivo novo (mesmo fixture que no dominio). */
    static Snapshot withPrerequisite(String id, ContentModel model) {
        SnapshotBuilder b = new SnapshotBuilder(id, model);
        b.run(run("run-" + id, T, RunState.FINISHED)).profile(profile()).assumption(ASSUMPTION).evidence(declaration());
        C5bSnapshots.identityAndLibraries(b, T);
        RawArtifact a3 = artifact("{\"synthetic\":true,\"rows\":[]}");
        b.artifact(a3).step(step(3, ExtractionCapability.OBJECT_INVENTORY, CoverageScope.library("TLIBA"),
                executed(a3, StepOutcome.COMPLETED, 0L, List.of(), T.plusMillis(3))));
        b.step(step(4, ExtractionCapability.OBJECT_INVENTORY, CoverageScope.library("TLIBB"), pne()));
        b.aggregateObjectInventory(2);
        return b.build();
    }

    private SqliteDatabase saved(Snapshot s) {
        SqliteDatabase db = SqliteDatabase.create(dir.resolve("syn.db"), DataOrigin.SYNTHETIC);
        new SqliteSnapshotRepository(db).save(s);
        return db;
    }

    private static long count(Statement st, String sql) throws SQLException {
        try (ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getLong(1);
        }
    }

    /** Paso non intentado co motivo novo, coa capacidade e o ámbito indicados (biblioteca TLIBA se é LIBRARY). */
    static String pneStep(String id, int ordinal, String capability, boolean library) {
        return SqlFixtures.STEP_COLUMNS + "('" + id + "', " + ordinal + ", 'OP', '" + capability + "', "
                + (library ? "'LIBRARY', 'TLIBA'" : "'SYSTEM', NULL")
                + ", 'NOT_ATTEMPTED', 'PREREQUISITE_NOT_ESTABLISHED', NULL, 'd', NULL, NULL, NULL, NULL, NULL, NULL, "
                + "NULL, NULL, " + (capability.equals("OBJECT_INVENTORY") ? "'ALL'" : "NULL") + ")";
    }

    // D-6 (contrato 18)
    @Test
    void anI1B3SnapshotWithTheReasonRoundTripsWithTheSameHashesAfterReopening() {
        Snapshot s = withPrerequisite("snap-pne", ContentModel.I1_B3);
        Path f = dir.resolve("syn.db");
        try (SqliteDatabase db = SqliteDatabase.create(f, DataOrigin.SYNTHETIC)) {
            SqliteSnapshotRepository repo = new SqliteSnapshotRepository(db);
            repo.save(s);
            assertEquals(s, repo.load("snap-pne"));
            List<java.util.Map<String, Object>> r = repo.rows("SELECT not_attempted_reason, capability, scope_kind, "
                    + "scope_library FROM extraction_step WHERE snapshot_id = ? AND ordinal = 4", "snap-pne");
            assertEquals("PREREQUISITE_NOT_ESTABLISHED", r.get(0).get("not_attempted_reason"));
            assertEquals("TLIBB", r.get(0).get("scope_library"));
        }
        try (SqliteDatabase db = SqliteDatabase.open(f, DataOrigin.SYNTHETIC)) {
            SqliteSnapshotRepository repo = new SqliteSnapshotRepository(db);
            Snapshot back = repo.load("snap-pne");
            assertEquals(s, back);
            assertEquals(s.contentHash(), back.contentHash());
            assertEquals(s.manifestHash(), back.manifestHash());
            assertEquals(ContentModel.I1_B3, back.data().contentModel());
            assertTrue(new IntegrityChecker(repo).verify(db, "snap-pne").ok());
        }
    }

    // Contrato 19: o dominio rexeita o I1-B2 antes da persistencia; non queda ningunha fila.
    @Test
    void anI1B2SnapshotWithTheReasonNeverReachesTheDatabase() throws SQLException {
        assertThrows(InvariantViolationException.class, () -> withPrerequisite("snap-b2", ContentModel.I1_B2));
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("syn.db"), DataOrigin.SYNTHETIC);
             Statement st = db.connection().createStatement()) {
            assertEquals(0, count(st, "SELECT count(*) FROM snapshot"));
            assertEquals(0, count(st, "SELECT count(*) FROM extraction_step"));
        }
    }

    // D-3 (contrato 19, barreira SQL)
    @Test
    void theModelTriggerRejectsTheReasonInAnI1B2Snapshot() throws SQLException {
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("syn.db"), DataOrigin.SYNTHETIC);
             Statement st = db.connection().createStatement()) {
            SqlFixtures.writingSnapshotWithModel(st, "b2", "I1-B2");
            SqlFixtures.writingSnapshotWithModel(st, "b3", "I1-B3");
            // Control: a mesma fila é válida nun snapshot I1-B3.
            assertEquals(1, st.executeUpdate(pneStep("b3", 1, "OBJECT_INVENTORY", true)));
            assertRejected(st, pneStep("b2", 1, "OBJECT_INVENTORY", true), "C5D-MODEL");
            assertEquals(0, count(st, "SELECT count(*) FROM extraction_step WHERE snapshot_id = 'b2'"));
            // Os motivos existentes seguen admitidos en I1-B2.
            assertEquals(1, st.executeUpdate(pneStep("b2", 2, "OBJECT_INVENTORY", true)
                    .replace("'PREREQUISITE_NOT_ESTABLISHED'", "'PRIOR_FAILURE'")));
        }
    }

    // D-8 (contrato 20, barreira SQL)
    @Test
    void theScopeTriggerRejectsTheReasonOutsideAnObjectInventoryOfLibraryScope() throws SQLException {
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("syn.db"), DataOrigin.SYNTHETIC);
             Statement st = db.connection().createStatement()) {
            SqlFixtures.writingSnapshotWithModel(st, "b3", "I1-B3");
            assertRejected(st, pneStep("b3", 1, "SYSTEM_IDENTITY", false), "C5D-SCOPE");
            assertRejected(st, pneStep("b3", 2, "SYSTEM_PROFILE", false), "C5D-SCOPE");
            assertRejected(st, pneStep("b3", 3, "LIBRARY_INVENTORY", false), "C5D-SCOPE");
            assertRejected(st, pneStep("b3", 4, "OBJECT_INVENTORY", false), "C5D-SCOPE");
            assertEquals(0, count(st, "SELECT count(*) FROM extraction_step"));
            // Control: as mesmas filas con outro motivo cumpren os demais triggers.
            assertEquals(1, st.executeUpdate(pneStep("b3", 1, "SYSTEM_IDENTITY", false)
                    .replace("'PREREQUISITE_NOT_ESTABLISHED'", "'CAPABILITY_UNAVAILABLE'")));
            assertEquals(1, st.executeUpdate(pneStep("b3", 4, "OBJECT_INVENTORY", false)
                    .replace("'PREREQUISITE_NOT_ESTABLISHED'", "'CAPABILITY_UNAVAILABLE'")));
            assertEquals(1, st.executeUpdate(pneStep("b3", 5, "OBJECT_INVENTORY", true)));
        }
    }

    // D-4 (contrato 21)
    @Test
    void aTamperedI1B2SnapshotWithTheReasonFailsToLoadAndIsReported() throws SQLException {
        try (SqliteDatabase db = saved(TestSnapshots.standard("snap-1", "run-1", T));
             Statement st = db.connection().createStatement()) {
            assertTrue(new IntegrityChecker(new SqliteSnapshotRepository(db)).verify(db, "snap-1").ok());
            st.execute("DROP TRIGGER trg_extraction_step_insert_only_writing");
            st.execute("DROP TRIGGER trg_extraction_step_prerequisite_model");
            assertEquals(1, st.executeUpdate(pneStep("snap-1", 7, "OBJECT_INVENTORY", true)));
            PersistenceException e = assertThrows(PersistenceException.class,
                    () -> new SqliteSnapshotRepository(db).load("snap-1"));
            assertEquals("B5.4-INTEGRITY", e.rule(), e.getMessage());
            assertTrue(e.getMessage().contains("PREREQUISITE_NOT_ESTABLISHED nun snapshot I1-B2"), e.getMessage());
            IntegrityReport r = new IntegrityChecker(new SqliteSnapshotRepository(db)).verify(db, "snap-1");
            assertTrue(r.has("MODEL_COHERENCE"), r.findings().toString());
            assertFalse(r.has("CONTENT_INVARIANTS"), "non se reconstrúe o contido: " + r.findings());
        }
    }

    // D-9 (contrato 21)
    @Test
    void aTamperedI1B3SnapshotWithTheReasonOutOfScopeFailsToLoadAndIsReported() throws SQLException {
        try (SqliteDatabase db = saved(withPrerequisite("snap-pne", ContentModel.I1_B3));
             Statement st = db.connection().createStatement()) {
            assertTrue(new IntegrityChecker(new SqliteSnapshotRepository(db)).verify(db, "snap-pne").ok());
            st.execute("DROP TRIGGER trg_extraction_step_insert_only_writing");
            st.execute("DROP TRIGGER trg_extraction_step_prerequisite_scope");
            assertEquals(1, st.executeUpdate(pneStep("snap-pne", 5, "SYSTEM_PROFILE", false)));
            PersistenceException e = assertThrows(PersistenceException.class,
                    () -> new SqliteSnapshotRepository(db).load("snap-pne"));
            assertEquals("B5.4-INTEGRITY", e.rule(), e.getMessage());
            assertTrue(e.getMessage().contains("fóra dun inventario de obxectos"), e.getMessage());
            IntegrityReport r = new IntegrityChecker(new SqliteSnapshotRepository(db)).verify(db, "snap-pne");
            assertTrue(r.has("MODEL_COHERENCE"), r.findings().toString());
            assertFalse(r.has("CONTENT_INVARIANTS"), "non se reconstrúe o contido: " + r.findings());
        }
    }
}
