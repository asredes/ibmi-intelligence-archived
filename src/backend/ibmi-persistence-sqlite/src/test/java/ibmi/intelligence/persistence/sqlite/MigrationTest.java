package ibmi.intelligence.persistence.sqlite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.domain.common.DataOrigin;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Creación da base de datos, migracións versionadas e rollback dunha migración fallida. */
class MigrationTest {
    @TempDir
    Path dir;

    private static Set<String> names(Statement st, String type) throws SQLException {
        Set<String> out = new HashSet<>();
        try (ResultSet rs = st.executeQuery("SELECT name FROM sqlite_master WHERE type = '" + type + "'")) {
            while (rs.next()) {
                out.add(rs.getString(1));
            }
        }
        return out;
    }

    private static int count(Statement st, String sql) throws SQLException {
        try (ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getInt(1);
        }
    }

    /** Conexión con claves foráneas activadas e só as migracións V001 e V002 (estado anterior a B′). */
    private static Connection atV002(Path f) throws SQLException {
        Connection c = DriverManager.getConnection("jdbc:sqlite:" + f);
        try (Statement st = c.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
        }
        MigrationRunner.migrate(c, MigrationRunner.MIGRATIONS.subList(0, 2));
        return c;
    }

    @Test
    void createAppliesAllMigrationsWithChecksums() throws SQLException {
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("a.db"), DataOrigin.SYNTHETIC);
             Statement st = db.connection().createStatement();
             ResultSet rs = st.executeQuery("SELECT version, name, checksum FROM schema_migration ORDER BY version")) {
            List<String> names = new ArrayList<>();
            while (rs.next()) {
                names.add(rs.getString(2));
                assertTrue(rs.getString(3).startsWith("sha256:"));
            }
            assertEquals(MigrationRunner.MIGRATIONS, names);
            assertTrue(MigrationRunner.verify(db.connection()).isEmpty());
            assertTrue(MigrationRunner.foreignKeysOn(db.connection()), "as claves foráneas deben quedar activadas");
        }
    }

    @Test
    void reopeningIsIdempotent() {
        Path f = dir.resolve("b.db");
        SqliteDatabase.create(f, DataOrigin.SYNTHETIC).close();
        try (SqliteDatabase db = SqliteDatabase.open(f, DataOrigin.SYNTHETIC)) {
            assertTrue(MigrationRunner.verify(db.connection()).isEmpty());
        }
    }

    @Test
    void appliedMigrationsCannotBeAltered() throws SQLException {
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("c.db"), DataOrigin.SYNTHETIC);
             Statement st = db.connection().createStatement()) {
            SQLException e = assertThrows(SQLException.class,
                    () -> st.executeUpdate("UPDATE schema_migration SET checksum = 'x'"));
            assertTrue(e.getMessage().contains("inmutables"));
        }
    }

    @Test
    void unknownMigrationInDatabaseIsRejected() throws SQLException {
        Path f = dir.resolve("d.db");
        try (SqliteDatabase db = SqliteDatabase.create(f, DataOrigin.SYNTHETIC);
             Statement st = db.connection().createStatement()) {
            st.executeUpdate("INSERT INTO schema_migration VALUES (99, 'V099__future.sql', 'sha256:x', 'now')");
        }
        PersistenceException e = assertThrows(PersistenceException.class, () -> SqliteDatabase.open(f, DataOrigin.SYNTHETIC));
        assertEquals("MIGRATION", e.rule());
    }

    @Test
    void everySnapshotTableHasImmutabilityAndReplaceTriggers() throws SQLException {
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("e.db"), DataOrigin.SYNTHETIC);
             Statement st = db.connection().createStatement()) {
            List<String> tables = new ArrayList<>();
            try (ResultSet rs = st.executeQuery("SELECT name FROM sqlite_master WHERE type = 'table' "
                    + "AND name NOT IN ('snapshot', 'schema_migration', 'database_info') AND name NOT LIKE 'sqlite_%'")) {
                while (rs.next()) {
                    tables.add(rs.getString(1));
                }
            }
            Set<String> triggers = names(st, "trigger");
            // 29 ata V003; V004 (C5c) engade run_interruption e as súas tres táboas fillas.
            assertEquals(33, tables.size(), "táboas con datos de snapshot: " + tables);
            assertTrue(tables.containsAll(List.of("run_interruption", "interruption_parameter", "interruption_assumption",
                    "interruption_object_type")), tables.toString());
            for (String t : tables) {
                for (String suffix : List.of("_insert_only_writing", "_no_update", "_no_delete", "_no_replace_1")) {
                    assertTrue(triggers.contains("trg_" + t + suffix), "falta o trigger trg_" + t + suffix);
                }
            }
            assertTrue(triggers.containsAll(List.of("trg_snapshot_only_finalize", "trg_snapshot_no_delete",
                    "trg_snapshot_no_replace", "trg_snapshot_insert_writing_same_origin", "trg_database_info_insert_once",
                    "trg_database_info_no_update", "trg_database_info_no_delete", "trg_schema_migration_no_replace")));
            assertTrue(names(st, "index").containsAll(List.of("ux_coverage_record_step", "ux_coverage_record_aggregate")));
        }
    }

    @Test
    void migratingFromV002PreservesTheV002ChecksumsAndAppliesV003() throws SQLException {
        Path f = dir.resolve("f.db");
        try (Connection c = atV002(f); Statement st = c.createStatement()) {
            assertEquals(2, count(st, "SELECT count(*) FROM schema_migration"));
            st.executeUpdate("INSERT INTO database_info (key, value) VALUES ('data_origin', 'SYNTHETIC')");
        }
        try (SqliteDatabase db = SqliteDatabase.open(f, DataOrigin.SYNTHETIC); Statement st = db.connection().createStatement()) {
            // Desde C5c aplícanse V003 e V004; desde C5d-0, tamén V005.
            assertEquals(MigrationRunner.MIGRATIONS.size(), count(st, "SELECT count(*) FROM schema_migration"));
            assertEquals(5, MigrationRunner.MIGRATIONS.size());
            assertTrue(MigrationRunner.verify(db.connection()).isEmpty());
            assertTrue(MigrationRunner.foreignKeysOn(db.connection()));
        }
    }

    @Test
    void failedMigrationIsRolledBackCompletely() throws SQLException {
        Path f = dir.resolve("g.db");
        try (Connection c = atV002(f); Statement st = c.createStatement()) {
            st.executeUpdate("INSERT INTO database_info (key, value) VALUES ('data_origin', 'SYNTHETIC')");
            List<String> broken = List.of(MigrationRunner.MIGRATIONS.get(0), MigrationRunner.MIGRATIONS.get(1),
                    "/db/test-migration/V003__fails_midway.sql");
            PersistenceException e = assertThrows(PersistenceException.class, () -> MigrationRunner.migrate(c, broken));
            assertEquals("MIGRATION", e.rule());
            assertEquals(2, count(st, "SELECT count(*) FROM schema_migration"));
            assertTrue(names(st, "trigger").contains("trg_snapshot_no_delete"), "o DROP TRIGGER debía desfacerse");
            assertFalse(names(st, "table").contains("should_not_survive"));
            assertTrue(MigrationRunner.foreignKeysOn(c), "as claves foráneas deben restaurarse tras o fallo");
            assertTrue(c.getAutoCommit());
        }
        // A base de datos segue podendo migrar coa V003 real.
        try (SqliteDatabase db = SqliteDatabase.open(f, DataOrigin.SYNTHETIC)) {
            assertTrue(MigrationRunner.verify(db.connection()).isEmpty());
        }
    }

    @Test
    void migrationThatBreaksForeignKeysIsRolledBack() throws SQLException {
        Path f = dir.resolve("h.db");
        try (Connection c = atV002(f); Statement st = c.createStatement()) {
            List<String> broken = List.of(MigrationRunner.MIGRATIONS.get(0), MigrationRunner.MIGRATIONS.get(1),
                    "/db/test-migration/V003__breaks_foreign_keys.sql");
            PersistenceException e = assertThrows(PersistenceException.class, () -> MigrationRunner.migrate(c, broken));
            assertTrue(e.getMessage().contains("claves foráneas rotas"), e.getMessage());
            assertFalse(names(st, "table").contains("fk_child"));
            assertEquals(2, count(st, "SELECT count(*) FROM schema_migration"));
            assertTrue(MigrationRunner.foreignKeysOn(c));
        }
    }

    @Test
    void statementSplitterIgnoresCommentOnlyChunks() {
        List<String> s = MigrationRunner.statements("-- só comentario\n-- @@\nCREATE TABLE x (a);\n-- @@\n\n");
        assertEquals(List.of("CREATE TABLE x (a);"), s);
    }
}
