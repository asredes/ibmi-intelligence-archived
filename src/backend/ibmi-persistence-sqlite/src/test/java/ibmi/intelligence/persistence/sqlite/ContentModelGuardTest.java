package ibmi.intelligence.persistence.sqlite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.domain.C5bSnapshots;
import ibmi.intelligence.domain.TestSnapshots;
import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.snapshot.ContentModel;
import ibmi.intelligence.domain.snapshot.Snapshot;
import java.nio.file.Path;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * I-PERS-MODEL (C5b, ampliada en C5c): {@code save} só garda un modelo de contido que o esquema realmente aplicado
 * admite, coa etiqueta do propio snapshot, e rexeita o resto antes de abrir a transacción. Con V004 escríbense I1-B2
 * e I1-B3. Un esquema que non se pode verificar (V004 sen aplicar, migración descoñecida, checksum alterado ou
 * migración ausente) non se toma por ningunha versión válida e non admite ningunha escritura. Datos SINTÉTICOS.
 */
class ContentModelGuardTest {
    static final Instant T = Instant.parse("2026-11-27T10:00:00Z");

    @TempDir
    Path dir;

    private static long count(SqliteDatabase db, String table) throws SQLException {
        try (Statement st = db.connection().createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + table)) {
            rs.next();
            return rs.getLong(1);
        }
    }

    static void assertNothingStored(SqliteDatabase db) throws SQLException {
        for (String table : List.of("snapshot", "extraction_run", "extraction_step", "raw_artifact", "diagnostic",
                "run_interruption", "interruption_parameter", "interruption_assumption", "interruption_object_type")) {
            assertEquals(0, count(db, table), "non debe quedar ningunha fila en " + table);
        }
        assertTrue(db.connection().getAutoCommit(), "a conexión segue fóra de calquera transacción");
    }

    private static PersistenceException rejected(SqliteDatabase db, Snapshot s) {
        PersistenceException e = assertThrows(PersistenceException.class, () -> new SqliteSnapshotRepository(db).save(s));
        // MODEL (a garda de Java, antes da transacción), non SQLITE (que sería un trigger dentro da transacción).
        assertEquals("MODEL", e.rule(), e.getMessage());
        return e;
    }

    private static List<Snapshot> i1b3Snapshots() {
        return List.of(
                TestSnapshots.standardBuilder("snap-b3", "run-b3", T, ContentModel.I1_B3).build(),
                C5bSnapshots.delivery("snap-d", "run-d", T),
                C5bSnapshots.interrupted("snap-i", "run-i", T),
                C5bSnapshots.notPreserved("snap-n", "run-n", T));
    }

    @Test
    void withoutAVerifiedV004AnI1B3SnapshotIsRejectedBeforeTheTransactionAndLeavesNoRows() throws SQLException {
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("syn.db"), DataOrigin.SYNTHETIC)) {
            try (Statement st = db.connection().createStatement()) {
                // Manipulación só de proba: o rexistro de V004 desaparece (esquema que non se pode verificar).
                st.executeUpdate("DROP TRIGGER trg_schema_migration_no_delete");
                st.executeUpdate("DELETE FROM schema_migration WHERE version = 4");
            }
            for (Snapshot s : i1b3Snapshots()) {
                PersistenceException e = rejected(db, s);
                assertTrue(e.getMessage().contains("migración non aplicada: V004__i1_b3_persistence.sql"), e.getMessage());
                assertNothingStored(db);
                assertFalse(new SqliteSnapshotRepository(db).exists(s.snapshotId()));
            }
            // Tampouco I1-B2: sen versión verificada non hai ningún modelo escribible.
            rejected(db, TestSnapshots.standard("snap-1", "run-1", T));
            assertNothingStored(db);
        }
    }

    @Test
    void withV004AnI1B3SnapshotIsSavedWithTheLabelOfItsOwnModel() throws SQLException {
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("syn.db"), DataOrigin.SYNTHETIC)) {
            SqliteSnapshotRepository repo = new SqliteSnapshotRepository(db);
            for (Snapshot s : i1b3Snapshots()) {
                repo.save(s);
                assertEquals("I1-B3", repo.contentModel(s.snapshotId()).orElseThrow());
                assertEquals(s, repo.load(s.snapshotId()));
            }
        }
    }

    @Test
    void anI1B2SnapshotIsStillSavedWithTheLabelOfItsOwnModel() throws SQLException {
        Snapshot s = TestSnapshots.standard("snap-1", "run-1", T);
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("syn.db"), DataOrigin.SYNTHETIC)) {
            SqliteSnapshotRepository repo = new SqliteSnapshotRepository(db);
            repo.save(s);
            assertEquals(s.data().contentModel().id(), repo.contentModel("snap-1").orElseThrow());
            assertEquals(ContentModel.I1_B2, s.data().contentModel());
            assertEquals(s.contentHash(), repo.load("snap-1").contentHash());
        }
    }

    @Test
    void theV004TriggerStaysAsASecondBarrier() throws SQLException {
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("syn.db"), DataOrigin.SYNTHETIC);
             Statement st = db.connection().createStatement()) {
            for (String model : List.of("I1-B1", "I1-B9")) {
                SqlFixtures.assertRejected(st,
                        "INSERT INTO snapshot (snapshot_id, state, data_origin, content_model, content_hash, manifest_hash, "
                                + "manifest_json, canon_rule, manifest_rule, identity_status, has_system_profile) "
                                + "VALUES ('x', 'WRITING', 'SYNTHETIC', '" + model + "', 'h', 'h', '{}', 'c', 'm', 'MATCH', 0)",
                        "B5.4/D-5", "CHECK constraint failed");
            }
            assertNothingStored(db);
        }
    }

    @Test
    void anUnknownMigrationIsNotAValidSchemaVersion() throws SQLException {
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("syn.db"), DataOrigin.SYNTHETIC)) {
            try (Statement st = db.connection().createStatement()) {
                st.executeUpdate("INSERT INTO schema_migration VALUES (6, 'V006__future.sql', 'sha256:x', 'now')");
            }
            PersistenceException e = rejected(db, TestSnapshots.standard("snap-1", "run-1", T));
            assertTrue(e.getMessage().contains("migración descoñecida"), e.getMessage());
            rejected(db, C5bSnapshots.interrupted("snap-i", "run-i", T));
            assertNothingStored(db);
        }
    }

    @Test
    void aMigrationWithAnotherChecksumIsNotAValidSchemaVersion() throws SQLException {
        for (int version : List.of(3, 4)) {
            try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("syn-" + version + ".db"), DataOrigin.SYNTHETIC)) {
                try (Statement st = db.connection().createStatement()) {
                    // Manipulación só de proba: retírase a protección para simular un rexistro alterado.
                    st.executeUpdate("DROP TRIGGER trg_schema_migration_no_update");
                    st.executeUpdate("UPDATE schema_migration SET checksum = 'sha256:alterado' WHERE version = " + version);
                }
                PersistenceException e = rejected(db, TestSnapshots.standard("snap-1", "run-1", T));
                assertTrue(e.getMessage().contains("checksum distinto"), e.getMessage());
                assertNothingStored(db);
            }
        }
    }

    @Test
    void aMissingMigrationIsNotAValidSchemaVersion() throws SQLException {
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("syn.db"), DataOrigin.SYNTHETIC)) {
            try (Statement st = db.connection().createStatement()) {
                // Manipulación só de proba: un esquema parcial, sen o rexistro de V003.
                st.executeUpdate("DROP TRIGGER trg_schema_migration_no_delete");
                st.executeUpdate("DELETE FROM schema_migration WHERE version = 3");
            }
            PersistenceException e = rejected(db, TestSnapshots.standard("snap-1", "run-1", T));
            assertTrue(e.getMessage().contains("migración non aplicada"), e.getMessage());
            assertNothingStored(db);
        }
    }

    @Test
    void writableModelsPerSchemaVersion() {
        assertEquals(java.util.Map.of(3, java.util.Set.of("I1-B2"), 4, java.util.Set.of("I1-B2", "I1-B3"),
                        5, java.util.Set.of("I1-B2", "I1-B3")),
                SqliteSnapshotRepository.WRITABLE_MODELS);
        assertEquals(5, MigrationRunner.MIGRATIONS.size());
        assertEquals(java.util.Set.of(ContentModel.I1_B2, ContentModel.I1_B3), SqliteSnapshotRepository.LOADABLE_MODELS);
    }
}
