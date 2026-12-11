package ibmi.intelligence.persistence.sqlite;

import static ibmi.intelligence.persistence.sqlite.SqlFixtures.STEP_COLUMNS;
import static ibmi.intelligence.persistence.sqlite.SqlFixtures.assertRejected;
import static ibmi.intelligence.persistence.sqlite.SqlFixtures.executedObjectStep;
import static ibmi.intelligence.persistence.sqlite.SqlFixtures.writingSnapshot;

import ibmi.intelligence.domain.common.DataOrigin;
import java.nio.file.Path;
import java.sql.SQLException;
import java.sql.Statement;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Invariantes do dominio reproducidas en SQLite. Todas as filas insírense nun snapshot en WRITING, para que
 * a sentenza chegue á restrición que se quere probar e non a pare antes o trigger de inmutabilidade.
 */
class SchemaInvariantsTest {
    @TempDir
    Path dir;
    private SqliteDatabase db;
    private Statement st;

    @BeforeEach
    void setUp() throws SQLException {
        db = SqliteDatabase.create(dir.resolve("syn.db"), DataOrigin.SYNTHETIC);
        st = db.connection().createStatement();
        writingSnapshot(st, "w");
    }

    @AfterEach
    void tearDown() throws SQLException {
        st.close();
        db.close();
    }

    @Test
    void d3NotAttemptedStepWithExecutionDataReachesTheCheckConstraint() {
        assertRejected(st, STEP_COLUMNS + "('w', 1, 'OP', 'OBJECT_INVENTORY', 'LIBRARY', 'TLIBA', 'NOT_ATTEMPTED', "
                + "'PRIOR_FAILURE', NULL, 'x', NULL, 'SELECT', NULL, NULL, NULL, NULL, NULL, NULL, 'ALL')",
                "CHECK constraint failed");
        // Executado sen artefacto: tamén é a restrición CHECK.
        assertRejected(st, STEP_COLUMNS + "('w', 1, 'OP', 'OBJECT_INVENTORY', 'LIBRARY', 'TLIBA', 'EXECUTED', "
                + "NULL, NULL, NULL, 'REPLAY', 'SELECT', 'FAILED', 'R', NULL, '2026-11-27T10:00:00Z', 1, NULL, 'ALL')",
                "CHECK constraint failed");
    }

    @Test
    void e9WarningClassSqlStateCannotBeCompleted() throws SQLException {
        assertRejected(st, executedObjectStep("w", 1, "COMPLETED", "01548"), "E9");
        st.executeUpdate(executedObjectStep("w", 1, "COMPLETED_WITH_WARNINGS", "01548"));
    }

    @Test
    void invCov3CompletedStepCannotHaveWarnings() throws SQLException {
        st.executeUpdate(executedObjectStep("w", 1, "COMPLETED", "00000"));
        assertRejected(st, "INSERT INTO step_warning (snapshot_id, step_ordinal, ordinal, code_kind, code, message, "
                + "authorization_related, classification_rule) VALUES ('w', 1, 0, 'SQLSTATE', '01548', 'm', 1, 'R')", "INV-COV-3");
    }

    @Test
    void e10AndB225NotAllowedLibraryOnlyAsPolicy() throws SQLException {
        assertRejected(st, STEP_COLUMNS + "('w', 1, 'OP', 'OBJECT_INVENTORY', 'LIBRARY', 'TLIBY', 'NOT_ATTEMPTED', "
                + "'PRIOR_FAILURE', NULL, 'x', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'ALL')", "E10");
        assertRejected(st, executedObjectStep("w", 1, "COMPLETED", null).replace("'TLIBA'", "'TLIBY'"), "E10");
        st.executeUpdate(STEP_COLUMNS + "('w', 1, 'OP', 'OBJECT_INVENTORY', 'LIBRARY', 'TLIBY', 'NOT_ATTEMPTED', "
                + "'POLICY', 'profile:allowed_libraries', 'x', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'ALL')");
    }

    @Test
    void invCov4PolicyOnlyIfTheProfileExcludesTheLibrary() {
        assertRejected(st, STEP_COLUMNS + "('w', 1, 'OP', 'OBJECT_INVENTORY', 'LIBRARY', 'TLIBA', 'NOT_ATTEMPTED', "
                + "'POLICY', 'profile:allowed_libraries', 'x', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'ALL')", "INV-COV-4");
    }

    @Test
    void g4ObjectListingsDeclareTypes() throws SQLException {
        assertRejected(st, executedObjectStep("w", 1, "COMPLETED", null).replace("'ALL')", "NULL)"), "G-4");
        assertRejected(st, executedObjectStep("w", 1, "COMPLETED", null).replace("'ALL')", "'SOME')"), "G-4");
        st.executeUpdate(executedObjectStep("w", 1, "COMPLETED", null));
        assertRejected(st, "INSERT INTO step_object_type (snapshot_id, step_ordinal, object_type) VALUES ('w', 1, '*PGM')", "G-4");
    }

    @Test
    void invCov1OneStepRecordPerStepEvenThroughReplace() throws SQLException {
        st.executeUpdate(executedObjectStep("w", 1, "COMPLETED", null));
        String cov = "INSERT INTO coverage_record (snapshot_id, ordinal, scope_kind, scope_library, capability, state, basis, "
                + "step_ordinal, reason, object_type_selection) VALUES ('w', %d, 'LIBRARY', 'TLIBA', 'OBJECT_INVENTORY', "
                + "'SCOPE_COMPLETE', 'STEP', 1, 'r', 'ALL')";
        st.executeUpdate(String.format(cov, 0));
        assertRejected(st, String.format(cov, 1), "INV-COV-1");
        assertRejected(st, String.format(cov, 1).replace("INSERT", "INSERT OR REPLACE"), "INV-COV-1");
    }

    @Test
    void pd7AndInvEv1DeclarationsInTheSchema() {
        String ev = "INSERT INTO evidence (snapshot_id, evidence_id, system_id, kind, preservation, artifact_hash, "
                + "produced_by_process, produced_by_version, declaration_text, declared_by, declared_at) VALUES ";
        assertRejected(st, ev + "('w', 'e1', 'S', 'HUMAN_DECLARATION', 'DECLARED', NULL, 'p', '1', 't', NULL, '2026-11-01T09:00:00Z')", "PD-7");
        assertRejected(st, ev + "('w', 'e1', 'S', 'HUMAN_DECLARATION', 'DECLARED', NULL, 'p', '1', 't', 'P', NULL)", "PD-7");
        assertRejected(st, ev + "('w', 'e1', 'S', 'DERIVED', 'DECLARED', NULL, 'p', '1', NULL, NULL, NULL)", "INV-EV-1");
    }

    @Test
    void invEv6EvidenceLocatorMustPointToAnExecutedStepWithTheSameArtifact() throws SQLException {
        String ev = "INSERT INTO evidence (snapshot_id, evidence_id, system_id, kind, preservation, artifact_hash, locator_step, "
                + "locator_row, produced_by_process, produced_by_version) VALUES ('w', 'e1', 'S', 'CATALOG_ROW', "
                + "'PRIMARY_PRESERVED', 'sha256:a', %s, 0, 'p', '1')";
        assertRejected(st, String.format(ev, "9"), "INV-EV-6");
        st.executeUpdate(STEP_COLUMNS + "('w', 1, 'OP', 'OBJECT_INVENTORY', 'LIBRARY', 'TLIBA', 'NOT_ATTEMPTED', "
                + "'PRIOR_FAILURE', NULL, 'x', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'ALL')");
        assertRejected(st, String.format(ev, "1"), "INV-EV-6");
        st.executeUpdate(executedObjectStep("w", 2, "COMPLETED", null));
        st.executeUpdate(String.format(ev, "2"));
    }

    @Test
    void invOi4KnownIncarnationNeedsItsDateColumnAndMatchingValue() throws SQLException {
        st.executeUpdate(executedObjectStep("w", 1, "COMPLETED", null));
        st.executeUpdate("INSERT INTO evidence (snapshot_id, evidence_id, system_id, kind, preservation, artifact_hash, "
                + "locator_step, locator_row, produced_by_process, produced_by_version) VALUES ('w', 'e1', 'S', 'CATALOG_ROW', "
                + "'PRIMARY_PRESERVED', 'sha256:a', 1, 0, 'p', '1')");
        String obs = "INSERT INTO object_observation (snapshot_id, step_ordinal, row_index, system_id, namespace, library, name, "
                + "object_type, incarnation_kind, created_raw, incarnation_id, evidence_id, creation_attribute) VALUES ";
        assertRejected(st, obs + "('w', 1, 0, 'S', '*SYSBAS', 'TLIBA', 'P', '*PGM', 'KNOWN', 't1', 'inc:x', 'e1', NULL)", "INV-OI-4");
        st.executeUpdate(obs + "('w', 1, 0, 'S', '*SYSBAS', 'TLIBA', 'P', '*PGM', 'KNOWN', 't1', 'inc:x', 'e1', 'OBJCREATED')");
        String attr = "INSERT INTO object_attribute (snapshot_id, step_ordinal, row_index, column_name, value_kind, raw_value) VALUES ";
        assertRejected(st, attr + "('w', 1, 0, 'OBJCREATED', 'PRESENT', 't2')", "INV-OI-4");
        assertRejected(st, attr + "('w', 1, 0, 'OBJCREATED', 'NULL', NULL)", "INV-OI-4");
        st.executeUpdate(attr + "('w', 1, 0, 'OBJCREATED', 'PRESENT', 't1')");
        st.executeUpdate(obs + "('w', 1, 1, 'S', '*SYSBAS', 'TLIBA', 'Q', '*PGM', 'UNKNOWN', NULL, 'inc-unknown:1:1', 'e1', 'OBJCREATED')");
        assertRejected(st, attr + "('w', 1, 1, 'OBJCREATED', 'PRESENT', 't3')", "INV-OI-4");
        st.executeUpdate(attr + "('w', 1, 1, 'OBJCREATED', 'NULL', NULL)");
    }

    @Test
    void assumptionPrefixIsCaseSensitiveLikeJava() throws SQLException {
        // E14 da auditoría: LIKE aceptaba 'pv-x'.
        assertRejected(st, "INSERT INTO assumption VALUES ('w', 'pv-x', 's')", "B4.12");
        st.executeUpdate("INSERT INTO assumption VALUES ('w', 'PV-X', 's')");
    }

    @Test
    void pd9CapabilityPolicyIsNotAccepted() {
        assertRejected(st, "INSERT INTO capability (snapshot_id, name, state, policy_rule) VALUES "
                + "('w', 'C', 'UNAVAILABLE_BY_POLICY', 'profile:x')", "PD-9");
        assertRejected(st, "INSERT INTO capability (snapshot_id, name, state, policy_rule) VALUES ('w', 'C', 'UNKNOWN', 'profile:x')", "PD-9");
    }

    @Test
    void identityStatusAcceptsUnconfirmedAndRejectsUnknownValues() throws SQLException {
        String snap = "INSERT INTO snapshot (snapshot_id, state, data_origin, content_model, content_hash, manifest_hash, "
                + "manifest_json, canon_rule, manifest_rule, identity_status, has_system_profile) VALUES "
                + "('%s', 'WRITING', 'SYNTHETIC', 'I1-B2', 'x', 'y', '{}', 'c', 'm', '%s', 0)";
        st.executeUpdate(String.format(snap, "u", "UNCONFIRMED"));
        assertRejected(st, String.format(snap, "v", "OK"), "CHECK constraint failed");
        assertRejected(st, String.format(snap, "v", "MATCH").replace("'I1-B2'", "'I1-B1'"), "B5.4/D-5");
    }
}
