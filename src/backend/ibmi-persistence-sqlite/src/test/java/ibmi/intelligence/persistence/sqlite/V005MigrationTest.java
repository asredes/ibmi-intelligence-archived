package ibmi.intelligence.persistence.sqlite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.domain.TestSnapshots;
import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.hash.Sha256;
import ibmi.intelligence.domain.snapshot.Snapshot;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Migración V005 (C5d-0, M-1…M-7): reconstrución de {@code extraction_step} co CHECK ampliado a
 * {@code PREREQUISITE_NOT_ESTABLISHED}. Conservación de filas, bytes, triggers, columnas e claves foráneas; rollback
 * completo dunha V005 que falla; claves foráneas rotas; fallo pechado ante un programa anterior. DATOS SINTÉTICOS.
 *
 * <p>A base V004 é o fixture {@code legacy/i1-b3-v004.dbfixture}: catro snapshots I1-B3 gardados co código de C5c
 * (commit {@code 6ee7004}, migracións V001–V004), antes de V005. Ver {@code i1-b3-v004.provenance.properties} e
 * {@code docs/implementation/I-1_C5D0.md}. O fixture copiase a un directorio temporal e V005 aplícase con
 * {@link MigrationRunner} (ao abrir con {@link SqliteDatabase#open}).
 */
class V005MigrationTest {
    static final Instant T = Instant.parse("2026-11-27T10:00:00Z");
    static final String V002_SHA256 = "ee56d39e08c49dd8136c4749d73563eecca6808b062400573321fc063b958b0e";
    static final String V004_SHA256 = "2e19894d6afde0e570f602fefd7fc8e7dd66c12c35783a5f51340457c5d24256";
    static final List<String> SNAPSHOTS = List.of("v004-delivery", "v004-interrupted", "v004-mixed", "v004-standard");
    static final List<String> V004_MIGRATIONS = List.of("V001__core_schema.sql", "V002__immutability_triggers.sql",
            "V003__b_prime_hardening.sql", "V004__i1_b3_persistence.sql");
    static final List<String> RECREATED = List.of("trg_extraction_step_insert_only_writing",
            "trg_extraction_step_no_update", "trg_extraction_step_no_delete", "trg_extraction_step_no_replace_1",
            "trg_extraction_step_e9", "trg_extraction_step_types", "trg_extraction_step_library_allowed",
            "trg_extraction_step_policy_real", "trg_step_object_type_list", "trg_step_warning_not_completed",
            "trg_evidence_locator", "trg_extraction_step_delivery_model", "trg_extraction_step_not_sent_empty",
            "trg_step_warning_sent_only");
    static final List<String> NEW_TRIGGERS = List.of("trg_extraction_step_prerequisite_model",
            "trg_extraction_step_prerequisite_scope");
    static final String OLD_REASONS = "'POLICY', 'PRIOR_FAILURE', 'CAPABILITY_UNAVAILABLE', 'RUN_ABORTED')";
    static final String NEW_REASONS = "'POLICY', 'PRIOR_FAILURE', 'CAPABILITY_UNAVAILABLE', 'RUN_ABORTED', "
            + "'PREREQUISITE_NOT_ESTABLISHED')";

    @TempDir
    Path dir;

    // ---------------------------------------------------------------------------------------------------------------
    // Preparación

    static Properties properties(String resource) throws Exception {
        Properties p = new Properties();
        try (InputStream in = V005MigrationTest.class.getResourceAsStream(resource)) {
            p.load(in);
        }
        return p;
    }

    private Path copyResource(String resource, String sha256, String name) throws Exception {
        Path f = dir.resolve(name);
        try (InputStream in = getClass().getResourceAsStream(resource)) {
            Files.copy(in, f);
        }
        assertEquals(sha256, Sha256.of(Files.readAllBytes(f)).hex(), "o fixture cambiou: " + resource);
        return f;
    }

    private static Connection connect(Path f) throws SQLException {
        Connection c = DriverManager.getConnection("jdbc:sqlite:" + f);
        try (Statement st = c.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
        }
        return c;
    }

    private static void toV004(Connection c) {
        MigrationRunner.migrate(c, MigrationRunner.MIGRATIONS.subList(0, 4));
        assertEquals(List.of("migración non aplicada: V005__i1_b3_prerequisite_scope.sql"), MigrationRunner.verify(c));
    }

    /**
     * Copia do fixture V004 cos seus metadatos comprobados antes de migrar: SHA-256, exactamente V001–V004 cos
     * checksums do código actual, 168 triggers, CHECK sen o motivo novo, os catro snapshots I1-B3 finalizados cos
     * hashes documentados e as filas de cada táboa.
     */
    private Path v004Fixture() throws Exception {
        Path f = copyResource("/legacy/i1-b3-v004.dbfixture", V004_SHA256, "v004.db");
        Properties provenance = properties("/legacy/i1-b3-v004.provenance.properties");
        assertEquals(V004_SHA256, provenance.getProperty("file.sha256"));
        assertEquals("6ee7004", provenance.getProperty("generator.commit"));
        assertEquals(String.join(",", V004_MIGRATIONS), provenance.getProperty("migrations"));
        Properties counts = properties("/legacy/i1-b3-v004.counts.properties");
        Map<String, String[]> hashes = expectedHashes();
        try (Connection c = connect(f); Statement st = c.createStatement()) {
            List<String> migrations = new ArrayList<>();
            try (ResultSet rs = st.executeQuery("SELECT version, name FROM schema_migration ORDER BY version")) {
                while (rs.next()) {
                    assertEquals(migrations.size() + 1, rs.getInt(1));
                    migrations.add(rs.getString(2));
                }
            }
            assertEquals(V004_MIGRATIONS, migrations, "o fixture é V004 e non contén V005");
            assertEquals(List.of("migración non aplicada: V005__i1_b3_prerequisite_scope.sql"), MigrationRunner.verify(c),
                    "V001–V004 coinciden cos checksums do código actual");
            assertEquals(168, sqlOf(st, "trigger").size());
            assertFalse(sqlOf(st, "trigger").keySet().stream().anyMatch(NEW_TRIGGERS::contains));
            assertFalse(sqlOf(st, "table").get("extraction_step").contains("PREREQUISITE_NOT_ESTABLISHED"));
            assertEquals("SYNTHETIC", one(st, "SELECT value FROM database_info WHERE key = 'data_origin'"));

            List<String> ids = new ArrayList<>();
            try (ResultSet rs = st.executeQuery("SELECT snapshot_id, content_model, state, content_hash, manifest_hash "
                    + "FROM snapshot ORDER BY snapshot_id")) {
                while (rs.next()) {
                    String id = rs.getString(1);
                    ids.add(id);
                    assertEquals("I1-B3", rs.getString(2), id);
                    assertEquals("FINALIZED", rs.getString(3), id);
                    assertEquals(hashes.get(id)[0], rs.getString(4), id);
                    assertEquals(hashes.get(id)[1], rs.getString(5), id);
                }
            }
            assertEquals(SNAPSHOTS, ids);

            List<String> tables = new ArrayList<>(dataTables(st));
            tables.add("database_info");
            assertEquals(new java.util.TreeSet<>(counts.stringPropertyNames()), new java.util.TreeSet<>(tables));
            for (String t : tables) {
                assertEquals(Integer.parseInt(counts.getProperty(t)), count(st, "SELECT count(*) FROM " + t), "filas en " + t);
            }
            assertEquals(1, count(st, "SELECT count(*) FROM run_interruption"), "un snapshot con interrupción");
            assertEquals(List.of(), foreignKeyCheck(st));
            assertEquals("ok", integrityCheck(st));
        }
        return f;
    }

    private static String one(Statement st, String sql) throws SQLException {
        try (ResultSet rs = st.executeQuery(sql)) {
            assertTrue(rs.next(), sql);
            return rs.getString(1);
        }
    }

    static List<String> dataTables(Statement st) throws SQLException {
        List<String> out = new ArrayList<>();
        try (ResultSet rs = st.executeQuery("SELECT name FROM main.sqlite_master WHERE type = 'table' "
                + "AND name NOT LIKE 'sqlite_%' AND name NOT IN ('schema_migration', 'database_info') ORDER BY name")) {
            while (rs.next()) {
                out.add(rs.getString(1));
            }
        }
        return out;
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Observación do esquema e dos datos

    static int count(Statement st, String sql) throws SQLException {
        try (ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getInt(1);
        }
    }

    static Map<String, String> sqlOf(Statement st, String type) throws SQLException {
        return V004MigrationTest.sqlOf(st, type);
    }

    /** Todas as filas de todas as táboas (incluídas schema_migration e database_info), con tipo e bytes exactos. */
    static Map<String, List<String>> dump(Statement st) throws SQLException {
        Map<String, List<String>> out = new TreeMap<>();
        List<String> tables = new ArrayList<>();
        try (ResultSet rs = st.executeQuery("SELECT name FROM sqlite_master WHERE type = 'table' "
                + "AND name NOT LIKE 'sqlite_%'")) {
            while (rs.next()) {
                tables.add(rs.getString(1));
            }
        }
        for (String t : tables) {
            List<String> rows = new ArrayList<>();
            try (ResultSet rs = st.executeQuery("SELECT * FROM " + t)) {
                ResultSetMetaData md = rs.getMetaData();
                while (rs.next()) {
                    StringBuilder sb = new StringBuilder();
                    for (int i = 1; i <= md.getColumnCount(); i++) {
                        Object v = rs.getObject(i);
                        sb.append(md.getColumnName(i)).append('=');
                        if (v == null) {
                            sb.append("NULL");
                        } else if (v instanceof byte[] b) {
                            sb.append("BLOB:").append(HexFormat.of().formatHex(b));
                        } else {
                            sb.append(v.getClass().getSimpleName()).append(':').append(v);
                        }
                        sb.append('|');
                    }
                    rows.add(sb.toString());
                }
            }
            rows.sort(null);
            out.put(t, rows);
        }
        return out;
    }

    /** {@code PRAGMA table_info}, {@code foreign_key_list} e {@code index_list} de cada táboa. */
    static Map<String, String> structure(Statement st) throws SQLException {
        Map<String, String> out = new TreeMap<>();
        List<String> tables = new ArrayList<>(sqlOf(st, "table").keySet());
        for (String t : tables) {
            for (String pragma : List.of("table_info", "foreign_key_list", "index_list")) {
                StringBuilder sb = new StringBuilder();
                try (ResultSet rs = st.executeQuery("PRAGMA " + pragma + "(" + t + ")")) {
                    ResultSetMetaData md = rs.getMetaData();
                    List<String> rows = new ArrayList<>();
                    while (rs.next()) {
                        StringBuilder r = new StringBuilder();
                        for (int i = 1; i <= md.getColumnCount(); i++) {
                            r.append(md.getColumnName(i)).append('=').append(rs.getString(i)).append('|');
                        }
                        rows.add(r.toString());
                    }
                    rows.sort(null);
                    sb.append(String.join("\n", rows));
                }
                out.put(t + "#" + pragma, sb.toString());
            }
        }
        return out;
    }

    static List<String> foreignKeyCheck(Statement st) throws SQLException {
        List<String> out = new ArrayList<>();
        try (ResultSet rs = st.executeQuery("PRAGMA foreign_key_check")) {
            while (rs.next()) {
                out.add(rs.getString(1) + "→" + rs.getString(3));
            }
        }
        return out;
    }

    static String integrityCheck(Statement st) throws SQLException {
        try (ResultSet rs = st.executeQuery("PRAGMA integrity_check")) {
            rs.next();
            return rs.getString(1);
        }
    }

    /** Snapshot → {content_hash, manifest_hash} documentados no fixture V004 (xerados co código de C5c). */
    static Map<String, String[]> expectedHashes() throws Exception {
        Map<String, String[]> out = new TreeMap<>();
        Properties p = properties("/legacy/i1-b3-v004.hashes.properties");
        for (String id : SNAPSHOTS) {
            out.put(id, new String[] {p.getProperty(id + ".content"), p.getProperty(id + ".manifest")});
        }
        assertEquals(2 * SNAPSHOTS.size(), p.size(), "hashes documentados");
        return out;
    }

    private static void assertSnapshotsLoadWithTheirHashes(SqliteDatabase db) throws Exception {
        SqliteSnapshotRepository repo = new SqliteSnapshotRepository(db);
        for (Map.Entry<String, String[]> e : expectedHashes().entrySet()) {
            Snapshot back = repo.load(e.getKey());
            assertEquals(e.getValue()[0], back.contentHash().toString(), e.getKey());
            assertEquals(e.getValue()[1], back.manifestHash().toString(), e.getKey());
            assertEquals("I1-B3", back.data().contentModel().id(), e.getKey());
            assertTrue(new IntegrityChecker(repo).verify(db, e.getKey()).ok(), e.getKey());
        }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // M-1, M-2, M-3, M-4

    @Test
    void v004ToV005KeepsEveryRowByteTriggerColumnAndForeignKey() throws Exception {
        Path f = v004Fixture();
        Map<String, List<String>> rowsBefore;
        Map<String, String> triggersBefore;
        Map<String, String> tablesBefore;
        Map<String, String> structureBefore;
        try (Connection c = connect(f); Statement st = c.createStatement()) {
            rowsBefore = dump(st);
            triggersBefore = sqlOf(st, "trigger");
            tablesBefore = sqlOf(st, "table");
            structureBefore = structure(st);
            assertEquals(168, triggersBefore.size());
            assertEquals(Map.of(), sqlOf(st, "view"));
            assertTrue(triggersBefore.keySet().containsAll(RECREATED));
            assertFalse(tablesBefore.get("extraction_step").contains("PREREQUISITE_NOT_ESTABLISHED"));
        }

        try (SqliteDatabase db = SqliteDatabase.open(f, DataOrigin.SYNTHETIC); Statement st = db.connection().createStatement()) {
            assertTrue(MigrationRunner.verify(db.connection()).isEmpty());
            assertEquals(5, count(st, "SELECT count(*) FROM schema_migration"));
            assertEquals(1, count(st, "SELECT count(*) FROM schema_migration WHERE version = 5 "
                    + "AND name = 'V005__i1_b3_prerequisite_scope.sql'"));
            assertTrue(MigrationRunner.foreignKeysOn(db.connection()));
            assertTrue(db.connection().getAutoCommit());

            // M-1: mesmas filas e mesmos bytes en todas as táboas (salvo o rexistro novo de schema_migration).
            Map<String, List<String>> rowsAfter = dump(st);
            assertEquals(rowsBefore.keySet(), rowsAfter.keySet());
            for (String t : rowsBefore.keySet()) {
                if (!t.equals("schema_migration")) {
                    assertEquals(rowsBefore.get(t), rowsAfter.get(t), "filas de " + t);
                }
            }
            assertTrue(rowsAfter.get("schema_migration").containsAll(rowsBefore.get("schema_migration")));
            assertEquals(rowsBefore.get("schema_migration").size() + 1, rowsAfter.get("schema_migration").size());
            assertTrue(rowsBefore.get("extraction_step").size() > 0);
            assertEquals(1, rowsAfter.get("run_interruption").size(), "a interrupción consérvase");

            // M-2: os 168 triggers de V004 co mesmo texto (incluídos os 14 recreados) e os dous novos: 170.
            Map<String, String> triggersAfter = sqlOf(st, "trigger");
            assertEquals(170, triggersAfter.size());
            Map<String, String> withoutNew = new TreeMap<>(triggersAfter);
            NEW_TRIGGERS.forEach(withoutNew::remove);
            assertEquals(triggersBefore, withoutNew);
            assertTrue(triggersAfter.get(NEW_TRIGGERS.get(0)).contains("IS NOT 'I1-B3'"));
            assertTrue(triggersAfter.get(NEW_TRIGGERS.get(1))
                    .contains("NEW.capability IS NOT 'OBJECT_INVENTORY' OR NEW.scope_kind IS NOT 'LIBRARY'"));

            // M-3: mesmas táboas; extraction_step só cambia no CHECK ampliado; columnas, PK, FK e índices iguais.
            Map<String, String> tablesAfter = sqlOf(st, "table");
            assertEquals(tablesBefore.keySet(), tablesAfter.keySet());
            // 35 táboas das migracións (37 CREATE TABLE menos as dúas _new renomeadas) e schema_migration.
            assertEquals(36, tablesAfter.keySet().stream().filter(t -> !t.startsWith("sqlite_")).count());
            for (String t : tablesBefore.keySet()) {
                if (!t.equals("extraction_step")) {
                    assertEquals(tablesBefore.get(t), tablesAfter.get(t), "táboa " + t);
                }
            }
            String stepBefore = tablesBefore.get("extraction_step");
            assertEquals(1, stepBefore.split(java.util.regex.Pattern.quote(OLD_REASONS), -1).length - 1);
            assertEquals(stepBefore.replace(OLD_REASONS, NEW_REASONS), tablesAfter.get("extraction_step"));
            assertEquals(structureBefore, structure(st));
            assertEquals(Map.of(), sqlOf(st, "view"));
            int children = 0;
            for (String t : tablesAfter.keySet()) {
                try (ResultSet rs = st.executeQuery("PRAGMA foreign_key_list(" + t + ")")) {
                    while (rs.next()) {
                        if (rs.getString("table").equals("extraction_step") && rs.getInt("seq") == 0) {
                            children++;
                        }
                    }
                }
            }
            assertEquals(7, children, "claves foráneas fillas cara a extraction_step");
            Set<String> own = new java.util.TreeSet<>();
            try (ResultSet rs = st.executeQuery("PRAGMA foreign_key_list(extraction_step)")) {
                while (rs.next()) {
                    own.add(rs.getString("table"));
                }
            }
            assertEquals(Set.of("snapshot", "raw_artifact"), own);
            assertEquals(List.of(), foreignKeyCheck(st));
            assertEquals("ok", integrityCheck(st));

            // M-4: os snapshots antigos cárganse e verifícanse cos hashes orixinais.
            assertSnapshotsLoadWithTheirHashes(db);
        }

        // M-4 tras reabrir; reabrir unha base V005 non repite a migración.
        try (Connection c = connect(f); Statement st = c.createStatement()) {
            rowsBefore = dump(st);
        }
        try (SqliteDatabase db = SqliteDatabase.open(f, DataOrigin.SYNTHETIC); Statement st = db.connection().createStatement()) {
            assertEquals(rowsBefore, dump(st), "reabrir non cambia nada");
            assertEquals(5, count(st, "SELECT count(*) FROM schema_migration"));
            assertEquals(1, count(st, "SELECT count(*) FROM schema_migration WHERE version = 5"), "V005 rexistrada unha vez");
            assertEquals(170, sqlOf(st, "trigger").size());
            assertSnapshotsLoadWithTheirHashes(db);
        }
    }

    @Test
    void theLegacyV002DatabaseKeepsEveryRowThroughV004AndV005() throws Exception {
        Path f = copyResource("/legacy/i1-b1-v002.dbfixture", V002_SHA256, "v002.db");
        Map<String, List<String>> before;
        try (Connection c = connect(f); Statement st = c.createStatement()) {
            toV004(c);
            before = dump(st);
            assertEquals(1, count(st, "SELECT count(*) FROM snapshot WHERE content_model = 'I1-B1'"));
        }
        try (Connection c = connect(f); Statement st = c.createStatement()) {
            MigrationRunner.migrate(c, MigrationRunner.MIGRATIONS);
            Map<String, List<String>> after = dump(st);
            for (String t : before.keySet()) {
                if (!t.equals("schema_migration")) {
                    assertEquals(before.get(t), after.get(t), "filas de " + t);
                }
            }
            assertEquals(170, sqlOf(st, "trigger").size());
            assertEquals(List.of(), foreignKeyCheck(st));
            assertEquals("ok", integrityCheck(st));
        }
        // O snapshot I1-B1 segue rexeitándose sen reinterpretalo (igual que en LegacyUpgradeTest).
        try (SqliteDatabase db = SqliteDatabase.open(f, DataOrigin.SYNTHETIC)) {
            assertEquals("MODEL", assertThrows(PersistenceException.class,
                    () -> new SqliteSnapshotRepository(db).load("legacy-snap-1")).rule());
        }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // M-1 para I1-B2: fixture V003 auténtico → V004 → V005, comparación fila a fila

    /** Columnas da táboa na orde do esquema ({@code cid}). */
    static List<String> columnsInOrder(Statement st, String table) throws SQLException {
        List<String> out = new ArrayList<>();
        try (ResultSet rs = st.executeQuery("PRAGMA table_info(\"" + table + "\")")) {
            while (rs.next()) {
                out.add(rs.getString("name"));
            }
        }
        return out;
    }

    /**
     * Representación SQL dun valor de columna co seu tipo de almacenamento SQLite: {@code typeof(c) || ':' || …}.
     * TEXT, BLOB e INTEGER van en hexadecimal ({@code hex(CAST(c AS BLOB))}); para TEXT son os bytes almacenados
     * (UTF-8 nesta base) completos, tamén os posteriores a un NUL e os que non son UTF-8 válido. NULL dá
     * {@code null:} ({@code hex(NULL)} é a cadea baleira). REAL vai con {@code quote(c)}, que en SQLite 3.47 escribe
     * o valor con díxitos abondo para permitir recuperar o mesmo double, agás o signo de cero;
     * {@code hex(CAST(real AS BLOB))} non serve porque o converte a texto con 15 díxitos ({@code 0.1+0.2} e
     * {@code 0.3} darían o mesmo). A
     * representación só contén letras do tipo, {@code :}, díxitos hexadecimais ou os caracteres dun número REAL, nunca
     * {@code ,}, así que o separador entre columnas non pode aparecer dentro dun valor.
     * <p>
     * Limitación: {@code -0.0} e {@code 0.0} dan a mesma representación (SQLite considéraos iguais); o comparador non
     * distingue o signo dun cero REAL.
     */
    static String columnRepresentation(String column) {
        String c = "\"" + column + "\"";
        return "(typeof(" + c + ") || ':' || CASE typeof(" + c + ") WHEN 'real' THEN quote(" + c + ") "
                + "ELSE hex(CAST(" + c + " AS BLOB)) END)";
    }

    /**
     * Filas exactas de cada táboa indicada: cada fila é a lista, en orde de esquema, de
     * {@link #columnRepresentation(String)} de cada columna, separadas por {@code ,}. Distínguense NULL, TEXT
     * baleiro e BLOB baleiro; TEXT, BLOB, INTEGER e REAL cos mesmos bytes; e calquera diferenza de bytes en TEXT ou
     * BLOB. As filas non se deduplican (lista ordenada): unha fila perdida ou duplicada cambia o resultado. Os
     * límites para REAL están en {@link #columnRepresentation(String)}.
     */
    static Map<String, List<String>> exactRows(Statement st, List<String> tables) throws SQLException {
        Map<String, List<String>> out = new TreeMap<>();
        for (String t : tables) {
            List<String> cols = columnsInOrder(st, t);
            String select = String.join(" || ',' || ", cols.stream().map(V005MigrationTest::columnRepresentation).toList());
            List<String> rows = new ArrayList<>();
            try (ResultSet rs = st.executeQuery("SELECT " + select + " FROM \"" + t + "\"")) {
                while (rs.next()) {
                    rows.add(rs.getString(1));
                }
            }
            rows.sort(null);
            out.put(t + String.valueOf(cols), rows);
        }
        return out;
    }

    static List<String> allTables(Statement st) throws SQLException {
        List<String> out = new ArrayList<>();
        try (ResultSet rs = st.executeQuery("SELECT name FROM sqlite_master WHERE type = 'table' "
                + "AND name NOT LIKE 'sqlite_%' ORDER BY name")) {
            while (rs.next()) {
                out.add(rs.getString(1));
            }
        }
        return out;
    }

    @Test
    void theHistoricalI1B2RowsOfTheV003FixtureAreKeptRowByRowThroughV005() throws Exception {
        Path f = copyResource("/legacy/i1-b2-v003.dbfixture", V003UpgradeTest.FIXTURE_SHA256, "v003.db");
        List<String> tables;
        Map<String, List<String>> before;
        List<String> migrationsBefore;
        Map<String, String> structureBefore;
        // V003 → V004 pola ruta real de migración (só as catro primeiras migracións).
        try (Connection c = connect(f); Statement st = c.createStatement()) {
            toV004(c);
            assertEquals(4, count(st, "SELECT count(*) FROM snapshot WHERE content_model = 'I1-B2'"));
            assertEquals(0, count(st, "SELECT count(*) FROM snapshot WHERE content_model <> 'I1-B2'"));
            tables = new ArrayList<>(allTables(st));
            tables.remove("schema_migration");
            before = exactRows(st, tables);
            migrationsBefore = exactRows(st, List.of("schema_migration")).values().iterator().next();
            structureBefore = structure(st);
            assertEquals(List.of(), foreignKeyCheck(st));
            assertTrue(before.values().stream().mapToInt(List::size).sum() > 0);
        }

        // V004 → V005 pola ruta real (SqliteDatabase.open → MigrationRunner).
        try (SqliteDatabase db = SqliteDatabase.open(f, DataOrigin.SYNTHETIC); Statement st = db.connection().createStatement()) {
            assertTrue(MigrationRunner.verify(db.connection()).isEmpty());
            List<String> tablesAfter = new ArrayList<>(allTables(st));
            tablesAfter.remove("schema_migration");
            assertEquals(tables, tablesAfter, "V005 non engade nin retira táboas");
            // A clave inclúe a lista de columnas: V005 non engade columnas e calquera cambio delas faría fallar.
            Map<String, List<String>> after = exactRows(st, tablesAfter);
            assertEquals(before.keySet(), after.keySet(), "mesmas táboas e columnas");
            for (String t : before.keySet()) {
                assertEquals(before.get(t), after.get(t), "filas de " + t);
            }
            // schema_migration: as catro filas de V001–V004 intactas e unha soa fila nova, a de V005.
            List<String> migrationsAfter = exactRows(st, List.of("schema_migration")).values().iterator().next();
            assertTrue(migrationsAfter.containsAll(migrationsBefore));
            assertEquals(migrationsBefore.size() + 1, migrationsAfter.size());
            assertEquals(1, count(st, "SELECT count(*) FROM schema_migration WHERE version = 5"));
            // Relacións: mesmas claves foráneas declaradas e ningunha rota.
            assertEquals(structureBefore, structure(st));
            assertEquals(List.of(), foreignKeyCheck(st));
            assertEquals("ok", integrityCheck(st));
        }
    }

    /** Proba do comparador: detecta cada tipo de diferenza que debe detectar M-1. */
    @Test
    void theExactRowComparisonDetectsEveryKindOfDifference() throws Exception {
        Path f = dir.resolve("probe.db");
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + f); Statement st = c.createStatement()) {
            st.execute("CREATE TABLE probe (k INTEGER, t TEXT, b BLOB, n)");
            String base = "INSERT INTO probe VALUES (1, NULL, X'0001', 1), (2, '', X'', 'a,b'), (3, 'x''y', NULL, 2)";
            st.executeUpdate(base);
            Map<String, List<String>> reference = exactRows(st, List.of("probe"));
            List<String> variants = List.of(
                    "UPDATE probe SET t = '' WHERE k = 1",               // NULL → baleiro
                    "UPDATE probe SET t = NULL WHERE k = 2",             // baleiro → NULL
                    "UPDATE probe SET t = 'NULL' WHERE k = 1",           // NULL → texto «NULL»
                    "UPDATE probe SET b = X'0002' WHERE k = 1",          // un byte
                    "UPDATE probe SET b = NULL WHERE k = 2",             // BLOB baleiro → NULL
                    "UPDATE probe SET b = '' WHERE k = 2",               // BLOB baleiro → texto baleiro
                    "UPDATE probe SET n = 1.0 WHERE k = 1",              // enteiro → real
                    "UPDATE probe SET n = '1' WHERE k = 1",              // enteiro → texto
                    "UPDATE probe SET k = 4 WHERE k = 3",                // clave (relación) cambiada
                    "UPDATE probe SET t = 'x', n = 'y''' WHERE k = 3",   // separadores dentro dos valores
                    "DELETE FROM probe WHERE k = 3",                     // fila perdida
                    "INSERT INTO probe VALUES (1, NULL, X'0001', 1)");   // fila duplicada
            for (String change : variants) {
                st.executeUpdate(change);
                assertFalse(reference.equals(exactRows(st, List.of("probe"))), "non detectado: " + change);
                st.executeUpdate("DELETE FROM probe");
                st.executeUpdate(base);
                assertEquals(reference, exactRows(st, List.of("probe")));
            }

            // Bytes de TEXT despois dun NUL, TEXT con UTF-8 non válido, precisión REAL e INTEGER fronte a BLOB.
            st.executeUpdate("DELETE FROM probe");
            String bytesBase = "INSERT INTO probe VALUES (5, 'ab' || char(0) || 'c', NULL, 0.1 + 0.2), "
                    + "(6, CAST(X'80' AS TEXT), NULL, 1)";
            st.executeUpdate(bytesBase);
            Map<String, List<String>> bytesReference = exactRows(st, List.of("probe"));
            assertEquals(List.of("integer:35,text:61620063,null:,real:3.000000000000000445e-01",
                            "integer:36,text:80,null:,integer:31"),
                    bytesReference.get("probe[k, t, b, n]"));
            List<String> bytesVariants = List.of(
                    "UPDATE probe SET t = 'ab' || char(0) || 'd' WHERE k = 5", // byte despois dun NUL
                    "UPDATE probe SET t = 'ab' WHERE k = 5",                   // TEXT truncado no NUL
                    "UPDATE probe SET t = CAST(X'81' AS TEXT) WHERE k = 6",    // UTF-8 non válido distinto
                    "UPDATE probe SET n = 0.3 WHERE k = 5",                    // REAL próximo
                    "UPDATE probe SET n = X'31' WHERE k = 6");                 // INTEGER 1 → BLOB «1»
            for (String change : bytesVariants) {
                st.executeUpdate(change);
                assertFalse(bytesReference.equals(exactRows(st, List.of("probe"))), "non detectado: " + change);
                st.executeUpdate("DELETE FROM probe");
                st.executeUpdate(bytesBase);
                assertEquals(bytesReference, exactRows(st, List.of("probe")));
            }

            // REAL contiguo: 1.0 → 1.0000000000000002 (1 ULP) e volta a 1.0.
            st.executeUpdate("DELETE FROM probe");
            st.executeUpdate("INSERT INTO probe VALUES (8, NULL, NULL, 1.0)");
            Map<String, List<String>> one = exactRows(st, List.of("probe"));
            st.executeUpdate("UPDATE probe SET n = 1.0000000000000002 WHERE k = 8");
            assertEquals(1, count(st, "SELECT count(*) FROM probe WHERE typeof(n) = 'real' AND n > 1.0"));
            assertFalse(one.equals(exactRows(st, List.of("probe"))), "non detectado: 1.0 → 1.0000000000000002");
            st.executeUpdate("UPDATE probe SET n = 1.0 WHERE k = 8");
            assertEquals(one, exactRows(st, List.of("probe")));

            // Limitación documentada: SQLite considera iguais -0.0 e 0.0 e o comparador tamén.
            st.executeUpdate("DELETE FROM probe");
            st.executeUpdate("INSERT INTO probe VALUES (7, NULL, NULL, 0.0)");
            Map<String, List<String>> zero = exactRows(st, List.of("probe"));
            st.executeUpdate("UPDATE probe SET n = -0.0");
            assertEquals(1, count(st, "SELECT count(*) FROM probe WHERE typeof(n) = 'real' AND n = 0.0"));
            assertEquals(zero, exactRows(st, List.of("probe")));
        }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // M-5, M-6

    @Test
    void aV005ThatFailsMidwayIsRolledBackCompletely() throws Exception {
        Path f = v004Fixture();
        try (Connection c = connect(f); Statement st = c.createStatement()) {
            Map<String, List<String>> rows = dump(st);
            Map<String, String> triggers = sqlOf(st, "trigger");
            Map<String, String> tables = sqlOf(st, "table");
            Map<String, String> structure = structure(st);
            List<String> broken = new ArrayList<>(MigrationRunner.MIGRATIONS.subList(0, 4));
            broken.add("/db/test-migration/V005__fails_midway.sql");
            PersistenceException e = assertThrows(PersistenceException.class, () -> MigrationRunner.migrate(c, broken));
            assertEquals("MIGRATION", e.rule());
            assertEquals(4, count(st, "SELECT count(*) FROM schema_migration"));
            assertEquals(rows, dump(st), "as filas debían quedar iguais");
            assertEquals(triggers, sqlOf(st, "trigger"), "os DROP TRIGGER debían desfacerse");
            assertEquals(tables, sqlOf(st, "table"), "a táboa borrada debía volver e a nova desaparecer");
            assertEquals(structure, structure(st));
            assertTrue(MigrationRunner.foreignKeysOn(c), "as claves foráneas deben restaurarse tras o fallo");
            assertTrue(c.getAutoCommit());
            assertEquals(List.of(), foreignKeyCheck(st));
            assertEquals("ok", integrityCheck(st));
        }
        // A base segue íntegra e pode migrar coa V005 real.
        try (SqliteDatabase db = SqliteDatabase.open(f, DataOrigin.SYNTHETIC)) {
            assertTrue(MigrationRunner.verify(db.connection()).isEmpty());
            assertSnapshotsLoadWithTheirHashes(db);
        }
    }

    @Test
    void aV005ThatBreaksForeignKeysIsNotCommitted() throws Exception {
        Path f = v004Fixture();
        try (Connection c = connect(f); Statement st = c.createStatement()) {
            Map<String, List<String>> rows = dump(st);
            List<String> broken = new ArrayList<>(MigrationRunner.MIGRATIONS.subList(0, 4));
            broken.add("/db/test-migration/V005__breaks_foreign_keys.sql");
            PersistenceException e = assertThrows(PersistenceException.class, () -> MigrationRunner.migrate(c, broken));
            assertEquals("MIGRATION", e.rule());
            assertTrue(e.getMessage().contains("claves foráneas rotas"), e.getMessage());
            assertFalse(sqlOf(st, "table").containsKey("step_probe"));
            assertEquals(4, count(st, "SELECT count(*) FROM schema_migration"));
            assertEquals(rows, dump(st));
            assertEquals(168, sqlOf(st, "trigger").size());
            assertTrue(MigrationRunner.foreignKeysOn(c));
            assertTrue(c.getAutoCommit());
        }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // M-7 e migracións descoñecidas

    @Test
    void aProgramWithFourMigrationsFailsClosedOnAV005Database() throws Exception {
        Path f = dir.resolve("v005.db");
        try (SqliteDatabase db = SqliteDatabase.create(f, DataOrigin.SYNTHETIC)) {
            new SqliteSnapshotRepository(db).save(TestSnapshots.standard("snap-1", "run-1", T));
        }
        try (Connection c = connect(f); Statement st = c.createStatement()) {
            Map<String, List<String>> rows = dump(st);
            Map<String, String> triggers = sqlOf(st, "trigger");
            PersistenceException e = assertThrows(PersistenceException.class,
                    () -> MigrationRunner.migrate(c, MigrationRunner.MIGRATIONS.subList(0, 4)));
            assertEquals("MIGRATION", e.rule());
            assertEquals(rows, dump(st), "un programa anterior non cambia nada");
            assertEquals(triggers, sqlOf(st, "trigger"));
        }
    }

    @Test
    void anUnknownMigrationAfterV005FailsClosed() throws Exception {
        Path f = dir.resolve("u.db");
        try (SqliteDatabase db = SqliteDatabase.create(f, DataOrigin.SYNTHETIC); Statement st = db.connection().createStatement()) {
            st.executeUpdate("INSERT INTO schema_migration VALUES (6, 'V006__future.sql', 'sha256:x', 'now')");
        }
        assertEquals("MIGRATION",
                assertThrows(PersistenceException.class, () -> SqliteDatabase.open(f, DataOrigin.SYNTHETIC)).rule());
        try (Connection c = connect(f); Statement st = c.createStatement()) {
            assertEquals(6, count(st, "SELECT count(*) FROM schema_migration"));
            assertEquals(170, sqlOf(st, "trigger").size());
        }
    }
}
