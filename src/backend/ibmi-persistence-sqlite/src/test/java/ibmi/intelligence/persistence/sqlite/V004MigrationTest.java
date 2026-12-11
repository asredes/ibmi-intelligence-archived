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
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Migración V004 (C5c): aplicación sobre unha base V003, conservación exacta dos triggers de V003, rollback completo
 * dunha V004 que falla, claves foráneas rotas, e fallo pechado ante bases parciais ou con rexistros alterados.
 * DATOS SINTÉTICOS.
 */
class V004MigrationTest {
    static final String REPLACED = "trg_snapshot_insert_writing_same_origin";

    @TempDir
    Path dir;

    /** Conexión cunha base V003 (V001–V003) creada sen aplicar V004, con orixe SYNTHETIC e claves foráneas activadas. */
    static Connection atV003(Path f) throws SQLException {
        Connection c = DriverManager.getConnection("jdbc:sqlite:" + f);
        try (Statement st = c.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
        }
        MigrationRunner.migrate(c, MigrationRunner.MIGRATIONS.subList(0, 3));
        try (Statement st = c.createStatement()) {
            st.executeUpdate("INSERT INTO database_info (key, value) VALUES ('data_origin', 'SYNTHETIC')");
        }
        return c;
    }

    static Map<String, String> sqlOf(Statement st, String type) throws SQLException {
        Map<String, String> out = new TreeMap<>();
        try (ResultSet rs = st.executeQuery("SELECT name, sql FROM sqlite_master WHERE type = '" + type + "'")) {
            while (rs.next()) {
                out.put(rs.getString(1), rs.getString(2));
            }
        }
        return out;
    }

    static int count(Statement st, String sql) throws SQLException {
        try (ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getInt(1);
        }
    }

    static Set<String> columns(Statement st, String table) throws SQLException {
        Set<String> out = new TreeSet<>();
        try (ResultSet rs = st.executeQuery("PRAGMA table_info(" + table + ")")) {
            while (rs.next()) {
                out.add(rs.getString("name"));
            }
        }
        return out;
    }

    @Test
    void anEmptyV003DatabaseIsUpgradedToV004KeepingEveryV003Trigger() throws SQLException {
        Path f = dir.resolve("a.db");
        Map<String, String> before;
        Set<String> stepColumnsBefore;
        try (Connection c = atV003(f); Statement st = c.createStatement()) {
            before = sqlOf(st, "trigger");
            stepColumnsBefore = columns(st, "extraction_step");
            assertEquals(144, before.size());
            assertEquals(3, count(st, "SELECT count(*) FROM schema_migration"));
        }
        // C5d-0: V004 compróbase illada (migrando só ata V004); a aplicación de V005 ao abrir cóbrea V005MigrationTest.
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + f); Statement st = c.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
            MigrationRunner.migrate(c, MigrationRunner.MIGRATIONS.subList(0, 4));
            assertEquals(List.of("migración non aplicada: V005__i1_b3_prerequisite_scope.sql"), MigrationRunner.verify(c));
            assertEquals(4, count(st, "SELECT count(*) FROM schema_migration"));
            assertEquals(1, count(st, "SELECT count(*) FROM schema_migration WHERE version = 4 "
                    + "AND name = 'V004__i1_b3_persistence.sql'"));
            assertTrue(MigrationRunner.foreignKeysOn(c), "as claves foráneas deben quedar activadas");
            assertTrue(c.getAutoCommit());

            Map<String, String> after = sqlOf(st, "trigger");
            // Os triggers de V003 seguen todos, co mesmo texto, salvo o de entrada de snapshots.
            for (Map.Entry<String, String> e : before.entrySet()) {
                assertTrue(after.containsKey(e.getKey()), "falta o trigger de V003 " + e.getKey());
                if (!e.getKey().equals(REPLACED)) {
                    assertEquals(e.getValue(), after.get(e.getKey()), "o trigger " + e.getKey() + " cambiou");
                }
            }
            assertTrue(after.get(REPLACED).contains("NOT IN ('I1-B2', 'I1-B3')"), after.get(REPLACED));
            // 16 triggers de inmutabilidade das catro táboas novas e 8 de coherencia de I1-B3.
            assertEquals(144 + 16 + 8, after.size());
            assertTrue(after.keySet().containsAll(List.of("trg_extraction_step_delivery_model",
                    "trg_extraction_step_not_sent_empty", "trg_step_warning_sent_only", "trg_run_interruption_model",
                    "trg_run_interruption_types", "trg_run_interruption_not_sent_empty",
                    "trg_interruption_assumption_response", "trg_interruption_object_type_list")));

            Set<String> stepColumns = columns(st, "extraction_step");
            Set<String> expected = new TreeSet<>(stepColumnsBefore);
            expected.addAll(List.of("delivery_report", "attempted_text"));
            assertEquals(expected, stepColumns, "extraction_step conserva as súas columnas e engade dúas");
            assertTrue(sqlOf(st, "table").get("snapshot").contains("'I1-B1', 'I1-B2', 'I1-B3'"));
            assertTrue(sqlOf(st, "table").keySet().containsAll(List.of("run_interruption", "interruption_parameter",
                    "interruption_assumption", "interruption_object_type")));
        }
    }

    @Test
    void aV004ThatFailsMidwayIsRolledBackCompletely() throws SQLException {
        Path f = dir.resolve("g.db");
        try (Connection c = atV003(f); Statement st = c.createStatement()) {
            Map<String, String> before = sqlOf(st, "trigger");
            List<String> broken = new ArrayList<>(MigrationRunner.MIGRATIONS.subList(0, 3));
            broken.add("/db/test-migration/V004__fails_midway.sql");
            PersistenceException e = assertThrows(PersistenceException.class, () -> MigrationRunner.migrate(c, broken));
            assertEquals("MIGRATION", e.rule());
            assertEquals(3, count(st, "SELECT count(*) FROM schema_migration"));
            assertEquals(before, sqlOf(st, "trigger"), "os DROP TRIGGER debían desfacerse");
            assertFalse(sqlOf(st, "table").containsKey("snapshot_rebuilt"));
            assertFalse(sqlOf(st, "table").containsKey("run_interruption"));
            assertTrue(MigrationRunner.foreignKeysOn(c), "as claves foráneas deben restaurarse tras o fallo");
            assertTrue(c.getAutoCommit());
        }
        // A base de datos segue podendo migrar coa V004 real.
        try (SqliteDatabase db = SqliteDatabase.open(f, DataOrigin.SYNTHETIC)) {
            assertTrue(MigrationRunner.verify(db.connection()).isEmpty());
        }
    }

    @Test
    void aV004ThatBreaksForeignKeysIsRolledBack() throws SQLException {
        Path f = dir.resolve("h.db");
        try (Connection c = atV003(f); Statement st = c.createStatement()) {
            List<String> broken = new ArrayList<>(MigrationRunner.MIGRATIONS.subList(0, 3));
            broken.add("/db/test-migration/V004__breaks_foreign_keys.sql");
            PersistenceException e = assertThrows(PersistenceException.class, () -> MigrationRunner.migrate(c, broken));
            assertTrue(e.getMessage().contains("claves foráneas rotas"), e.getMessage());
            assertFalse(sqlOf(st, "table").containsKey("run_interruption"));
            assertEquals(3, count(st, "SELECT count(*) FROM schema_migration"));
            assertTrue(MigrationRunner.foreignKeysOn(c));
        }
    }

    @Test
    void aDatabaseWhoseV004RecordDisappearedFailsClosed() throws SQLException {
        Path f = dir.resolve("p.db");
        try (SqliteDatabase db = SqliteDatabase.create(f, DataOrigin.SYNTHETIC); Statement st = db.connection().createStatement()) {
            // Manipulación só de proba: o esquema é V004 pero o seu rexistro desaparece (base parcialmente migrada).
            st.executeUpdate("DROP TRIGGER trg_schema_migration_no_delete");
            st.executeUpdate("DELETE FROM schema_migration WHERE version = 4");
            assertTrue(MigrationRunner.verify(db.connection()).contains("migración non aplicada: V004__i1_b3_persistence.sql"));
        }
        // Ao abrir, V004 non se pode aplicar sobre un esquema que xa a ten: falla e non cambia nada.
        PersistenceException e = assertThrows(PersistenceException.class, () -> SqliteDatabase.open(f, DataOrigin.SYNTHETIC));
        assertEquals("MIGRATION", e.rule());
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + f); Statement st = c.createStatement()) {
            // Quedan V001–V003 e (desde C5d-0) V005.
            assertEquals(4, count(st, "SELECT count(*) FROM schema_migration"));
            assertEquals(0, count(st, "SELECT count(*) FROM schema_migration WHERE version = 4"));
            assertTrue(sqlOf(st, "table").containsKey("run_interruption"));
        }
    }

    @Test
    void aDatabaseWithV004ButWithoutV003FailsClosed() throws SQLException {
        Path f = dir.resolve("q.db");
        try (SqliteDatabase db = SqliteDatabase.create(f, DataOrigin.SYNTHETIC); Statement st = db.connection().createStatement()) {
            st.executeUpdate("DROP TRIGGER trg_schema_migration_no_delete");
            st.executeUpdate("DELETE FROM schema_migration WHERE version = 3");
        }
        assertEquals("MIGRATION",
                assertThrows(PersistenceException.class, () -> SqliteDatabase.open(f, DataOrigin.SYNTHETIC)).rule());
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + f); Statement st = c.createStatement()) {
            assertEquals(0, count(st, "SELECT count(*) FROM schema_migration WHERE version = 3"));
            assertEquals(1, count(st, "SELECT count(*) FROM schema_migration WHERE version = 4"));
        }
    }

    @Test
    void anAlteredV004ChecksumOrAnUnknownMigrationFailsClosed() throws SQLException {
        Path altered = dir.resolve("r.db");
        try (SqliteDatabase db = SqliteDatabase.create(altered, DataOrigin.SYNTHETIC); Statement st = db.connection().createStatement()) {
            st.executeUpdate("DROP TRIGGER trg_schema_migration_no_update");
            st.executeUpdate("UPDATE schema_migration SET checksum = 'sha256:alterado' WHERE version = 4");
        }
        assertEquals("MIGRATION",
                assertThrows(PersistenceException.class, () -> SqliteDatabase.open(altered, DataOrigin.SYNTHETIC)).rule());

        Path unknown = dir.resolve("s.db");
        try (SqliteDatabase db = SqliteDatabase.create(unknown, DataOrigin.SYNTHETIC); Statement st = db.connection().createStatement()) {
            st.executeUpdate("INSERT INTO schema_migration VALUES (6, 'V006__future.sql', 'sha256:x', 'now')");
        }
        assertEquals("MIGRATION",
                assertThrows(PersistenceException.class, () -> SqliteDatabase.open(unknown, DataOrigin.SYNTHETIC)).rule());
    }
}
