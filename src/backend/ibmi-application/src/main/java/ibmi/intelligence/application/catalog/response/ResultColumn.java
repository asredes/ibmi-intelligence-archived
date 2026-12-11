package ibmi.intelligence.application.catalog.response;

import ibmi.intelligence.domain.common.Require;

/**
 * Columna devolta, identificada pola súa posición. O nome é literal e pode repetirse: unha resposta SQL pode ter
 * columnas co mesmo nome, e este modelo consérvaas (a resolución por nome é de C4).
 *
 * @param position posición desde 0
 * @param nameLiteral nome tal como o devolveu a canle
 * @param typeLiteral tipo literal, se a canle o informa; opcional
 */
public record ResultColumn(int position, String nameLiteral, String typeLiteral) {
    public ResultColumn {
        Require.that(position >= 0, Require.MODEL, "a posición da columna comeza en 0");
        Require.notNull(nameLiteral, "nameLiteral");
    }
}
