package ibmi.intelligence.application.catalog.operation;

import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.coverage.CoverageScope;
import ibmi.intelligence.domain.coverage.ObjectTypeSelection;
import java.util.Collections;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Obxectos dunha biblioteca (B4.2), cos tipos pedidos de forma explícita (G-4). Admite ALL e LIST coas regras de
 * {@link ObjectTypeSelection}: a LIST conserva o conxunto exacto pedido, sen cambiar maiúsculas.
 *
 * <p>Parámetros canónicos: {@code library} e {@code types} ({@link ObjectTypeSelection#key()}), as mesmas claves que
 * usan os fixtures do dominio.
 *
 * @param library nome da biblioteca, literal. A súa estrutura e a súa pertenza ao perfil compróbaas a allowlist
 * @param types tipos pedidos
 */
public record ListObjects(String library, ObjectTypeSelection types) implements CatalogOperation {
    public static final String PARAM_LIBRARY = "library";
    public static final String PARAM_TYPES = "types";

    public ListObjects {
        Require.notNull(library, "library");
        Require.notNull(types, "types");
    }

    @Override
    public OperationKind kind() {
        return OperationKind.LIST_OBJECTS;
    }

    @Override
    public CoverageScope scope() {
        return CoverageScope.library(library);
    }

    @Override
    public ObjectTypeSelection objectTypes() {
        return types;
    }

    @Override
    public SortedMap<String, String> parameters() {
        TreeMap<String, String> p = new TreeMap<>();
        p.put(PARAM_LIBRARY, library);
        p.put(PARAM_TYPES, types.key());
        return Collections.unmodifiableSortedMap(p);
    }
}
