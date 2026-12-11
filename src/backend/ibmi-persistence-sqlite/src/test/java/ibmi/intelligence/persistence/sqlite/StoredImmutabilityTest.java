package ibmi.intelligence.persistence.sqlite;

import static ibmi.intelligence.persistence.sqlite.SqlFixtures.assertRejected;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.domain.TestSnapshots;
import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.snapshot.Snapshot;
import java.nio.file.Path;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** B5.4 en SQLite: un snapshot finalizado non se pode modificar, borrar nin ampliar (as substitucións, en ReplaceProtectionTest). */
class StoredImmutabilityTest {
    @TempDir
    Path dir;
    private SqliteDatabase db;
    private Statement st;

    @BeforeEach
    void setUp() throws SQLException {
        db = SqliteDatabase.create(dir.resolve("syn.db"), DataOrigin.SYNTHETIC);
        new SqliteSnapshotRepository(db).save(TestSnapshots.standard("snap-1", "run-1", Instant.parse("2026-11-27T10:00:00Z")));
        st = db.connection().createStatement();
    }

    @AfterEach
    void tearDown() throws SQLException {
        st.close();
        db.close();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "UPDATE snapshot SET content_hash = 'sha256:00' WHERE snapshot_id = 'snap-1'",
        "UPDATE snapshot SET state = 'WRITING' WHERE snapshot_id = 'snap-1'",
        "UPDATE snapshot SET content_model = 'I1-B1' WHERE snapshot_id = 'snap-1'",
        "DELETE FROM snapshot WHERE snapshot_id = 'snap-1'",
        "UPDATE raw_artifact SET bytes = X'00' WHERE snapshot_id = 'snap-1'",
        "DELETE FROM raw_artifact WHERE snapshot_id = 'snap-1'",
        "UPDATE evidence SET preservation = 'PRIMARY_PRESERVED' WHERE snapshot_id = 'snap-1'",
        "UPDATE evidence SET declared_by = 'outra persoa' WHERE snapshot_id = 'snap-1'",
        "UPDATE coverage_record SET state = 'SCOPE_COMPLETE' WHERE snapshot_id = 'snap-1'",
        "UPDATE coverage_record SET object_type_selection = 'ALL' WHERE snapshot_id = 'snap-1'",
        "DELETE FROM coverage_record WHERE snapshot_id = 'snap-1'",
        "UPDATE extraction_step SET outcome = 'COMPLETED' WHERE snapshot_id = 'snap-1'",
        "UPDATE object_attribute SET raw_value = 'x' WHERE snapshot_id = 'snap-1'",
        "DELETE FROM diagnostic WHERE snapshot_id = 'snap-1'",
        "DELETE FROM capability_assumption WHERE snapshot_id = 'snap-1'",
        "DELETE FROM observed_identifier_assumption WHERE snapshot_id = 'snap-1'",
        "UPDATE extraction_run SET run_id = 'other' WHERE snapshot_id = 'snap-1'"
    })
    void updatesAndDeletesAreBlocked(String sql) {
        assertRejected(st, sql, "B5.4");
    }

    @Test
    void rowsCannotBeAddedToAFinalizedSnapshot() {
        assertRejected(st, "INSERT INTO assumption (snapshot_id, assumption_id, statement) VALUES ('snap-1', 'PV-NEW', 'x')", "B5.4");
        assertRejected(st, "INSERT INTO diagnostic (snapshot_id, diagnostic_id, severity, message) VALUES ('snap-1', 'dg:x', 'INFO', 'x')", "B5.4");
        // step_object_type próbase en stepObjectTypeRowsAreProtectedByTheImmutabilityTrigger, sobre un paso LIST,
        // para que a inserción non a rexeite antes a regra G-4.
    }

    /**
     * QC-1 (peche da Etapa B): demostra que o trigger de inmutabilidade de {@code step_object_type} é o que rexeita a
     * inserción, e non G-4 nin G-1.
     * <ul>
     *   <li>O paso 4 do fixture ampliado pide explicitamente {@code *PGM} (selección LIST): G-4 non salta.</li>
     *   <li>{@code *SRVPGM} non existe para ese paso: nin a clave primaria nin G-1 saltan.</li>
     *   <li>Control: a mesma inserción sobre un snapshot en WRITING cun paso LIST acéptase. O único obstáculo no caso
     *       finalizado é o estado do snapshot.</li>
     * </ul>
     */
    @Test
    void stepObjectTypeRowsAreProtectedByTheImmutabilityTrigger() throws SQLException {
        Snapshot extended = TestSnapshots.extended("snap-e", "run-e", Instant.parse("2026-11-27T10:00:00Z"));
        SqliteSnapshotRepository repo = new SqliteSnapshotRepository(db);
        repo.save(extended);
        assertEquals("LIST", single("SELECT object_type_selection FROM extraction_step WHERE snapshot_id = 'snap-e' AND ordinal = 4"));
        assertEquals(List.of("*PGM"), stepTypes("snap-e"));

        // Control: nun snapshot en WRITING cun paso LIST, a mesma inserción acéptase.
        SqlFixtures.writingSnapshot(st, "w");
        st.executeUpdate(SqlFixtures.executedObjectStep("w", 4, "COMPLETED", null).replace("'ALL')", "'LIST')"));
        st.executeUpdate("INSERT INTO step_object_type (snapshot_id, step_ordinal, object_type) VALUES ('w', 4, '*SRVPGM')");
        assertEquals(List.of("*SRVPGM"), stepTypes("w"));

        // Caso finalizado: rexeitado polo trigger de inmutabilidade e só por el.
        SQLException e = assertThrows(SQLException.class, () -> st.executeUpdate(
                "INSERT INTO step_object_type (snapshot_id, step_ordinal, object_type) VALUES ('snap-e', 4, '*SRVPGM')"));
        assertTrue(e.getMessage().contains("B5.4: só se engaden filas a un snapshot en WRITING"), e.getMessage());
        assertFalse(e.getMessage().contains("G-4"), e.getMessage());
        assertFalse(e.getMessage().contains("G-1"), e.getMessage());

        // Datos intactos.
        assertEquals(List.of("*PGM"), stepTypes("snap-e"));
        assertEquals(extended, repo.load("snap-e"));
        assertTrue(new IntegrityChecker(repo).verify(db, "snap-e").ok());
    }

    private List<String> stepTypes(String snapshotId) throws SQLException {
        List<String> out = new ArrayList<>();
        try (Statement q = db.connection().createStatement();
             ResultSet rs = q.executeQuery("SELECT object_type FROM step_object_type WHERE snapshot_id = '" + snapshotId
                     + "' AND step_ordinal = 4 ORDER BY object_type")) {
            while (rs.next()) {
                out.add(rs.getString(1));
            }
        }
        return out;
    }

    private String single(String sql) throws SQLException {
        try (Statement q = db.connection().createStatement(); ResultSet rs = q.executeQuery(sql)) {
            assertTrue(rs.next());
            return rs.getString(1);
        }
    }

    @Test
    void rowsCannotBeAttachedToANonExistentSnapshot() {
        assertRejected(st, "INSERT INTO assumption (snapshot_id, assumption_id, statement) VALUES ('ghost', 'PV-NEW', 'x')", "B5.4");
    }
}
