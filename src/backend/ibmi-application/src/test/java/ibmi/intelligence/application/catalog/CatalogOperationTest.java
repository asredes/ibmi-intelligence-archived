package ibmi.intelligence.application.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.application.catalog.operation.CatalogOperation;
import ibmi.intelligence.application.catalog.operation.ListLibraries;
import ibmi.intelligence.application.catalog.operation.ListObjects;
import ibmi.intelligence.application.catalog.operation.OperationKind;
import ibmi.intelligence.application.catalog.operation.SystemIdentity;
import ibmi.intelligence.application.catalog.operation.SystemProfileProbe;
import ibmi.intelligence.domain.common.InvariantViolationException;
import ibmi.intelligence.domain.coverage.CoverageScope;
import ibmi.intelligence.domain.coverage.ObjectTypeSelection;
import ibmi.intelligence.domain.extraction.ExtractionCapability;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** C2-D1 e C2-D10: operacións tipadas, ámbitos derivados e identificadores estables. */
class CatalogOperationTest {

    @Test
    void operationIdentifiersAreStableAndVersioned() {
        assertEquals("CATALOG.SYSTEM_IDENTITY/1", OperationKind.SYSTEM_IDENTITY.id());
        assertEquals("CATALOG.SYSTEM_PROFILE/1", OperationKind.SYSTEM_PROFILE.id());
        assertEquals("CATALOG.LIST_LIBRARIES/1", OperationKind.LIST_LIBRARIES.id());
        assertEquals("CATALOG.LIST_OBJECTS/1", OperationKind.LIST_OBJECTS.id());
        assertEquals(4, OperationKind.values().length, "non hai máis operacións que as catro de I-1");
        assertEquals(ExtractionCapability.SYSTEM_IDENTITY, OperationKind.SYSTEM_IDENTITY.capability());
        assertEquals(ExtractionCapability.SYSTEM_PROFILE, OperationKind.SYSTEM_PROFILE.capability());
        assertEquals(ExtractionCapability.LIBRARY_INVENTORY, OperationKind.LIST_LIBRARIES.capability());
        assertEquals(ExtractionCapability.OBJECT_INVENTORY, OperationKind.LIST_OBJECTS.capability());
    }

    @Test
    void theOperationSetIsClosed() {
        Set<String> permitted = Arrays.stream(CatalogOperation.class.getPermittedSubclasses())
                .map(Class::getSimpleName).collect(Collectors.toSet());
        assertEquals(Set.of("SystemIdentity", "SystemProfileProbe", "ListLibraries", "ListObjects"), permitted);
    }

    @Test
    void systemOperationsHaveSystemScopeNoTypesAndNoParameters() {
        for (CatalogOperation op : List.of(new SystemIdentity(), new SystemProfileProbe(), new ListLibraries())) {
            assertEquals(CoverageScope.system(), op.scope());
            assertNull(op.objectTypes());
            assertTrue(op.parameters().isEmpty());
            assertThrows(UnsupportedOperationException.class, () -> op.parameters().put("x", "y"));
        }
        assertEquals(OperationKind.SYSTEM_IDENTITY, new SystemIdentity().kind());
        assertEquals(OperationKind.SYSTEM_PROFILE, new SystemProfileProbe().kind());
        assertEquals(OperationKind.LIST_LIBRARIES, new ListLibraries().kind());
    }

    @Test
    void listObjectsDerivesScopeAndCanonicalParameters() {
        ListObjects all = new ListObjects("TLIBA", ObjectTypeSelection.allTypes());
        assertEquals(CoverageScope.library("TLIBA"), all.scope());
        assertEquals(Map.of("library", "TLIBA", "types", "ALL"), all.parameters());
        ListObjects list = new ListObjects("TLIBA", ObjectTypeSelection.of("*PGM", "*FILE"));
        assertEquals(Map.of("library", "TLIBA", "types", "LIST:*FILE,*PGM"), list.parameters());
        assertEquals(List.of("*FILE", "*PGM"), list.objectTypes().types());
        assertThrows(UnsupportedOperationException.class, () -> list.parameters().put("library", "OTHER"));
    }

    @Test
    void listSelectionKeepsExactlyTheRequestedTypes() {
        // Sen normalizar maiúsculas: o tipo pedido consérvase literal.
        ListObjects lo = new ListObjects("TLIBA", ObjectTypeSelection.of("*pgm"));
        assertEquals(List.of("*pgm"), lo.objectTypes().types());
        assertTrue(lo.objectTypes().covers("*pgm"));
        // As regras de ObjectTypeSelection seguen vixentes: sen listas baleiras nin duplicados.
        assertThrows(InvariantViolationException.class, () -> new ObjectTypeSelection(false, List.of()));
        assertThrows(InvariantViolationException.class, () -> ObjectTypeSelection.of("*PGM", "*PGM"));
    }

    @Test
    void listObjectsRequiresLibraryAndTypes() {
        assertThrows(InvariantViolationException.class, () -> new ListObjects(null, ObjectTypeSelection.allTypes()));
        assertThrows(InvariantViolationException.class, () -> new ListObjects("TLIBA", null));
    }
}
