package ibmi.intelligence.application.catalog.response;

import ibmi.intelligence.domain.common.Require;

/**
 * Cela dunha fila devolta. Distingue un valor dun SQL NULL. Non existe unha cela "ausente": unha columna que non
 * devolveu a canle simplemente non está entre as columnas da resposta.
 */
public sealed interface Cell permits Cell.Value, Cell.SqlNull {

    /** Valor literal, tal como o decodificou a regra da resposta. */
    record Value(String raw) implements Cell {
        public Value {
            Require.notNull(raw, "raw");
        }
    }

    /** A canle devolveu NULL. */
    record SqlNull() implements Cell {
    }

    static Cell value(String raw) {
        return new Value(raw);
    }

    static Cell sqlNull() {
        return new SqlNull();
    }
}
