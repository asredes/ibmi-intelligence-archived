package ibmi.intelligence.persistence.sqlite;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.domain.C5bSnapshots;
import ibmi.intelligence.domain.TestSnapshots;
import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.coverage.CoverageScope;
import ibmi.intelligence.domain.coverage.ObjectTypeSelection;
import ibmi.intelligence.domain.extraction.DeliveryReport;
import ibmi.intelligence.domain.extraction.ExtractionCapability;
import ibmi.intelligence.domain.extraction.InterruptionCause;
import ibmi.intelligence.domain.extraction.RunInterruption;
import ibmi.intelligence.domain.extraction.RunState;
import ibmi.intelligence.domain.hash.Sha256;
import ibmi.intelligence.domain.snapshot.ContentModel;
import ibmi.intelligence.domain.snapshot.RawArtifact;
import ibmi.intelligence.domain.snapshot.Snapshot;
import ibmi.intelligence.domain.snapshot.SnapshotBuilder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Persistencia do modelo I1-B3 con V004 (C5c): ida e volta cos mesmos hashes, filas gardadas para a entrega declarada e
 * a interrupción, artefacto ausente fronte a baleiro, atomicidade e reapertura. DATOS SINTÉTICOS.
 */
class I1B3PersistenceTest {
    static final Instant T = Instant.parse("2026-11-27T10:00:00Z");

    @TempDir
    Path dir;

    /** Fixtures I1-B3: sen interrupción, coa entrega non-SENT e con interrupcións de todas as causas. */
    static Map<String, Snapshot> fixtures() {
        Map<String, Snapshot> m = new LinkedHashMap<>();
        m.put("snap-b3", TestSnapshots.standardBuilder("snap-b3", "run-b3", T, ContentModel.I1_B3).build());
        m.put("snap-c5b-d", C5bSnapshots.delivery("snap-c5b-d", "run-c5b-d", T));
        m.put("snap-c5b-i", C5bSnapshots.interrupted("snap-c5b-i", "run-c5b-i", T));
        m.put("snap-c5b-n", C5bSnapshots.notPreserved("snap-c5b-n", "run-c5b-n", T));
        m.put("snap-ns", C5bSnapshots.notSentEmptyArtifact("snap-ns", "run-ns", T));
        m.put("snap-un", C5bSnapshots.undeterminedPartialBytes("snap-un", "run-un", T));
        m.put("snap-pf", C5bSnapshots.withoutResponse("snap-pf", "run-pf", T, InterruptionCause.PROVIDER_FAILURE));
        m.put("snap-cs", C5bSnapshots.withoutResponse("snap-cs", "run-cs", T, InterruptionCause.PROVIDER_CANNOT_SERVE));
        m.put("snap-list", listInterrupted("snap-list", "run-list"));
        return m;
    }

    /** Tipos pedidos pola interrupción LIST, na orde (non ordenada) en que se declaran. */
    static final List<String> LIST_TYPES_DECLARED = List.of("*PGM", "*FILE", "*DTAARA");

    /**
     * Listaxe de obxectos de TLIBB interrompida cunha selección parcial (LIST) de tres tipos: resposta non
     * representable, SENT, cos supostos da orixe e os bytes recibidos (A-01 da auditoría C5c).
     */
    static Snapshot listInterrupted(String snapshotId, String runId) {
        ObjectTypeSelection types = new ObjectTypeSelection(false, LIST_TYPES_DECLARED);
        TreeMap<String, String> params = new TreeMap<>();
        params.put("library", "TLIBB");
        params.put("types", types.key());
        RunInterruption pending = new RunInterruption(2, "TEST_OP_OBJECT_INVENTORY", ExtractionCapability.OBJECT_INVENTORY,
                CoverageScope.library("TLIBB"), types, params, List.of(), InterruptionCause.UNREPRESENTABLE_RESPONSE,
                "ASSUMPTION_CONFLICT", "TEST-CLASSIFY-V1", DeliveryReport.SENT, "SELECT ... TLIBB (sintético)", null,
                "SINTÉTICO: listaxe parcial interrompida", null);
        return C5bSnapshots.interruptedAfterLibraries(snapshotId, runId, T, pending, List.of(C5bSnapshots.SOURCE_NEW),
                RawArtifact.of("application/json", C5bSnapshots.R2_RESPONSE.getBytes(StandardCharsets.UTF_8)));
    }

    private static Map<String, Object> one(SqliteSnapshotRepository repo, String sql, Object... args) {
        List<Map<String, Object>> r = repo.rows(sql, args);
        assertEquals(1, r.size(), sql);
        return r.get(0);
    }

    private static long count(SqliteDatabase db, String sql) throws SQLException {
        try (Statement st = db.connection().createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getLong(1);
        }
    }

    @Test
    void everyI1B3FixtureRoundTripsWithTheSameHashesAndVerifies() {
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("syn.db"), DataOrigin.SYNTHETIC)) {
            SqliteSnapshotRepository repo = new SqliteSnapshotRepository(db);
            for (Map.Entry<String, Snapshot> e : fixtures().entrySet()) {
                Snapshot s = e.getValue();
                assertEquals(ContentModel.I1_B3, s.data().contentModel(), e.getKey());
                repo.save(s);
                Snapshot back = repo.load(e.getKey());
                assertEquals(s, back, e.getKey());
                assertEquals(s.contentHash(), back.contentHash(), e.getKey());
                assertEquals(s.manifestHash(), back.manifestHash(), e.getKey());
                assertEquals(ContentModel.I1_B3, back.data().contentModel(), e.getKey());
                assertEquals(s.data().interruption(), back.data().interruption(), e.getKey());
                assertTrue(new IntegrityChecker(repo).verify(db, e.getKey()).ok(), e.getKey());
                assertEquals("I1-B3", repo.contentModel(e.getKey()).orElseThrow());
            }
        }
    }

    @Test
    void theI1B3GoldenFixturesKeepTheirGoldenHashesAfterReload() {
        // Os mesmos valores que C5bCanonicalGoldenTest (tests/golden/stage-c5b/).
        Map<String, String[]> golden = Map.of(
                "snap-c5b-d", new String[] {"sha256:59d34631c26a38ec3cf61532c0d8052b1c92e7556cff76abfd27a5c09a2ed361",
                        "sha256:7dbc42c073c742cd4b374e663b8b7521343701d6953b587d87580ffb46069a8e"},
                "snap-c5b-i", new String[] {"sha256:f5bb98ffdffda387f8d8e487b948cf761dd7497d506f11bc3fe69c64adf6e4e3",
                        "sha256:65bceade77d3df9cabd7dfc4c60c49b51c37541c729babebd6bfe458cd5aef81"},
                "snap-c5b-n", new String[] {"sha256:2d61d57e2efe422bdc9868be492da233fbce7538776aa5c52db3d6a34132b568",
                        "sha256:8618ea719c2c92a19315c11fde84876eee0fd8c59238c8699434853603ce10e4"});
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("syn.db"), DataOrigin.SYNTHETIC)) {
            SqliteSnapshotRepository repo = new SqliteSnapshotRepository(db);
            Map<String, Snapshot> f = fixtures();
            for (String id : golden.keySet()) {
                repo.save(f.get(id));
            }
            for (Map.Entry<String, String[]> e : golden.entrySet()) {
                Snapshot back = repo.load(e.getKey());
                assertEquals(e.getValue()[0], back.contentHash().toString(), e.getKey());
                assertEquals(e.getValue()[1], back.manifestHash().toString(), e.getKey());
            }
        }
    }

    @Test
    void theStoredStepsKeepTheDeclaredDelivery() {
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("syn.db"), DataOrigin.SYNTHETIC)) {
            SqliteSnapshotRepository repo = new SqliteSnapshotRepository(db);
            repo.save(fixtures().get("snap-c5b-d"));
            List<String> rows = new ArrayList<>();
            for (Map<String, Object> m : repo.rows("SELECT ordinal, delivery_report, sent_text, attempted_text, outcome, "
                    + "sql_state FROM extraction_step WHERE snapshot_id = 'snap-c5b-d' ORDER BY ordinal")) {
                rows.add(m.get("ordinal") + ":" + m.get("delivery_report") + ":" + m.get("sent_text") + ":"
                        + m.get("attempted_text") + ":" + m.get("outcome") + ":" + m.get("sql_state"));
            }
            assertEquals(List.of(
                    "1:SENT:SELECT ... (sintético):null:COMPLETED:00000",
                    "2:SENT:SELECT ... (sintético):null:COMPLETED:00000",
                    "3:NOT_SENT:null:SELECT ... TLIBA (sintético):FAILED:null",
                    "4:UNDETERMINED:null:SELECT ... TLIBB (sintético):FAILED:null"), rows);
            assertTrue(repo.rows("SELECT 1 FROM run_interruption WHERE snapshot_id = 'snap-c5b-d'").isEmpty());
        }
    }

    @Test
    void theStoredInterruptionRebuildsTheModelAndKeepsTheExactBytes() {
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("syn.db"), DataOrigin.SYNTHETIC)) {
            SqliteSnapshotRepository repo = new SqliteSnapshotRepository(db);
            Snapshot s = fixtures().get("snap-c5b-i");
            repo.save(s);
            Map<String, Object> r = one(repo, "SELECT * FROM run_interruption WHERE snapshot_id = 'snap-c5b-i'");
            assertEquals(3, ((Number) r.get("after_ordinal")).intValue());
            assertEquals("OBJECT_INVENTORY", r.get("capability"));
            assertEquals("LIBRARY", r.get("scope_kind"));
            assertEquals("TLIBB", r.get("scope_library"));
            assertEquals("ALL", r.get("object_type_selection"));
            assertEquals("UNREPRESENTABLE_RESPONSE", r.get("cause"));
            assertEquals("SENT", r.get("delivery_report"));
            assertNull(r.get("attempted_text"));
            String hash = s.data().interruption().artifactHash().toString();
            assertEquals(hash, r.get("artifact_hash"));
            assertEquals(List.of("library=TLIBB", "types=ALL"), repo.rows("SELECT key, value FROM interruption_parameter "
                    + "WHERE snapshot_id = 'snap-c5b-i' ORDER BY key").stream()
                    .map(m -> m.get("key") + "=" + m.get("value")).toList());
            assertEquals(List.of("PV-TEST-01", "PV-TEST-R2"), repo.rows("SELECT assumption_id FROM interruption_assumption "
                    + "WHERE snapshot_id = 'snap-c5b-i' ORDER BY assumption_id").stream()
                    .map(m -> m.get("assumption_id").toString()).toList());
            assertTrue(repo.rows("SELECT 1 FROM interruption_object_type WHERE snapshot_id = 'snap-c5b-i'").isEmpty());
            byte[] stored = (byte[]) one(repo, "SELECT bytes FROM raw_artifact WHERE snapshot_id = 'snap-c5b-i' AND hash = ?",
                    hash).get("bytes");
            assertArrayEquals(C5bSnapshots.R2_RESPONSE.getBytes(StandardCharsets.UTF_8), stored);
            assertEquals(hash, Sha256.of(stored).toString());
            // O diagnóstico de conflito e o de abstención gárdanse sen ordinal.
            assertEquals(2, repo.rows("SELECT 1 FROM diagnostic WHERE snapshot_id = 'snap-c5b-i' AND step_ordinal IS NULL").size());
        }
    }

    @Test
    void aListObjectTypeSelectionOfAnInterruptionSurvivesSaveAndLoad() {
        Path f = dir.resolve("syn.db");
        Snapshot s = listInterrupted("snap-list", "run-list");
        ObjectTypeSelection original = s.data().interruption().objectTypes();
        // Precondición: o contrato garda os tipos ordenados e sen duplicados (a orde canónica forma parte do valor).
        assertFalse(original.all());
        assertEquals(List.of("*DTAARA", "*FILE", "*PGM"), original.types());
        try (SqliteDatabase db = SqliteDatabase.create(f, DataOrigin.SYNTHETIC)) {
            SqliteSnapshotRepository repo = new SqliteSnapshotRepository(db);
            repo.save(s);
            // Filas gardadas: LIST na interrupción e un tipo por fila en interruption_object_type.
            assertEquals("LIST", one(repo, "SELECT object_type_selection FROM run_interruption "
                    + "WHERE snapshot_id = 'snap-list'").get("object_type_selection"));
            assertEquals(List.of("*DTAARA", "*FILE", "*PGM"), repo.rows("SELECT object_type FROM interruption_object_type "
                    + "WHERE snapshot_id = 'snap-list' ORDER BY object_type").stream()
                    .map(m -> m.get("object_type").toString()).toList());
        }
        // Carga desde a persistencia, despois de pechar e reabrir a base de datos.
        try (SqliteDatabase db = SqliteDatabase.open(f, DataOrigin.SYNTHETIC)) {
            SqliteSnapshotRepository repo = new SqliteSnapshotRepository(db);
            Snapshot back = repo.load("snap-list");
            ObjectTypeSelection loaded = back.data().interruption().objectTypes();
            assertFalse(loaded.all(), "a selección segue sendo LIST");
            assertEquals(List.of("*DTAARA", "*FILE", "*PGM"), loaded.types());
            assertEquals(original, loaded);
            assertEquals(original.key(), loaded.key());
            assertEquals("LIST:*DTAARA,*FILE,*PGM", loaded.key());
            assertEquals(original.key(), back.data().interruption().parameters().get("types"));
            assertTrue(loaded.covers("*FILE") && !loaded.covers("*SRVPGM") && !loaded.covers(null));
            assertEquals(s.data().interruption(), back.data().interruption());
            assertEquals(s, back);
            assertEquals(s.contentHash(), back.contentHash());
            assertEquals(s.manifestHash(), back.manifestHash());
            IntegrityReport r = new IntegrityChecker(repo).verify(db, "snap-list");
            assertTrue(r.ok(), r.findings().toString());
            assertTrue(r.checks().containsAll(List.of("ARTIFACT_REFERENCE", "MODEL_COHERENCE", "CONTENT_INVARIANTS",
                    "CONTENT_HASH", "MANIFEST_HASH")), r.checks().toString());
        }
    }

    @Test
    void anAbsentArtifactAndAnEmptyArtifactAreDistinct() {
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("syn.db"), DataOrigin.SYNTHETIC)) {
            SqliteSnapshotRepository repo = new SqliteSnapshotRepository(db);
            Map<String, Snapshot> f = fixtures();
            for (String id : List.of("snap-ns", "snap-pf", "snap-c5b-n", "snap-un")) {
                repo.save(f.get(id));
            }
            // NOT_SENT: referencia un artefacto de 0 bytes.
            String empty = Sha256.of(new byte[0]).toString();
            assertEquals(empty, one(repo, "SELECT artifact_hash FROM run_interruption WHERE snapshot_id = 'snap-ns'")
                    .get("artifact_hash"));
            assertEquals(0L, ((Number) one(repo, "SELECT size FROM raw_artifact WHERE snapshot_id = 'snap-ns' AND hash = ?",
                    empty).get("size")).longValue());
            assertEquals(f.get("snap-ns").data().interruption().artifactHash(),
                    repo.load("snap-ns").data().interruption().artifactHash());
            // Sen resposta e DB-4: sen artefacto (nulo); en DB-4 os bytes non están e queda o diagnóstico.
            assertNull(one(repo, "SELECT artifact_hash FROM run_interruption WHERE snapshot_id = 'snap-pf'").get("artifact_hash"));
            assertNull(one(repo, "SELECT artifact_hash FROM run_interruption WHERE snapshot_id = 'snap-c5b-n'").get("artifact_hash"));
            assertNull(repo.load("snap-pf").data().interruption().artifactHash());
            assertEquals(1, repo.rows("SELECT 1 FROM diagnostic WHERE snapshot_id = 'snap-c5b-n' "
                    + "AND code = 'C5-ARTIFACT-NOT-PRESERVED'").size());
            // UNDETERMINED: os bytes parciais consérvanse exactamente.
            byte[] partial = "{\"rows\":[[\"PGM0".getBytes(StandardCharsets.UTF_8);
            assertArrayEquals(partial, (byte[]) one(repo, "SELECT bytes FROM raw_artifact WHERE snapshot_id = 'snap-un' "
                    + "AND hash = ?", Sha256.of(partial).toString()).get("bytes"));
        }
    }

    @Test
    void theDefaultBuilderSnapshotIsPersistedAsI1B3() {
        SnapshotBuilder b = new SnapshotBuilder("snap-def");
        b.run(TestSnapshots.run("run-def", T, RunState.ABORTED)).profile(TestSnapshots.profile())
                .assumption(TestSnapshots.ASSUMPTION).evidence(TestSnapshots.declaration());
        Snapshot s = b.build();
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("syn.db"), DataOrigin.SYNTHETIC)) {
            SqliteSnapshotRepository repo = new SqliteSnapshotRepository(db);
            repo.save(s);
            assertEquals("I1-B3", repo.contentModel("snap-def").orElseThrow());
            assertEquals(s, repo.load("snap-def"));
        }
    }

    @Test
    void aFailureHalfwayThroughAnI1B3SaveLeavesNoRows() throws SQLException {
        try (SqliteDatabase db = SqliteDatabase.create(dir.resolve("syn.db"), DataOrigin.SYNTHETIC)) {
            SqliteSnapshotRepository repo = new SqliteSnapshotRepository(db);
            Snapshot s = fixtures().get("snap-c5b-i");
            try (Statement st = db.connection().createStatement()) {
                // Trigger só de proba: falla na última táboa que escribe a interrupción.
                st.execute("CREATE TRIGGER test_fail BEFORE INSERT ON interruption_assumption "
                        + "BEGIN SELECT RAISE(ABORT, 'fallo de proba'); END");
            }
            PersistenceException e = assertThrows(PersistenceException.class, () -> repo.save(s));
            assertEquals("SQLITE", e.rule());
            assertTrue(db.connection().getAutoCommit());
            assertFalse(repo.exists("snap-c5b-i"));
            for (String table : List.of("snapshot", "extraction_run", "extraction_step", "raw_artifact", "assumption",
                    "diagnostic", "coverage_record", "run_interruption", "interruption_parameter",
                    "interruption_assumption", "interruption_object_type")) {
                assertEquals(0, count(db, "SELECT count(*) FROM " + table + " WHERE snapshot_id = 'snap-c5b-i'"), table);
            }
            try (Statement st = db.connection().createStatement()) {
                st.execute("DROP TRIGGER test_fail");
            }
            repo.save(s);
            assertEquals(s, repo.load("snap-c5b-i"));
        }
    }

    @Test
    void bothModelsSurviveClosingAndReopeningTheDatabase() {
        Path f = dir.resolve("syn.db");
        Snapshot b2 = TestSnapshots.standard("snap-1", "run-1", T);
        Map<String, Snapshot> b3 = fixtures();
        try (SqliteDatabase db = SqliteDatabase.create(f, DataOrigin.SYNTHETIC)) {
            SqliteSnapshotRepository repo = new SqliteSnapshotRepository(db);
            repo.save(b2);
            b3.values().forEach(repo::save);
        }
        try (SqliteDatabase db = SqliteDatabase.open(f, DataOrigin.SYNTHETIC)) {
            SqliteSnapshotRepository repo = new SqliteSnapshotRepository(db);
            assertTrue(MigrationRunner.verify(db.connection()).isEmpty());
            assertEquals(b2, repo.load("snap-1"));
            assertEquals(ContentModel.I1_B2, repo.load("snap-1").data().contentModel());
            for (Map.Entry<String, Snapshot> e : b3.entrySet()) {
                assertEquals(e.getValue(), repo.load(e.getKey()), e.getKey());
            }
            IntegrityChecker checker = new IntegrityChecker(repo);
            for (SnapshotSummary s : repo.list()) {
                assertTrue(checker.verify(db, s.snapshotId()).ok(), s.snapshotId());
            }
            // Un I1-B2 non leva filas de I1-B3.
            assertTrue(repo.modelCoherence("snap-1", ContentModel.I1_B2).isEmpty());
            assertTrue(repo.rows("SELECT 1 FROM extraction_step WHERE snapshot_id = 'snap-1' "
                    + "AND (delivery_report IS NOT NULL OR attempted_text IS NOT NULL)").isEmpty());
        }
    }
}
