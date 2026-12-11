package ibmi.intelligence.persistence.sqlite;

import static ibmi.intelligence.persistence.sqlite.SqlFixtures.assertRejected;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.domain.TestSnapshots;
import ibmi.intelligence.domain.common.DataOrigin;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * G-1 e G-2: INSERT OR REPLACE / REPLACE INTO non poden substituír un snapshot finalizado, as súas filas nin a orixe
 * da base de datos. Reprodúcense literalmente os casos E1 e E2 da auditoría, coa conexión da aplicación (claves
 * foráneas activadas) e cunha conexión JDBC normal sen PRAGMA ningún (configuración por defecto de SQLite:
 * claves foráneas e recursive_triggers desactivados).
 */
class ReplaceProtectionTest {
    private static final Instant T = Instant.parse("2026-11-27T10:00:00Z");
    private static final String E2_SQL = "INSERT OR REPLACE INTO snapshot (snapshot_id, state, data_origin, content_model, "
            + "content_hash, manifest_hash, manifest_json, canon_rule, manifest_rule, identity_status, has_system_profile) "
            + "VALUES ('snap-1', 'WRITING', 'SYNTHETIC', 'I1-B2', 'x', 'y', '{}', 'c', 'm', 'MATCH', 0)";

    @TempDir
    Path dir;

    private Path saved() {
        Path f = dir.resolve("syn.db");
        try (SqliteDatabase db = SqliteDatabase.create(f, DataOrigin.SYNTHETIC)) {
            new SqliteSnapshotRepository(db).save(TestSnapshots.standard("snap-1", "run-1", T));
        }
        return f;
    }

    private static Connection plain(Path f, boolean foreignKeys) throws Exception {
        Connection c = DriverManager.getConnection("jdbc:sqlite:" + f);
        if (foreignKeys) {
            try (Statement st = c.createStatement()) {
                st.execute("PRAGMA foreign_keys = ON");
            }
        }
        return c;
    }

    private static void assertIntact(Path f) {
        try (SqliteDatabase db = SqliteDatabase.open(f, DataOrigin.SYNTHETIC)) {
            SqliteSnapshotRepository repo = new SqliteSnapshotRepository(db);
            IntegrityReport r = new IntegrityChecker(repo).verify(db, "snap-1");
            assertTrue(r.ok(), r.findings().toString());
            assertEquals(TestSnapshots.standard("snap-1", "run-1", T), repo.load("snap-1"));
        }
    }

    @ParameterizedTest(name = "foreign_keys={0}")
    @ValueSource(booleans = {true, false})
    void e1ReplaceOfDatabaseOriginIsRejected(boolean fk) throws Exception {
        Path f = saved();
        try (Connection c = plain(f, fk); Statement st = c.createStatement()) {
            assertRejected(st, "INSERT OR REPLACE INTO database_info (key, value) VALUES ('data_origin', 'REAL')", "D-5");
            assertRejected(st, "REPLACE INTO database_info (key, value) VALUES ('data_origin', 'REAL')", "D-5");
            assertRejected(st, "INSERT INTO database_info (key, value) VALUES ('outra', 'REAL')", "D-5");
        }
        assertThrows(PersistenceException.class, () -> SqliteDatabase.open(f, DataOrigin.REAL));
        assertIntact(f);
    }

    @ParameterizedTest(name = "foreign_keys={0}")
    @ValueSource(booleans = {true, false})
    void e2ReplaceOfAFinalizedSnapshotIsRejected(boolean fk) throws Exception {
        Path f = saved();
        try (Connection c = plain(f, fk); Statement st = c.createStatement()) {
            assertRejected(st, E2_SQL, "G-1");
            assertRejected(st, E2_SQL.replace("INSERT OR REPLACE", "REPLACE"), "G-1");
            assertRejected(st, "INSERT INTO assumption (snapshot_id, assumption_id, statement) VALUES ('snap-1', 'PV-INJ', 'x')",
                    "B5.4");
            try (ResultSet rs = st.executeQuery("SELECT state, content_hash FROM snapshot WHERE snapshot_id = 'snap-1'")) {
                rs.next();
                assertEquals("FINALIZED", rs.getString(1));
            }
        }
        assertIntact(f);
    }

    @ParameterizedTest(name = "foreign_keys={0}")
    @ValueSource(booleans = {true, false})
    void replaceOfChildRowsOfAFinalizedSnapshotIsRejected(boolean fk) throws Exception {
        Path f = saved();
        try (Connection c = plain(f, fk); Statement st = c.createStatement()) {
            assertRejected(st, "INSERT OR REPLACE INTO raw_artifact (snapshot_id, hash, media_type, size, bytes) "
                    + "SELECT snapshot_id, hash, media_type, 1, X'00' FROM raw_artifact LIMIT 1", "B5.4", "G-1");
            assertRejected(st, "INSERT OR REPLACE INTO extraction_run SELECT * FROM extraction_run", "B5.4", "G-1");
        }
        assertIntact(f);
    }

    @ParameterizedTest(name = "foreign_keys={0}")
    @ValueSource(booleans = {true, false})
    void anotherSnapshotCannotStealARunIdThroughReplace(boolean fk) throws Exception {
        // extraction_run.run_id é UNIQUE entre snapshots: sen protección, REPLACE borraría a fila doutro snapshot.
        Path f = saved();
        try (Connection c = plain(f, fk); Statement st = c.createStatement()) {
            st.executeUpdate("INSERT INTO snapshot (snapshot_id, state, data_origin, content_model, content_hash, manifest_hash, "
                    + "manifest_json, canon_rule, manifest_rule, identity_status, has_system_profile) "
                    + "VALUES ('snap-2', 'WRITING', 'SYNTHETIC', 'I1-B2', 'x', 'y', '{}', 'c', 'm', 'MATCH', 0)");
            assertRejected(st, "INSERT OR REPLACE INTO extraction_run (snapshot_id, run_id, system_id, profile_id, mode, "
                    + "data_origin, tool_version, started_at, ended_at, state) VALUES ('snap-2', 'run-1', 'S', 'P', 'LAB', "
                    + "'SYNTHETIC', 't', 'a', 'b', 'FINISHED')", "G-1");
        }
        assertIntact(f);
    }

    @Test
    void replaceOfAppliedMigrationsIsRejected() throws Exception {
        Path f = saved();
        try (Connection c = plain(f, false); Statement st = c.createStatement()) {
            assertRejected(st, "INSERT OR REPLACE INTO schema_migration VALUES (1, 'V001__core_schema.sql', 'sha256:x', 'now')",
                    "inmutables");
        }
        assertIntact(f);
    }
}
