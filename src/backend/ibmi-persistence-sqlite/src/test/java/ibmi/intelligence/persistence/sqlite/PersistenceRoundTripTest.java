package ibmi.intelligence.persistence.sqlite;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.domain.TestSnapshots;
import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.coverage.CoverageScope;
import ibmi.intelligence.domain.extraction.ExtractionCapability;
import ibmi.intelligence.domain.extraction.StepOutcome;
import ibmi.intelligence.domain.query.AbsenceAnswer;
import ibmi.intelligence.domain.query.InventoryQuery;
import ibmi.intelligence.domain.snapshot.RawArtifact;
import ibmi.intelligence.domain.snapshot.Snapshot;
import ibmi.intelligence.domain.snapshot.SnapshotBuilder;
import ibmi.intelligence.domain.snapshot.SnapshotCanonicalForm;
import ibmi.intelligence.domain.system.IdentityCheckStatus;
import java.nio.file.Path;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Gardado e recuperación sen perda, rollback e reproducibilidade a través da persistencia. */
class PersistenceRoundTripTest {
    private static final Instant T = Instant.parse("2026-11-27T10:00:00Z");

    @TempDir
    Path dir;

    static Stream<Snapshot> fixtures() {
        return Stream.of(TestSnapshots.standard("snap-1", "run-1", T), TestSnapshots.extended("snap-e", "run-e", T),
                TestSnapshots.abortedUnconfirmed("snap-u", "run-u", T));
    }

    @ParameterizedTest
    @MethodSource("fixtures")
    void savedSnapshotIsRecoveredExactly(Snapshot original) {
        Path f = dir.resolve("syn.db");
        try (SqliteDatabase db = SqliteDatabase.create(f, DataOrigin.SYNTHETIC)) {
            new SqliteSnapshotRepository(db).save(original);
        }
        // Reabrir nunha conexión nova para non ler nada en memoria.
        try (SqliteDatabase db = SqliteDatabase.open(f, DataOrigin.SYNTHETIC)) {
            SqliteSnapshotRepository repo = new SqliteSnapshotRepository(db);
            Snapshot loaded = repo.load(original.snapshotId());
            assertEquals(original, loaded);
            assertEquals(original.data(), loaded.data());
            assertEquals(original.contentHash(), loaded.contentHash());
            assertEquals(original.manifestJson(), loaded.manifestJson());
            assertEquals(original.manifestHash(), loaded.manifestHash());
            assertEquals(SnapshotCanonicalForm.contentJson(original.data()), SnapshotCanonicalForm.contentJson(loaded.data()));
            for (int i = 0; i < original.data().artifacts().size(); i++) {
                assertArrayEquals(original.data().artifacts().get(i).bytes(), loaded.data().artifacts().get(i).bytes());
            }
            assertTrue(new IntegrityChecker(repo).verify(db, original.snapshotId()).ok());
            assertEquals(SnapshotCanonicalForm.CONTENT_MODEL, repo.list().get(0).contentModel());
        }
    }

    @Test
    void unconfirmedIdentityIsPersistedAsSuch() {
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("syn.db"), DataOrigin.SYNTHETIC)) {
            SqliteSnapshotRepository repo = new SqliteSnapshotRepository(db);
            repo.save(TestSnapshots.abortedUnconfirmed("snap-u", "run-u", T));
            assertEquals("UNCONFIRMED", repo.list().get(0).identityStatus());
            assertEquals(IdentityCheckStatus.UNCONFIRMED, repo.load("snap-u").data().identityCheck().status());
        }
    }

    @Test
    void emptyArtifactRoundTrips() {
        // E4 da auditoría, agora como test.
        SnapshotBuilder b = TestSnapshots.standardBuilder("snap-0", "run-0", T);
        RawArtifact empty = RawArtifact.of("text/plain", new byte[0]);
        b.artifact(empty).step(TestSnapshots.step(7, ExtractionCapability.OBJECT_INVENTORY, CoverageScope.library("TLIBA"),
                TestSnapshots.executed(empty, StepOutcome.FAILED, null, List.of(), T)));
        Snapshot s = b.build();
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("syn.db"), DataOrigin.SYNTHETIC)) {
            SqliteSnapshotRepository repo = new SqliteSnapshotRepository(db);
            repo.save(s);
            assertEquals(s, repo.load("snap-0"));
            assertTrue(new IntegrityChecker(repo).verify(db, "snap-0").ok());
        }
    }

    @Test
    void e5FailureHalfwayThroughSaveRollsBackEverything() throws Exception {
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("syn.db"), DataOrigin.SYNTHETIC)) {
            SqliteSnapshotRepository repo = new SqliteSnapshotRepository(db);
            repo.save(TestSnapshots.standard("snap-A", "run-1", T));
            // Mesmo run_id: falla na segunda táboa (extraction_run), xa insertada a fila de snapshot.
            PersistenceException e = assertThrows(PersistenceException.class,
                    () -> repo.save(TestSnapshots.standard("snap-B", "run-1", T)));
            assertEquals("SQLITE", e.rule());
            assertFalse(repo.exists("snap-B"));
            assertTrue(db.connection().getAutoCommit());
            try (Statement st = db.connection().createStatement();
                 ResultSet rs = st.executeQuery("SELECT count(*) FROM evidence WHERE snapshot_id = 'snap-B'")) {
                rs.next();
                assertEquals(0, rs.getInt(1));
            }
            assertTrue(new IntegrityChecker(repo).verify(db, "snap-A").ok());
            assertEquals(1, repo.list().size());
            // A base de datos segue sendo utilizable despois do rollback.
            repo.save(TestSnapshots.standard("snap-C", "run-3", T));
            assertEquals(2, repo.list().size());
        }
    }

    @Test
    void absenceQueriesGiveTheSameAnswersAfterReload() {
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("syn.db"), DataOrigin.SYNTHETIC)) {
            SqliteSnapshotRepository repo = new SqliteSnapshotRepository(db);
            repo.save(TestSnapshots.standard("snap-1", "run-1", T));
            repo.save(TestSnapshots.extended("snap-e", "run-e", T));
            InventoryQuery q = new InventoryQuery(repo.load("snap-1").data());
            assertEquals(AbsenceAnswer.PRESENT, q.findObject("TLIBA", "PGM001", "*PGM").answer());
            assertEquals(AbsenceAnswer.ABSENT, q.findObject("TLIBA", "PGMQ", "*PGM").answer());
            assertEquals(AbsenceAnswer.UNKNOWN, q.findObject("TLIBB", "PGMQ", "*PGM").answer());
            assertEquals(AbsenceAnswer.UNKNOWN, q.findObject("TLIBX", "PGMQ", "*PGM").answer());
            InventoryQuery e = new InventoryQuery(repo.load("snap-e").data());
            assertEquals("TYPES_NOT_COVERED", e.findObject("TLIBA", "FILE01", "*FILE").reason());
            assertEquals(AbsenceAnswer.ABSENT, e.findObject("TLIBA", "PGMQ", "*PGM").answer());
        }
    }

    @Test
    void equivalentRunsKeepEqualContentHashAndDifferentManifestHashInStorage() {
        Snapshot a = TestSnapshots.standard("snap-A", "run-A", T);
        Snapshot b = TestSnapshots.standard("snap-B", "run-B", T.plusSeconds(86_400));
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("syn.db"), DataOrigin.SYNTHETIC)) {
            SqliteSnapshotRepository repo = new SqliteSnapshotRepository(db);
            repo.save(a);
            repo.save(b);
            List<SnapshotSummary> list = repo.list();
            assertEquals(List.of("snap-A", "snap-B"), list.stream().map(SnapshotSummary::snapshotId).toList());
            assertEquals(list.get(0).contentHash(), list.get(1).contentHash());
            assertNotEquals(list.get(0).manifestHash(), list.get(1).manifestHash());
            assertEquals(repo.load("snap-A").contentHash(), repo.load("snap-B").contentHash());
        }
    }

    @Test
    void savingTheSameSnapshotTwiceIsRejected() {
        Snapshot s = TestSnapshots.standard("snap-1", "run-1", T);
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("syn.db"), DataOrigin.SYNTHETIC)) {
            SqliteSnapshotRepository repo = new SqliteSnapshotRepository(db);
            repo.save(s);
            PersistenceException e = assertThrows(PersistenceException.class, () -> repo.save(s));
            assertEquals("B5.4", e.rule());
        }
    }

    @Test
    void loadingAMissingSnapshotFails() {
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("syn.db"), DataOrigin.SYNTHETIC)) {
            assertThrows(PersistenceException.class, () -> new SqliteSnapshotRepository(db).load("none"));
        }
    }
}
