package ibmi.intelligence.persistence.sqlite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.domain.TestSnapshots;
import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.snapshot.Snapshot;
import java.nio.file.Path;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** D-5: orixe inmutable, bases de datos separadas e prohibición de mesturar orixes. */
class DataOriginSeparationTest {
    @TempDir
    Path dir;

    @Test
    void openingWithAnotherOriginIsRejected() {
        Path f = dir.resolve("syn.db");
        SqliteDatabase.create(f, DataOrigin.SYNTHETIC).close();
        PersistenceException e = assertThrows(PersistenceException.class, () -> SqliteDatabase.open(f, DataOrigin.REAL));
        assertEquals("D-5", e.rule());
    }

    @Test
    void anExistingFileIsNeverReusedOnCreate() {
        Path f = dir.resolve("syn.db");
        SqliteDatabase.create(f, DataOrigin.SYNTHETIC).close();
        assertThrows(PersistenceException.class, () -> SqliteDatabase.create(f, DataOrigin.REAL));
    }

    @Test
    void syntheticSnapshotCannotBeSavedInARealDatabase() {
        Snapshot s = TestSnapshots.standard("snap-1", "run-1", Instant.parse("2026-11-27T10:00:00Z"));
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("real.db"), DataOrigin.REAL)) {
            PersistenceException e = assertThrows(PersistenceException.class,
                    () -> new SqliteSnapshotRepository(db).save(s));
            assertEquals("D-5", e.rule());
        }
    }

    @Test
    void databaseTriggerAlsoRejectsAnotherOrigin() throws SQLException {
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("syn.db"), DataOrigin.SYNTHETIC);
             Statement st = db.connection().createStatement()) {
            SQLException e = assertThrows(SQLException.class, () -> st.executeUpdate(
                    "INSERT INTO snapshot (snapshot_id, state, data_origin, content_model, content_hash, manifest_hash, "
                            + "manifest_json, canon_rule, manifest_rule, identity_status, has_system_profile) "
                            + "VALUES ('x', 'WRITING', 'REAL', 'I1-B2', 'h', 'h', '{}', 'c', 'm', 'MATCH', 0)"));
            assertTrue(e.getMessage().contains("D-5"));
        }
    }

    @Test
    void databaseOriginIsImmutable() throws SQLException {
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("syn.db"), DataOrigin.SYNTHETIC);
             Statement st = db.connection().createStatement()) {
            assertThrows(SQLException.class, () -> st.executeUpdate("UPDATE database_info SET value = 'REAL'"));
            assertThrows(SQLException.class, () -> st.executeUpdate("DELETE FROM database_info"));
            assertEquals(DataOrigin.SYNTHETIC, db.origin());
        }
    }
}
