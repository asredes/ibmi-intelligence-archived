package ibmi.intelligence.application.catalog.operation;

import ibmi.intelligence.domain.coverage.CoverageScope;
import ibmi.intelligence.domain.coverage.ObjectTypeSelection;
import java.util.Collections;
import java.util.SortedMap;
import java.util.TreeMap;

/** Identidade do sistema (A1.2). Ámbito SYSTEM, sen parámetros. */
public record SystemIdentity() implements CatalogOperation {
    @Override
    public OperationKind kind() {
        return OperationKind.SYSTEM_IDENTITY;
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
