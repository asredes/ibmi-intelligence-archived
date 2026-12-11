package ibmi.intelligence.persistence.sqlite;

import static ibmi.intelligence.persistence.sqlite.SqlFixtures.assertRejected;
import static ibmi.intelligence.persistence.sqlite.SqlFixtures.executedDeliveryStep;
import static ibmi.intelligence.persistence.sqlite.SqlFixtures.interruption;
import static ibmi.intelligence.persistence.sqlite.SqlFixtures.writingSnapshotWithModel;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.domain.C5bSnapshots;
import ibmi.intelligence.domain.TestSnapshots;
import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.common.InvariantViolationException;
import ibmi.intelligence.domain.extraction.InterruptionCause;
import ibmi.intelligence.domain.extraction.RunInterruption;
import ibmi.intelligence.domain.snapshot.Snapshot;
import java.nio.file.Path;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Integridade e rexeitamentos de I1-B3 (C5c): manipulacións detectadas por {@code IntegrityChecker} e {@code load},
 * segunda barreira estrutural en SQL (C5C-8) e regras semánticas que só valida o dominio (execución ABORTED).
 * As manipulacións retiran triggers só neste test, para simular unha base de datos alterada. DATOS SINTÉTICOS.
 */
class I1B3IntegrityTest {
    static final Instant T = Instant.parse("2026-11-27T10:00:00Z");

    @TempDir
    Path dir;

    private SqliteDatabase saved(Snapshot... snapshots) {
        SqliteDatabase db = SqliteDatabase.create(dir.resolve("syn.db"), DataOrigin.SYNTHETIC);
        SqliteSnapshotRepository repo = new SqliteSnapshotRepository(db);
        for (Snapshot s : snapshots) {
            repo.save(s);
        }
        return db;
    }

    private static IntegrityReport verify(SqliteDatabase db, String id) {
        return new IntegrityChecker(new SqliteSnapshotRepository(db)).verify(db, id);
    }

    private static Snapshot interrupted() {
        return C5bSnapshots.interrupted("snap-i", "run-i", T);
    }

    // --- Manipulacións detectadas ----------------------------------------------------------------------------------

    @Test
    void anAlteredInterruptionArtifactIsDetected() throws SQLException {
        try (SqliteDatabase db = saved(interrupted()); Statement st = db.connection().createStatement()) {
            String hash = interrupted().data().interruption().artifactHash().toString();
            st.execute("DROP TRIGGER trg_raw_artifact_no_update");
            int n = st.executeUpdate("UPDATE raw_artifact SET bytes = CAST(replace(CAST(bytes AS TEXT), 'PGM009', 'PGM00X') "
                    + "AS BLOB) WHERE snapshot_id = 'snap-i' AND hash = '" + hash + "'");
            assertEquals(1, n);
            IntegrityReport r = verify(db, "snap-i");
            assertTrue(r.has("ARTIFACT_HASH"), r.findings().toString());
            assertThrows(InvariantViolationException.class, () -> new SqliteSnapshotRepository(db).load("snap-i"));
        }
    }

    @Test
    void aWrongArtifactSizeIsRejectedBySqlite() throws SQLException {
        try (SqliteDatabase db = saved(interrupted()); Statement st = db.connection().createStatement()) {
            st.execute("DROP TRIGGER trg_raw_artifact_no_update");
            assertRejected(st, "UPDATE raw_artifact SET size = size + 1 WHERE snapshot_id = 'snap-i'", "CHECK constraint failed");
            assertTrue(verify(db, "snap-i").ok());
        }
    }

    @Test
    void aMissingInterruptionArtifactIsDetected() throws SQLException {
        try (SqliteDatabase db = saved(interrupted()); Statement st = db.connection().createStatement()) {
            String hash = interrupted().data().interruption().artifactHash().toString();
            st.execute("PRAGMA foreign_keys = OFF");
            st.execute("DROP TRIGGER trg_raw_artifact_no_delete");
            assertEquals(1, st.executeUpdate("DELETE FROM raw_artifact WHERE snapshot_id = 'snap-i' AND hash = '" + hash + "'"));
            st.execute("PRAGMA foreign_keys = ON");
            IntegrityReport r = verify(db, "snap-i");
            assertTrue(r.has("ARTIFACT_REFERENCE") && r.findings().toString().contains("run_interruption"),
                    r.findings().toString());
            assertTrue(r.has("SQLITE_INTEGRITY"), "clave foránea rota: " + r.findings());
            InvariantViolationException e = assertThrows(InvariantViolationException.class,
                    () -> new SqliteSnapshotRepository(db).load("snap-i"));
            assertEquals(RunInterruption.RULE, e.invariant(), e.getMessage());
        }
    }

    @Test
    void anI1B2SnapshotWithI1B3RowsIsRejectedWithoutReinterpretingIt() throws SQLException {
        try (SqliteDatabase db = saved(TestSnapshots.standard("snap-1", "run-1", T));
             Statement st = db.connection().createStatement()) {
            st.execute("DROP TRIGGER trg_extraction_step_no_update");
            assertTrue(st.executeUpdate("UPDATE extraction_step SET delivery_report = 'SENT' "
                    + "WHERE snapshot_id = 'snap-1' AND execution_kind = 'EXECUTED'") > 0);
            PersistenceException e = assertThrows(PersistenceException.class,
                    () -> new SqliteSnapshotRepository(db).load("snap-1"));
            assertEquals("B5.4-INTEGRITY", e.rule(), e.getMessage());
            IntegrityReport r = verify(db, "snap-1");
            assertTrue(r.has("MODEL_COHERENCE"), r.findings().toString());
            assertFalse(r.has("CONTENT_INVARIANTS"), "non se reconstrúe o contido: " + r.findings());
        }
    }

    @Test
    void anI1B2SnapshotWithAnInterruptionRowIsRejected() throws SQLException {
        try (SqliteDatabase db = saved(TestSnapshots.standard("snap-1", "run-1", T));
             Statement st = db.connection().createStatement()) {
            st.execute("DROP TRIGGER trg_run_interruption_insert_only_writing");
            st.execute("DROP TRIGGER trg_run_interruption_model");
            st.executeUpdate(interruption("snap-1", "PROVIDER_FAILURE", "UNDETERMINED", null, null, null));
            assertEquals("B5.4-INTEGRITY", assertThrows(PersistenceException.class,
                    () -> new SqliteSnapshotRepository(db).load("snap-1")).rule());
            assertTrue(verify(db, "snap-1").has("MODEL_COHERENCE"));
        }
    }

    @Test
    void anI1B3SnapshotWithoutTheDeliveryOfAnExecutedStepIsRejected() throws SQLException {
        try (SqliteDatabase db = saved(interrupted()); Statement st = db.connection().createStatement()) {
            st.execute("DROP TRIGGER trg_extraction_step_no_update");
            assertEquals(1, st.executeUpdate("UPDATE extraction_step SET delivery_report = NULL "
                    + "WHERE snapshot_id = 'snap-i' AND ordinal = 1"));
            assertEquals("B5.4-INTEGRITY", assertThrows(PersistenceException.class,
                    () -> new SqliteSnapshotRepository(db).load("snap-i")).rule());
            assertTrue(verify(db, "snap-i").has("MODEL_COHERENCE"));
        }
    }

    @Test
    void anInterruptionInARunThatIsNotAbortedIsRejectedByTheDomainNotBySql() throws SQLException {
        Snapshot s = C5bSnapshots.withoutResponse("snap-pf", "run-pf", T, InterruptionCause.PROVIDER_FAILURE);
        try (SqliteDatabase db = saved(s); Statement st = db.connection().createStatement()) {
            st.execute("DROP TRIGGER trg_extraction_run_no_update");
            // Ningún trigger repite a regra ABORTED (C5C-8): SQLite acepta o cambio.
            assertEquals(1, st.executeUpdate("UPDATE extraction_run SET state = 'FINISHED' WHERE snapshot_id = 'snap-pf'"));
            InvariantViolationException e = assertThrows(InvariantViolationException.class,
                    () -> new SqliteSnapshotRepository(db).load("snap-pf"));
            assertEquals(RunInterruption.RULE, e.invariant(), e.getMessage());
            assertTrue(e.getMessage().contains("ABORTED"), e.getMessage());
            assertTrue(verify(db, "snap-pf").has("CONTENT_INVARIANTS"));
        }
    }

    // --- Segunda barreira estrutural en SQL (C5C-8) ----------------------------------------------------------------

    @Test
    void theDeliveryOfAStepMustMatchTheModel() throws SQLException {
        try (SqliteDatabase db = saved(); Statement st = db.connection().createStatement()) {
            writingSnapshotWithModel(st, "b2", "I1-B2");
            writingSnapshotWithModel(st, "b3", "I1-B3");
            assertRejected(st, executedDeliveryStep("b2", 1, "SENT", "SELECT", null, "COMPLETED", "sha256:a"), "C5C-MODEL");
            assertRejected(st, executedDeliveryStep("b3", 1, null, "SELECT", null, "COMPLETED", "sha256:a"), "C5C-MODEL");
            st.executeUpdate(executedDeliveryStep("b2", 1, null, "SELECT", null, "COMPLETED", "sha256:a"));
            st.executeUpdate(executedDeliveryStep("b3", 1, "SENT", "SELECT", null, "COMPLETED", "sha256:a"));
        }
    }

    @Test
    void aNonSentStepHasNoSentTextNoResultAndNoWarnings() throws SQLException {
        try (SqliteDatabase db = saved(); Statement st = db.connection().createStatement()) {
            writingSnapshotWithModel(st, "b3", "I1-B3");
            assertRejected(st, executedDeliveryStep("b3", 1, "NOT_SENT", "SELECT", "SELECT", "FAILED", "sha256:e"),
                    "CHECK constraint failed");
            assertRejected(st, executedDeliveryStep("b3", 1, "UNDETERMINED", null, "SELECT", "COMPLETED", "sha256:a"),
                    "CHECK constraint failed");
            assertRejected(st, executedDeliveryStep("b3", 1, "UNDETERMINED", null, null, "FAILED", "sha256:a"),
                    "CHECK constraint failed");
            st.executeUpdate(executedDeliveryStep("b3", 1, "UNDETERMINED", null, "SELECT", "FAILED", "sha256:a"));
            assertRejected(st, "INSERT INTO step_warning (snapshot_id, step_ordinal, ordinal, code_kind, code, message, "
                    + "authorization_related, classification_rule) VALUES ('b3', 1, 0, 'TOOL', 'W', 'm', 0, 'R')",
                    "C5B-DELIVERY");
        }
    }

    @Test
    void aNotSentStepOrInterruptionCannotHaveReceivedBytes() throws SQLException {
        try (SqliteDatabase db = saved(); Statement st = db.connection().createStatement()) {
            writingSnapshotWithModel(st, "b3", "I1-B3");
            assertRejected(st, executedDeliveryStep("b3", 1, "NOT_SENT", null, "SELECT", "FAILED", "sha256:a"), "C2-D14");
            st.executeUpdate(executedDeliveryStep("b3", 1, "NOT_SENT", null, "SELECT", "FAILED", "sha256:e"));
            assertRejected(st, interruption("b3", "UNREPRESENTABLE_RESPONSE", "NOT_SENT", null, "SELECT", "sha256:a"),
                    "C2-D14");
            st.executeUpdate(interruption("b3", "UNREPRESENTABLE_RESPONSE", "NOT_SENT", null, "SELECT", "sha256:e"));
            writingSnapshotWithModel(st, "b3-none", "I1-B3");
            st.executeUpdate(interruption("b3-none", "UNREPRESENTABLE_RESPONSE", "NOT_SENT", null, "SELECT", null));
        }
    }

    @Test
    void onlyAnI1B3SnapshotHasAnInterruptionAndAtMostOne() throws SQLException {
        try (SqliteDatabase db = saved(); Statement st = db.connection().createStatement()) {
            writingSnapshotWithModel(st, "b2", "I1-B2");
            writingSnapshotWithModel(st, "b3", "I1-B3");
            assertRejected(st, interruption("b2", "PROVIDER_FAILURE", "UNDETERMINED", null, null, null), "C5C-MODEL");
            st.executeUpdate(interruption("b3", "PROVIDER_FAILURE", "UNDETERMINED", null, null, null));
            assertRejected(st, interruption("b3", "PROVIDER_CANNOT_SERVE", "UNDETERMINED", null, null, null), "G-1");
        }
    }

    @Test
    void anInterruptionWithoutResponseHasNoTextsNoArtifactAndNoAssumptions() throws SQLException {
        try (SqliteDatabase db = saved(); Statement st = db.connection().createStatement()) {
            writingSnapshotWithModel(st, "p", "I1-B3");
            assertRejected(st, interruption("p", "PROVIDER_FAILURE", "UNDETERMINED", null, "SELECT", null),
                    "CHECK constraint failed");
            assertRejected(st, interruption("p", "PROVIDER_FAILURE", "UNDETERMINED", null, null, "sha256:e"),
                    "CHECK constraint failed");
            assertRejected(st, interruption("p", "PROVIDER_FAILURE", "NOT_SENT", null, null, null),
                    "CHECK constraint failed");
            st.executeUpdate(interruption("p", "PROVIDER_FAILURE", "UNDETERMINED", null, null, null));
            assertRejected(st, "INSERT INTO interruption_assumption (snapshot_id, assumption_id) VALUES ('p', 'PV-T')",
                    "C5B-INTERRUPTION");
            writingSnapshotWithModel(st, "u", "I1-B3");
            st.executeUpdate(interruption("u", "UNREPRESENTABLE_RESPONSE", "SENT", "SELECT", null, "sha256:a"));
            st.executeUpdate("INSERT INTO interruption_assumption (snapshot_id, assumption_id) VALUES ('u', 'PV-T')");
        }
    }

    @Test
    void theObjectTypesOfAnInterruptionFollowG4() throws SQLException {
        try (SqliteDatabase db = saved(); Statement st = db.connection().createStatement()) {
            writingSnapshotWithModel(st, "u", "I1-B3");
            st.executeUpdate(interruption("u", "UNREPRESENTABLE_RESPONSE", "SENT", "SELECT", null, null));
            // A interrupción é de identidade (sen selección de tipos): non enumera tipos.
            assertRejected(st, "INSERT INTO interruption_object_type (snapshot_id, object_type) VALUES ('u', '*PGM')", "G-4");
            writingSnapshotWithModel(st, "o", "I1-B3");
            assertRejected(st, "INSERT INTO run_interruption (snapshot_id, after_ordinal, operation, capability, scope_kind, "
                    + "scope_library, cause, delivery_report, detail) VALUES ('o', 0, 'OP', 'OBJECT_INVENTORY', 'LIBRARY', "
                    + "'TLIBA', 'PROVIDER_FAILURE', 'UNDETERMINED', 'd')", "G-4");
            st.executeUpdate("INSERT INTO run_interruption (snapshot_id, after_ordinal, operation, capability, scope_kind, "
                    + "scope_library, object_type_selection, cause, delivery_report, detail) VALUES ('o', 0, 'OP', "
                    + "'OBJECT_INVENTORY', 'LIBRARY', 'TLIBA', 'LIST', 'PROVIDER_FAILURE', 'UNDETERMINED', 'd')");
            st.executeUpdate("INSERT INTO interruption_object_type (snapshot_id, object_type) VALUES ('o', '*PGM')");
        }
    }

    @Test
    void theRowsOfAFinalizedInterruptionAreImmutable() throws SQLException {
        try (SqliteDatabase db = saved(interrupted()); Statement st = db.connection().createStatement()) {
            assertRejected(st, "UPDATE run_interruption SET detail = 'outro' WHERE snapshot_id = 'snap-i'", "B5.4");
            assertRejected(st, "DELETE FROM interruption_assumption WHERE snapshot_id = 'snap-i'", "B5.4");
            assertRejected(st, "UPDATE interruption_parameter SET value = 'X' WHERE snapshot_id = 'snap-i'", "B5.4");
            assertRejected(st, "INSERT INTO interruption_object_type (snapshot_id, object_type) VALUES ('snap-i', '*PGM')",
                    "B5.4", "G-4");
            assertTrue(verify(db, "snap-i").ok());
        }
    }
}
