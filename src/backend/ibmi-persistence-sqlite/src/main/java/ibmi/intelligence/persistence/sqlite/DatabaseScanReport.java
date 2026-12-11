package ibmi.intelligence.persistence.sqlite;

import java.util.List;

/**
 * Resultado de {@link IntegrityChecker#scanDatabase(SqliteDatabase)} (E15, Etapa C1).
 *
 * @param finalizedSnapshots snapshots en estado FINALIZED (verificables un a un con {@code verify})
 * @param incompleteSnapshots snapshots persistidos que non chegaron a FINALIZED
 * @param findings un achado {@value #INCOMPLETE_SNAPSHOT} por cada snapshot non finalizado
 */
public record DatabaseScanReport(List<String> finalizedSnapshots, List<String> incompleteSnapshots,
                                 List<IntegrityReport.Finding> findings) {
    /** O snapshot non chegou a estado final. Non afirma que se abandonase. */
    public static final String INCOMPLETE_SNAPSHOT = "INCOMPLETE_SNAPSHOT";

    public DatabaseScanReport {
        finalizedSnapshots = List.copyOf(finalizedSnapshots);
        incompleteSnapshots = List.copyOf(incompleteSnapshots);
        findings = List.copyOf(findings);
    }

    /** Non hai snapshots non finalizados. */
    public boolean noIncompleteSnapshots() {
        return incompleteSnapshots.isEmpty();
    }
}
