package ibmi.intelligence.application.catalog.operation;

import ibmi.intelligence.domain.coverage.CoverageScope;
import ibmi.intelligence.domain.coverage.ObjectTypeSelection;
import java.util.Collections;
import java.util.SortedMap;
import java.util.TreeMap;

/** Perfil de capacidades do sistema (P0). Ámbito SYSTEM, sen parámetros. O conxunto de comprobacións forma parte da versión da operación. Chámase Probe para non confundirse co record de dominio SystemProfile. */
public record SystemProfileProbe() implements CatalogOperation {
    @Override
    public OperationKind kind() {
        return OperationKind.SYSTEM_PROFILE;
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
