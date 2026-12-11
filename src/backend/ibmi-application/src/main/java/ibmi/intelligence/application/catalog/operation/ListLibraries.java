package ibmi.intelligence.application.catalog.operation;

import ibmi.intelligence.domain.coverage.CoverageScope;
import ibmi.intelligence.domain.coverage.ObjectTypeSelection;
import java.util.Collections;
import java.util.SortedMap;
import java.util.TreeMap;

/** Bibliotecas do sistema (B4.1). Ámbito SYSTEM, sen parámetros. Pode enumerar bibliotecas non permitidas polo perfil: a enumeración non amplía allowed_libraries nin autoriza consultar os seus obxectos. */
public record ListLibraries() implements CatalogOperation {
    @Override
    public OperationKind kind() {
        return OperationKind.LIST_LIBRARIES;
    }

    @Override
    public CoverageScope scope() {
        return CoverageScope.system();
    }

    @Override
    public ObjectTypeSelection objectTypes() {
        return null;
    }

    @Override
    public SortedMap<String, String> parameters() {
        return Collections.unmodifiableSortedMap(new TreeMap<>());
    }
}
