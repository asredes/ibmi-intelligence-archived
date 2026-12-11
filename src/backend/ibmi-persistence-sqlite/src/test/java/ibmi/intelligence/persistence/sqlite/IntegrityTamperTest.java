package ibmi.intelligence.persistence.sqlite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.domain.TestSnapshots;
import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.common.InvariantViolationException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Verificación de integridade. Para simular unha manipulación externa (alguén que edita o ficheiro saltándose a
 * aplicación) bórranse primeiro os triggers afectados: é a única forma de cambiar os datos, e o verificador debe
 * detectalo igualmente polos hashes e as invariantes.
 */
class IntegrityTamperTest {
    @TempDir
    Path dir;

    private SqliteDatabase saved() {
        SqliteDatabase db = SqliteDatabase.create(dir.resolve("syn.db"), DataOrigin.SYNTHETIC);
        new SqliteSnapshotRepository(db).save(TestSnapshots.standard("snap-1", "run-1", Instant.parse("2026-11-27T10:00:00Z")));
        return db;
    }

    private static IntegrityReport verify(SqliteDatabase db) {
        return new IntegrityChecker(new SqliteSnapshotRepository(db)).verify(db, "snap-1");
    }

    @Test
    void freshSnapshotVerifies() {
        try (SqliteDatabase db = saved()) {
            IntegrityReport r = verify(db);
            assertTrue(r.ok(), r.findings().toString());
            assertTrue(r.checks().containsAll(java.util.List.of("SQLITE_INTEGRITY", "MIGRATIONS", "STATE", "ARTIFACT_HASH",
                    "CONTENT_INVARIANTS", "CONTENT_HASH", "MANIFEST", "MANIFEST_HASH")));
        }
    }

    @Test
    void alteredArtifactByteIsDetected() throws SQLException {
        try (SqliteDatabase db = saved(); Statement st = db.connection().createStatement()) {
            st.execute("DROP TRIGGER trg_raw_artifact_no_update");
            st.executeUpdate("UPDATE raw_artifact SET bytes = CAST(replace(CAST(bytes AS TEXT), 'TLIBA', 'TLIBZ') AS BLOB) "
                    + "WHERE snapshot_id = 'snap-1' AND instr(CAST(bytes AS TEXT), 'TLIBA') > 0");
            IntegrityReport r = verify(db);
            assertFalse(r.ok());
            assertTrue(r.has("ARTIFACT_HASH"), r.findings().toString());
            assertThrows(InvariantViolationException.class, () -> new SqliteSnapshotRepository(db).load("snap-1"));
        }
    }

    @Test
    void forgedCoverageIsDetectedByTheDomainInvariants() throws SQLException {
        try (SqliteDatabase db = saved(); Statement st = db.connection().createStatement()) {
            st.execute("DROP TRIGGER trg_coverage_record_no_update");
            int n = st.executeUpdate("UPDATE coverage_record SET state = 'SCOPE_COMPLETE' "
                    + "WHERE snapshot_id = 'snap-1' AND state = 'SCOPE_PARTIAL' AND basis = 'STEP'");
            assertEquals(1, n);
            IntegrityReport r = verify(db);
            assertTrue(r.has("CONTENT_INVARIANTS"), r.findings().toString());
        }
    }

    @Test
    void alteredObservationAttributeIsDetectedByTheContentHash() throws SQLException {
        // OBJNAME non está ligado a ningunha invariante: só o content_hash pode detectar o cambio.
        try (SqliteDatabase db = saved(); Statement st = db.connection().createStatement()) {
            st.execute("DROP TRIGGER trg_object_attribute_no_update");
            int n = st.executeUpdate("UPDATE object_attribute SET raw_value = 'OUTRO' WHERE snapshot_id = 'snap-1' "
                    + "AND column_name = 'OBJNAME' AND step_ordinal = 4 AND row_index = 1");
            assertEquals(1, n);
            IntegrityReport r = verify(db);
            assertTrue(r.has("CONTENT_HASH"), r.findings().toString());
            assertThrows(InvariantViolationException.class, () -> new SqliteSnapshotRepository(db).load("snap-1"));
        }
    }

    @Test
    void alteredCreationDateIsDetectedByInvOi4() throws SQLException {
        try (SqliteDatabase db = saved(); Statement st = db.connection().createStatement()) {
            st.execute("DROP TRIGGER trg_object_attribute_no_update");
            int n = st.executeUpdate("UPDATE object_attribute SET raw_value = 'OUTRO' WHERE snapshot_id = 'snap-1' "
                    + "AND column_name = 'OBJCREATED' AND value_kind = 'PRESENT' AND step_ordinal = 4 AND row_index = 1");
            assertEquals(1, n);
            IntegrityReport r = verify(db);
            assertTrue(r.has("CONTENT_INVARIANTS") && r.findings().toString().contains("INV-OI-4"), r.findings().toString());
        }
    }

    @Test
    void alteredStoredHashIsDetected() throws SQLException {
        try (SqliteDatabase db = saved(); Statement st = db.connection().createStatement()) {
            st.execute("DROP TRIGGER trg_snapshot_only_finalize");
            st.executeUpdate("UPDATE snapshot SET manifest_hash = "
                    + "'sha256:0000000000000000000000000000000000000000000000000000000000000000' WHERE snapshot_id = 'snap-1'");
            IntegrityReport r = verify(db);
            assertTrue(r.has("MANIFEST_HASH"), r.findings().toString());
        }
    }

    @Test
    void missingSnapshotIsReported() {
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("empty.db"), DataOrigin.SYNTHETIC)) {
            IntegrityReport r = new IntegrityChecker(new SqliteSnapshotRepository(db)).verify(db, "none");
            assertTrue(r.has("STATE"));
        }
    }
}
