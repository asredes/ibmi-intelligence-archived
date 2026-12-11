package ibmi.intelligence.persistence.sqlite;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.SQLException;
import java.sql.Statement;

/** Utilidades SQL para tests de restricións. Os snapshots creados aquí son filas sintéticas mínimas. */
final class SqlFixtures {
    private SqlFixtures() {
    }

    /** Insire un snapshot en WRITING (modelo I1-B2, orixe SYNTHETIC) cunha biblioteca permitida TLIBA. */
    static void writingSnapshot(Statement st, String id) throws SQLException {
        st.executeUpdate("INSERT INTO snapshot (snapshot_id, state, data_origin, content_model, content_hash, manifest_hash, "
                + "manifest_json, canon_rule, manifest_rule, identity_status, has_system_profile) "
                + "VALUES ('" + id + "', 'WRITING', 'SYNTHETIC', 'I1-B2', 'x', 'y', '{}', 'c', 'm', 'MATCH', 0)");
        st.executeUpdate("INSERT INTO profile_allowed_library (snapshot_id, library) VALUES ('" + id + "', 'TLIBA')");
        st.executeUpdate("INSERT INTO raw_artifact (snapshot_id, hash, media_type, size, bytes) VALUES ('" + id
                + "', 'sha256:a', 'application/json', 1, X'41')");
    }

    /**
     * C5c: insire un snapshot do modelo indicado en WRITING (orixe SYNTHETIC) cunha biblioteca permitida TLIBA, un
     * artefacto de 1 byte ({@code sha256:a}), un artefacto de 0 bytes ({@code sha256:e}) e o suposto PV-T.
     */
    static void writingSnapshotWithModel(Statement st, String id, String model) throws SQLException {
        st.executeUpdate("INSERT INTO snapshot (snapshot_id, state, data_origin, content_model, content_hash, manifest_hash, "
                + "manifest_json, canon_rule, manifest_rule, identity_status, has_system_profile) "
                + "VALUES ('" + id + "', 'WRITING', 'SYNTHETIC', '" + model + "', 'x', 'y', '{}', 'c', 'm', 'MATCH', 0)");
        st.executeUpdate("INSERT INTO profile_allowed_library (snapshot_id, library) VALUES ('" + id + "', 'TLIBA')");
        st.executeUpdate("INSERT INTO raw_artifact (snapshot_id, hash, media_type, size, bytes) VALUES ('" + id
                + "', 'sha256:a', 'application/json', 1, X'41')");
        st.executeUpdate("INSERT INTO raw_artifact (snapshot_id, hash, media_type, size, bytes) VALUES ('" + id
                + "', 'sha256:e', 'application/octet-stream', 0, X'')");
        st.executeUpdate("INSERT INTO assumption (snapshot_id, assumption_id, statement) VALUES ('" + id
                + "', 'PV-T', 'SINTÉTICO')");
    }

    /** Paso executado de identidade (ámbito SYSTEM) coa entrega e os textos indicados (C5c). */
    static String executedDeliveryStep(String id, int ordinal, String delivery, String sent, String attempted,
                                       String outcome, String artifact) {
        return "INSERT INTO extraction_step (snapshot_id, ordinal, operation, capability, scope_kind, execution_kind, "
                + "channel, sent_text, outcome, classification_rule, started_at, duration_ms, artifact_hash, "
                + "delivery_report, attempted_text) VALUES ('" + id + "', " + ordinal + ", 'OP', 'SYSTEM_IDENTITY', "
                + "'SYSTEM', 'EXECUTED', 'REPLAY', " + quote(sent) + ", '" + outcome + "', 'R', '2026-11-27T10:00:00Z', "
                + "1, '" + artifact + "', " + quote(delivery) + ", " + quote(attempted) + ")";
    }

    /** Interrupción de identidade (ámbito SYSTEM) coa causa, a entrega, os textos e o artefacto indicados (C5c). */
    static String interruption(String id, String cause, String delivery, String sent, String attempted, String artifact) {
        boolean response = "UNREPRESENTABLE_RESPONSE".equals(cause);
        return "INSERT INTO run_interruption (snapshot_id, after_ordinal, operation, capability, scope_kind, cause, "
                + "abstention_reason, classification_rule, delivery_report, sent_text, attempted_text, detail, artifact_hash) "
                + "VALUES ('" + id + "', 0, 'OP', 'SYSTEM_IDENTITY', 'SYSTEM', '" + cause + "', "
                + (response ? "'WHY', 'R'" : "NULL, NULL") + ", '" + delivery + "', " + quote(sent) + ", "
                + quote(attempted) + ", 'd', " + quote(artifact) + ")";
    }

    private static String quote(String s) {
        return s == null ? "NULL" : "'" + s + "'";
    }

    static final String STEP_COLUMNS = "INSERT INTO extraction_step (snapshot_id, ordinal, operation, capability, scope_kind, "
            + "scope_library, execution_kind, not_attempted_reason, policy_rule, detail, channel, sent_text, outcome, "
            + "classification_rule, sql_state, started_at, duration_ms, artifact_hash, object_type_selection) VALUES ";

    /** Paso executado de inventario de obxectos de TLIBA, con todos os tipos. */
    static String executedObjectStep(String id, int ordinal, String outcome, String sqlState) {
        return STEP_COLUMNS + "('" + id + "', " + ordinal + ", 'OP', 'OBJECT_INVENTORY', 'LIBRARY', 'TLIBA', 'EXECUTED', "
                + "NULL, NULL, NULL, 'REPLAY', 'SELECT', '" + outcome + "', 'R', " + (sqlState == null ? "NULL" : "'" + sqlState + "'")
                + ", '2026-11-27T10:00:00Z', 1, 'sha256:a', 'ALL')";
    }

    /**
     * Comproba que a sentenza falla e que a mensaxe contén algún dos textos indicados. Cando unha sentenza viola
     * varias regras, SQLite informa da primeira que avalía; calquera das regras indicadas é un rexeitamento correcto.
     */
    static void assertRejected(Statement st, String sql, String... anyOf) {
        SQLException e = assertThrows(SQLException.class, () -> st.executeUpdate(sql), sql);
        boolean found = false;
        for (String expected : anyOf) {
            found |= e.getMessage().contains(expected);
        }
        assertTrue(found, "esperábase algún de " + String.join(" | ", anyOf) + " en: " + e.getMessage());
    }
}
