package ibmi.intelligence.persistence.sqlite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.domain.TestSnapshots;
import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.hash.Sha256;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * E15 (Etapa C1): {@link IntegrityChecker#scanDatabase} informa dos snapshots persistidos que non chegaron a
 * FINALIZED, sen borralos, reparalos nin tratalos como finalizados. Os snapshots en WRITING créanse aquí con SQL
 * directo (SqlFixtures), porque o repositorio sempre escribe dentro dunha transacción e non os produce.
 */
class IncompleteSnapshotScanTest {
    private static final Instant T = Instant.parse("2026-11-27T10:00:00Z");

    @TempDir
    Path dir;

    /** Base de datos cun snapshot finalizado (snap-1) e un en WRITING (w). */
    private Path withIncomplete() throws SQLException {
        Path f = dir.resolve("syn.db");
        try (SqliteDatabase db = SqliteDatabase.create(f, DataOrigin.SYNTHETIC); Statement st = db.connection().createStatement()) {
            new SqliteSnapshotRepository(db).save(TestSnapshots.standard("snap-1", "run-1", T));
            SqlFixtures.writingSnapshot(st, "w");
        }
        return f;
    }

    private static DatabaseScanReport scan(SqliteDatabase db) {
        return new IntegrityChecker(new SqliteSnapshotRepository(db)).scanDatabase(db);
    }

    private static Map<String, Long> rowCounts(SqliteDatabase db) throws SQLException {
        Map<String, Long> out = new TreeMap<>();
        try (Statement st = db.connection().createStatement();
             ResultSet rs = st.executeQuery("SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%'")) {
            List<String> tables = new java.util.ArrayList<>();
            while (rs.next()) {
                tables.add(rs.getString(1));
            }
            for (String t : tables) {
                try (Statement q = db.connection().createStatement(); ResultSet c = q.executeQuery("SELECT count(*) FROM " + t)) {
                    c.next();
                    out.put(t, c.getLong(1));
                }
            }
        }
        return out;
    }

    private static long totalChanges(SqliteDatabase db) throws SQLException {
        try (Statement st = db.connection().createStatement(); ResultSet rs = st.executeQuery("SELECT total_changes()")) {
            rs.next();
            return rs.getLong(1);
        }
    }

    @Test
    void incompleteSnapshotIsReported() throws SQLException {
        try (SqliteDatabase db = SqliteDatabase.open(withIncomplete(), DataOrigin.SYNTHETIC)) {
            DatabaseScanReport r = scan(db);
            assertEquals(List.of("w"), r.incompleteSnapshots());
            assertEquals(List.of("snap-1"), r.finalizedSnapshots());
            assertFalse(r.noIncompleteSnapshots());
            assertEquals(1, r.findings().size());
            IntegrityReport.Finding f = r.findings().get(0);
            assertEquals("INCOMPLETE_SNAPSHOT", f.code());
            assertTrue(f.detail().contains("o snapshot w está en estado WRITING") && f.detail().contains("non se finalizou"), f.detail());
            // Non afirma abandono.
            assertFalse(f.detail().toLowerCase().contains("abandon"), f.detail());
        }
    }

    @Test
    void finalizedSnapshotsProduceNoFindings() {
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("ok.db"), DataOrigin.SYNTHETIC)) {
            SqliteSnapshotRepository repo = new SqliteSnapshotRepository(db);
            repo.save(TestSnapshots.standard("snap-1", "run-1", T));
            repo.save(TestSnapshots.extended("snap-e", "run-e", T));
            repo.save(TestSnapshots.abortedUnconfirmed("snap-u", "run-u", T));
            DatabaseScanReport r = scan(db);
            assertTrue(r.noIncompleteSnapshots());
            assertTrue(r.findings().isEmpty());
            assertEquals(List.of("snap-1", "snap-e", "snap-u"), r.finalizedSnapshots());
        }
    }

    @Test
    void emptyDatabaseProducesAnEmptyReport() {
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("empty.db"), DataOrigin.SYNTHETIC)) {
            DatabaseScanReport r = scan(db);
            assertTrue(r.finalizedSnapshots().isEmpty() && r.incompleteSnapshots().isEmpty() && r.findings().isEmpty());
        }
    }

    @Test
    void scanDoesNotWriteAnything() throws Exception {
        Path f = withIncomplete();
        // Abrir e pechar unha vez, para comparar só o efecto do exame.
        SqliteDatabase.open(f, DataOrigin.SYNTHETIC).close();
        String before = Sha256.of(Files.readAllBytes(f)).toString();
        Map<String, Long> countsBefore;
        Map<String, Long> countsAfter;
        try (SqliteDatabase db = SqliteDatabase.open(f, DataOrigin.SYNTHETIC)) {
            countsBefore = rowCounts(db);
            long changes = totalChanges(db);
            DatabaseScanReport first = scan(db);
            DatabaseScanReport second = scan(db);
            assertEquals(changes, totalChanges(db), "o exame non debe modificar ningunha fila");
            assertEquals(first, second);
            countsAfter = rowCounts(db);
        }
        assertEquals(countsBefore, countsAfter);
        assertEquals(before, Sha256.of(Files.readAllBytes(f)).toString(), "o ficheiro da base de datos cambiou");
    }

    @Test
    void incompleteSnapshotIsKeptUnchangedAndNotTreatedAsFinalized() throws SQLException {
        try (SqliteDatabase db = SqliteDatabase.open(withIncomplete(), DataOrigin.SYNTHETIC); Statement st = db.connection().createStatement()) {
            SqliteSnapshotRepository repo = new SqliteSnapshotRepository(db);
            scan(db);
            // Segue existindo, en WRITING, coas súas filas.
            try (ResultSet rs = st.executeQuery("SELECT state FROM snapshot WHERE snapshot_id = 'w'")) {
                assertTrue(rs.next());
                assertEquals("WRITING", rs.getString(1));
            }
            try (ResultSet rs = st.executeQuery("SELECT count(*) FROM raw_artifact WHERE snapshot_id = 'w'")) {
                rs.next();
                assertEquals(1, rs.getInt(1));
            }
            // A listaxe e a carga ordinarias non o presentan como válido.
            assertEquals(List.of("snap-1"), repo.list().stream().map(SnapshotSummary::snapshotId).toList());
            // C1-D2: rexéitase polo motivo correcto (B5.4, non finalizado) antes de intentar reconstruír o contido.
            PersistenceException e = assertThrows(PersistenceException.class, () -> repo.load("w"));
            assertEquals("B5.4", e.rule(), e.getMessage());
            assertTrue(e.getMessage().contains("non está finalizado (estado WRITING)"), e.getMessage());
            IntegrityReport v = new IntegrityChecker(repo).verify(db, "w");
            assertTrue(v.has("STATE"), v.findings().toString());
            // O snapshot finalizado segue cargando e verificando.
            assertEquals(TestSnapshots.standard("snap-1", "run-1", T), repo.load("snap-1"));
            assertTrue(new IntegrityChecker(repo).verify(db, "snap-1").ok());
        }
    }
}
