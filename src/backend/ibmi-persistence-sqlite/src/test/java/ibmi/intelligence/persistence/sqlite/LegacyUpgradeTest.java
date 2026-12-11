package ibmi.intelligence.persistence.sqlite;

import static ibmi.intelligence.persistence.sqlite.SqlFixtures.assertRejected;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.domain.TestSnapshots;
import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.hash.Sha256;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Instant;
import java.util.Map;
import java.util.Properties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Actualización desde unha base de datos creada co código da Etapa B (esquema V002, modelo I1-B1, DATOS SINTÉTICOS).
 * Ver {@code src/test/resources/legacy/README.md}. Comproba que V003 non perde ningunha fila nin byte, que os
 * checksums de V001/V002 rexistrados polo código anterior seguen coincidindo, e que o snapshot I1-B1 se rexeita
 * explicitamente en vez de reinterpretarse.
 */
class LegacyUpgradeTest {
    private static final String FIXTURE_SHA256 = "ee56d39e08c49dd8136c4749d73563eecca6808b062400573321fc063b958b0e";

    @TempDir
    Path dir;
    private Path db;
    private Properties counts;

    @BeforeEach
    void copyFixture() throws Exception {
        db = dir.resolve("legacy.db");
        try (InputStream in = getClass().getResourceAsStream("/legacy/i1-b1-v002.dbfixture")) {
            Files.copy(in, db);
        }
        assertEquals(FIXTURE_SHA256, Sha256.of(Files.readAllBytes(db)).hex(), "o fixture cambiou");
        counts = new Properties();
        try (InputStream in = getClass().getResourceAsStream("/legacy/i1-b1-v002.counts.properties")) {
            counts.load(in);
        }
    }

    @Test
    void upgradeKeepsEveryRowAndByte() throws Exception {
        try (SqliteDatabase d = SqliteDatabase.open(db, DataOrigin.SYNTHETIC); Statement st = d.connection().createStatement()) {
            assertTrue(MigrationRunner.verify(d.connection()).isEmpty(), "V001/V002 deben coincidir cos checksums previos");
            for (Map.Entry<Object, Object> e : counts.entrySet()) {
                try (ResultSet rs = st.executeQuery("SELECT count(*) FROM " + e.getKey())) {
                    rs.next();
                    assertEquals(Long.parseLong(e.getValue().toString()), rs.getLong(1), "filas en " + e.getKey());
                }
            }
            try (ResultSet rs = st.executeQuery("SELECT content_model, state, identity_status FROM snapshot")) {
                rs.next();
                assertEquals("I1-B1", rs.getString(1));
                assertEquals("FINALIZED", rs.getString(2));
                assertEquals("MATCH", rs.getString(3));
            }
            try (ResultSet rs = st.executeQuery("PRAGMA foreign_key_check")) {
                assertFalse(rs.next(), "claves foráneas rotas despois da migración");
            }
            assertTrue(MigrationRunner.foreignKeysOn(d.connection()));
        }
    }

    @Test
    void legacySnapshotIsListedButNotReinterpreted() {
        try (SqliteDatabase d = SqliteDatabase.open(db, DataOrigin.SYNTHETIC)) {
            SqliteSnapshotRepository repo = new SqliteSnapshotRepository(d);
            assertEquals("I1-B1", repo.list().get(0).contentModel());
            PersistenceException e = assertThrows(PersistenceException.class, () -> repo.load("legacy-snap-1"));
            assertEquals("MODEL", e.rule());
            IntegrityReport r = new IntegrityChecker(repo).verify(d, "legacy-snap-1");
            assertTrue(r.has("MODEL_VERSION"), r.findings().toString());
            assertFalse(r.has("ARTIFACT_HASH"), "os bytes previos deben seguir verificando");
            assertFalse(r.has("SQLITE_INTEGRITY"));
            assertFalse(r.has("MIGRATIONS"));
        }
    }

    @Test
    void legacySnapshotStaysImmutableAfterUpgrade() throws Exception {
        try (SqliteDatabase d = SqliteDatabase.open(db, DataOrigin.SYNTHETIC); Statement st = d.connection().createStatement()) {
            assertRejected(st, "UPDATE snapshot SET content_model = 'I1-B2'", "B5.4");
            assertRejected(st, "DELETE FROM raw_artifact", "B5.4");
            assertRejected(st, "INSERT OR REPLACE INTO snapshot (snapshot_id, state, data_origin, content_model, content_hash, "
                    + "manifest_hash, manifest_json, canon_rule, manifest_rule, identity_status, has_system_profile) "
                    + "VALUES ('legacy-snap-1', 'WRITING', 'SYNTHETIC', 'I1-B2', 'x', 'y', '{}', 'c', 'm', 'MATCH', 0)", "G-1");
        }
    }

    @Test
    void upgradedDatabaseAcceptsNewSnapshots() {
        try (SqliteDatabase d = SqliteDatabase.open(db, DataOrigin.SYNTHETIC)) {
            SqliteSnapshotRepository repo = new SqliteSnapshotRepository(d);
            var s = TestSnapshots.standard("snap-new", "run-new", Instant.parse("2026-11-27T12:00:00Z"));
            repo.save(s);
            assertEquals(s, repo.load("snap-new"));
            assertTrue(new IntegrityChecker(repo).verify(d, "snap-new").ok());
            assertEquals(2, repo.list().size());
        }
    }
}
