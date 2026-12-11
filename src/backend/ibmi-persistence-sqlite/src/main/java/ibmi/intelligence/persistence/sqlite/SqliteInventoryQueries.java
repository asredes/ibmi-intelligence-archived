package ibmi.intelligence.persistence.sqlite;

import java.util.List;
import java.util.Map;

/**
 * Consultas de inventario directamente en SQL sobre un snapshot gardado (só lectura).
 * Devolven as observacións e o estado de cobertura do ámbito, para que quen as mostre non poida
 * presentar unha lista como completa sen ver a súa cobertura (B5.7: a cobertura móstrase xunto a cada lista).
 * As consultas de ausencia fanse co dominio ({@code InventoryQuery}) sobre o snapshot cargado.
 */
public final class SqliteInventoryQueries {
    private final SqliteSnapshotRepository repository;

    public SqliteInventoryQueries(SqliteSnapshotRepository repository) {
        this.repository = repository;
    }

    public record ObjectRow(int stepOrdinal, int rowIndex, String library, String name, String type,
                            String incarnationKind, String createdRaw, String evidenceId) {
    }

    /**
     * @param objectTypes tipos cubertos: {@code ALL}, {@code LIST:<t1>,<t2>} ou nulo se a capacidade non é de obxectos (G-4)
     */
    public record CoverageRow(String scope, String capability, String objectTypes, String state, String reason) {
    }

    public record Listing(List<ObjectRow> rows, List<CoverageRow> coverage) {
    }

    /** Bibliotecas: observacións de pasos LIBRARY_INVENTORY, coa cobertura STEP do ámbito SYSTEM. */
    public Listing libraries(String snapshotId) {
        return new Listing(objects(snapshotId, "LIBRARY_INVENTORY", null),
                coverage(snapshotId, "SYSTEM", null, "LIBRARY_INVENTORY"));
    }

    /** Obxectos dunha biblioteca: observacións de pasos OBJECT_INVENTORY dese ámbito, coa súa cobertura STEP. */
    public Listing objectsIn(String snapshotId, String library) {
        return new Listing(objects(snapshotId, "OBJECT_INVENTORY", library),
                coverage(snapshotId, "LIBRARY", library, "OBJECT_INVENTORY"));
    }

    private List<ObjectRow> objects(String snapshotId, String capability, String library) {
        String sql = "SELECT o.step_ordinal, o.row_index, o.library, o.name, o.object_type, o.incarnation_kind, "
                + "o.created_raw, o.evidence_id FROM object_observation o "
                + "JOIN extraction_step s ON s.snapshot_id = o.snapshot_id AND s.ordinal = o.step_ordinal "
                + "WHERE o.snapshot_id = ? AND s.capability = ? "
                + (library == null ? "AND ? IS NULL " : "AND s.scope_library = ? ")
                + "ORDER BY o.step_ordinal, o.row_index";
        return repository.rows(sql, snapshotId, capability, library).stream().map(SqliteInventoryQueries::row).toList();
    }

    private List<CoverageRow> coverage(String snapshotId, String scopeKind, String library, String capability) {
        String sql = "SELECT c.scope_kind, c.scope_library, c.capability, c.state, c.reason, c.object_type_selection, "
                + "(SELECT group_concat(object_type, ',') FROM (SELECT object_type FROM coverage_object_type t "
                + "  WHERE t.snapshot_id = c.snapshot_id AND t.coverage_ordinal = c.ordinal ORDER BY object_type)) AS types "
                + "FROM coverage_record c "
                + "WHERE c.snapshot_id = ? AND c.basis = 'STEP' AND c.scope_kind = ? AND c.capability = ? "
                + (library == null ? "AND c.scope_library IS NULL AND ? IS NULL " : "AND c.scope_library = ? ")
                + "ORDER BY c.step_ordinal";
        return repository.rows(sql, snapshotId, scopeKind, capability, library).stream()
                .map(m -> {
                    String sel = SqliteSnapshotRepository.str(m, "object_type_selection");
                    String types = sel == null ? null : "ALL".equals(sel) ? "ALL"
                            : "LIST:" + SqliteSnapshotRepository.str(m, "types");
                    return new CoverageRow(
                            m.get("scope_library") == null ? "SYSTEM" : "LIBRARY:" + m.get("scope_library"),
                            SqliteSnapshotRepository.str(m, "capability"), types,
                            SqliteSnapshotRepository.str(m, "state"), SqliteSnapshotRepository.str(m, "reason"));
                })
                .toList();
    }

    private static ObjectRow row(Map<String, Object> m) {
        return new ObjectRow(SqliteSnapshotRepository.integer(m, "step_ordinal"),
                SqliteSnapshotRepository.integer(m, "row_index"), SqliteSnapshotRepository.str(m, "library"),
                SqliteSnapshotRepository.str(m, "name"), SqliteSnapshotRepository.str(m, "object_type"),
                SqliteSnapshotRepository.str(m, "incarnation_kind"), SqliteSnapshotRepository.str(m, "created_raw"),
                SqliteSnapshotRepository.str(m, "evidence_id"));
    }
}
