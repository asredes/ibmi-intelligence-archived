package ibmi.intelligence.persistence.sqlite;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.domain.C5bSnapshots;
import ibmi.intelligence.domain.TestSnapshots;
import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.hash.Sha256;
import ibmi.intelligence.domain.snapshot.ContentModel;
import ibmi.intelligence.domain.snapshot.Snapshot;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Actualización V003 → V004 (C5c) cunha base de datos creada co código anterior a V004 (esquema V003, catro snapshots
 * I1-B2, DATOS SINTÉTICOS). Ver {@code src/test/resources/legacy/README.md}. Comproba que V004 non perde ningunha fila
 * nin byte, que as filas históricas quedan con {@code delivery_report} e {@code attempted_text} nulos e que os
 * snapshots se cargan e verifican como I1-B2 cos seus hashes orixinais, tamén despois de pechar e reabrir.
 */
class V003UpgradeTest {
    static final String FIXTURE_SHA256 = "5d368afcf52a258a7ac29583f5c793e9b961086b6007775279d642810ca38f29";
    static final Instant T = Instant.parse("2026-11-27T10:00:00Z");
    static final List<String> SNAPSHOTS = List.of("v003-standard", "v003-extended", "v003-unconfirmed",
            "v003-empty-artifact");

    @TempDir
    Path dir;
    private Path db;
    private Properties counts;
    private Properties hashes;

    private static Properties properties(String resource) throws Exception {
        Properties p = new Properties();
        try (InputStream in = V003UpgradeTest.class.getResourceAsStream(resource)) {
            p.load(in);
        }
        return p;
    }

    @BeforeEach
    void copyFixture() throws Exception {
        db = dir.resolve("v003.db");
        try (InputStream in = getClass().getResourceAsStream("/legacy/i1-b2-v003.dbfixture")) {
            Files.copy(in, db);
        }
        assertEquals(FIXTURE_SHA256, Sha256.of(Files.readAllBytes(db)).hex(), "o fixture cambiou");
        counts = properties("/legacy/i1-b2-v003.counts.properties");
        hashes = properties("/legacy/i1-b2-v003.hashes.properties");
    }

    /** Bytes de cada artefacto lidos directamente do ficheiro, sen migrar. */
    private Map<String, byte[]> rawArtifacts(Connection c) throws SQLException {
        Map<String, byte[]> out = new TreeMap<>();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT snapshot_id, hash, bytes FROM raw_artifact")) {
            while (rs.next()) {
                byte[] b = rs.getBytes(3);
                out.put(rs.getString(1) + "|" + rs.getString(2), b == null ? new byte[0] : b);
            }
        }
        return out;
    }

    private static long count(Statement st, String sql) throws SQLException {
        try (ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getLong(1);
        }
    }

    @Test
    void theFixtureIsAV003DatabaseWithI1B2Snapshots() throws Exception {
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + db); Statement st = c.createStatement()) {
            assertEquals(3, count(st, "SELECT count(*) FROM schema_migration"));
            assertEquals(0, count(st, "SELECT count(*) FROM sqlite_master WHERE name = 'run_interruption'"));
            assertEquals(4, count(st, "SELECT count(*) FROM snapshot WHERE content_model = 'I1-B2' AND state = 'FINALIZED'"));
            assertEquals(1, count(st, "SELECT count(*) FROM raw_artifact WHERE size = 0"), "o artefacto baleiro");
        }
    }

    @Test
    void upgradeKeepsEveryRowAndByteAndLeavesTheDeliveryOfHistoricalRowsNull() throws Exception {
        Map<String, byte[]> before;
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + db)) {
            before = rawArtifacts(c);
        }
        try (SqliteDatabase d = SqliteDatabase.open(db, DataOrigin.SYNTHETIC); Statement st = d.connection().createStatement()) {
            assertTrue(MigrationRunner.verify(d.connection()).isEmpty(), "V001–V003 coinciden cos checksums previos");
            // Ao abrir aplícanse V004 e, desde C5d-0, V005.
            assertEquals(5, count(st, "SELECT count(*) FROM schema_migration"));
            for (Map.Entry<Object, Object> e : counts.entrySet()) {
                assertEquals(Long.parseLong(e.getValue().toString()), count(st, "SELECT count(*) FROM " + e.getKey()),
                        "filas en " + e.getKey());
            }
            for (String table : List.of("run_interruption", "interruption_parameter", "interruption_assumption",
                    "interruption_object_type")) {
                assertEquals(0, count(st, "SELECT count(*) FROM " + table), table);
            }
            assertEquals(0, count(st, "SELECT count(*) FROM extraction_step "
                    + "WHERE delivery_report IS NOT NULL OR attempted_text IS NOT NULL"));
            assertEquals(4, count(st, "SELECT count(*) FROM snapshot WHERE content_model = 'I1-B2'"));
            Map<String, byte[]> after = rawArtifacts(d.connection());
            assertEquals(before.keySet(), after.keySet());
            for (String k : before.keySet()) {
                assertArrayEquals(before.get(k), after.get(k), "bytes do artefacto " + k);
            }
        }
    }

    @Test
    void historicalSnapshotsLoadAsI1B2WithTheirOriginalHashes() {
        try (SqliteDatabase d = SqliteDatabase.open(db, DataOrigin.SYNTHETIC)) {
            SqliteSnapshotRepository repo = new SqliteSnapshotRepository(d);
            for (String id : SNAPSHOTS) {
                Snapshot s = repo.load(id);
                assertEquals(ContentModel.I1_B2, s.data().contentModel(), id);
                assertEquals(hashes.getProperty(id + ".content"), s.contentHash().toString(), id);
                assertEquals(hashes.getProperty(id + ".manifest"), s.manifestHash().toString(), id);
                assertTrue(new IntegrityChecker(repo).verify(d, id).ok(), id);
            }
            // O contido coincide co dos fixtures históricos (e polo tanto co dos golden I1-B2).
            assertEquals(TestSnapshots.standard("x", "y", T).contentHash(), repo.load("v003-standard").contentHash());
            assertEquals(TestSnapshots.extended("x", "y", T).contentHash(), repo.load("v003-extended").contentHash());
            assertEquals(TestSnapshots.abortedUnconfirmed("x", "y", T).contentHash(),
                    repo.load("v003-unconfirmed").contentHash());
        }
    }

    @Test
    void afterTheUpgradeBothModelsCanBeWrittenAndSurviveReopening() {
        Snapshot b3 = C5bSnapshots.interrupted("snap-i", "run-i", T);
        Snapshot b2 = TestSnapshots.standard("snap-b2", "run-b2", T);
        try (SqliteDatabase d = SqliteDatabase.open(db, DataOrigin.SYNTHETIC)) {
            SqliteSnapshotRepository repo = new SqliteSnapshotRepository(d);
            repo.save(b3);
            repo.save(b2);
        }
        try (SqliteDatabase d = SqliteDatabase.open(db, DataOrigin.SYNTHETIC)) {
            SqliteSnapshotRepository repo = new SqliteSnapshotRepository(d);
            assertEquals(6, repo.list().size());
            assertEquals(b3, repo.load("snap-i"));
            assertEquals(b2, repo.load("snap-b2"));
            for (String id : SNAPSHOTS) {
                assertEquals(hashes.getProperty(id + ".content"), repo.load(id).contentHash().toString(), id);
            }
            IntegrityChecker checker = new IntegrityChecker(repo);
            for (SnapshotSummary s : repo.list()) {
                assertTrue(checker.verify(d, s.snapshotId()).ok(), s.snapshotId());
            }
            assertEquals(List.of("I1-B2", "I1-B2", "I1-B2", "I1-B2", "I1-B2", "I1-B3"),
                    repo.list().stream().map(SnapshotSummary::contentModel).sorted().toList());
        }
    }

    @Test
    void historicalSnapshotsStayImmutableAfterTheUpgrade() throws Exception {
        try (SqliteDatabase d = SqliteDatabase.open(db, DataOrigin.SYNTHETIC); Statement st = d.connection().createStatement()) {
            SqlFixtures.assertRejected(st, "UPDATE snapshot SET content_model = 'I1-B3' WHERE snapshot_id = 'v003-standard'",
                    "B5.4");
            SqlFixtures.assertRejected(st, "UPDATE extraction_step SET delivery_report = 'SENT' "
                    + "WHERE snapshot_id = 'v003-standard' AND execution_kind = 'EXECUTED'", "B5.4");
            SqlFixtures.assertRejected(st, SqlFixtures.interruption("v003-standard", "PROVIDER_FAILURE", "UNDETERMINED",
                    null, null, null), "B5.4", "C5C-MODEL");
        }
    }
}
