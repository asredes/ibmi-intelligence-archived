package ibmi.intelligence.application.catalog.response;

import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.snapshot.RawArtifact;
import java.util.ArrayList;
import java.util.List;

/**
 * O sistema respondeu (C2-D3). Conserva os literais: columnas na súa orde (con nomes repetidos se os hai), filas,
 * SQLSTATE e SQLCODE finais, avisos e erros. Non impón coherencia entre SQLSTATE e avisos: os literais consérvanse
 * tal cal e a regra E9 aplicaraa o dominio cando C4 constrúa o paso.
 *
 * <p>Casos que distingue: resultado baleiro ({@code rows} baleiro), columna non devolta (non está en {@code columns}),
 * valor NULL ({@link Cell.SqlNull}) e execución con erro (SQLSTATE e {@code errors}).
 *
 * @param received bytes recibidos; as filas son a súa decodificación coa regra {@code decodingRule}
 * @param sentText texto exacto enviado
 * @param decodingRule regra versionada que obtén columnas e filas a partir de {@code received}
 * @param sqlState SQLSTATE final literal; opcional
 * @param sqlCode SQLCODE final literal; opcional
 */
public record Responded(RawArtifact received, ResponseOrigin origin, String channel, String sentText,
                        String decodingRule, List<ResultColumn> columns, List<List<Cell>> rows, String sqlState,
                        Long sqlCode, List<ResponseWarning> warnings, List<ResponseError> errors)
        implements ProviderResponse {
    public Responded {
        Require.notNull(received, "received");
        Require.notNull(origin, "origin");
        Require.nonBlank(channel, "channel");
        Require.nonBlank(sentText, "sentText");
        Require.nonBlank(decodingRule, "decodingRule");
        columns = List.copyOf(Require.noNullElements(columns, "columns"));
        for (int i = 0; i < columns.size(); i++) {
            Require.that(columns.get(i).position() == i, Require.MODEL,
                    "as posicións das columnas deben ser consecutivas desde 0 (columna " + i + ")");
        }
        Require.noNullElements(rows, "rows");
        List<List<Cell>> copy = new ArrayList<>(rows.size());
        for (int r = 0; r < rows.size(); r++) {
            List<Cell> row = Require.noNullElements(rows.get(r), "rows[" + r + "]");
            Require.that(row.size() == columns.size(), Require.MODEL, "a fila " + r + " ten " + row.size()
                    + " celas e a resposta ten " + columns.size() + " columnas");
            copy.add(List.copyOf(row));
        }
        rows = List.copyOf(copy);
        warnings = List.copyOf(Require.noNullElements(warnings, "warnings"));
        errors = List.copyOf(Require.noNullElements(errors, "errors"));
    }

    /** Número de filas devoltas. */
    public int rowCount() {
        return rows.size();
    }
}
