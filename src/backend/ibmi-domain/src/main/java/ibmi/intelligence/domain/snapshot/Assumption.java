package ibmi.intelligence.domain.snapshot;

import ibmi.intelligence.domain.common.Require;

/**
 * Suposto non validado do que depende un dato (B4.12): por exemplo "a columna X existe".
 * Serve para que un test verde non se lea como validación dese suposto en IBM i.
 *
 * @param id identificador con prefixo {@code PV-}
 * @param statement enunciado literal do suposto
 */
public record Assumption(String id, String statement) {
    public Assumption {
        Require.nonBlank(id, "id");
        Require.that(id.startsWith("PV-"), "B4.12", "os supostos identifícanse con prefixo PV-: " + id);
        Require.nonBlank(statement, "statement");
    }
}
