package ibmi.intelligence.domain.evidence;

import ibmi.intelligence.domain.common.Require;
import java.util.List;

/**
 * Localizador dunha evidencia de catálogo ou de orde (B5.5): ExtractionStep + fila + columnas.
 * As columnas consérvanse na orde en que se citan.
 *
 * @param stepOrdinal paso; nulo para declaracións e derivadas
 * @param rowIndex fila (desde 0); só para CATALOG_ROW
 * @param columns columnas citadas; pode estar baleira
 */
public record EvidenceLocator(Integer stepOrdinal, Integer rowIndex, List<String> columns) {
    public static final EvidenceLocator NONE = new EvidenceLocator(null, null, List.of());

    public EvidenceLocator {
        columns = List.copyOf(Require.noNullElements(columns, "columns"));
        Require.that(stepOrdinal == null || stepOrdinal >= 1, Require.MODEL, "stepOrdinal comeza en 1");
        Require.that(rowIndex == null || rowIndex >= 0, Require.MODEL, "rowIndex comeza en 0");
        Require.that(rowIndex == null || stepOrdinal != null, Require.MODEL, "unha fila require un paso");
    }

    public static EvidenceLocator row(int stepOrdinal, int rowIndex, List<String> columns) {
        return new EvidenceLocator(stepOrdinal, rowIndex, columns);
    }

    public static EvidenceLocator step(int stepOrdinal) {
        return new EvidenceLocator(stepOrdinal, null, List.of());
    }
}
