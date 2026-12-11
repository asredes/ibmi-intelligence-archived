package ibmi.intelligence.application.catalog;

import static ibmi.intelligence.application.catalog.CatalogFixtures.manifest;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.application.catalog.operation.OperationKind;
import ibmi.intelligence.application.catalog.provider.CatalogContract;
import ibmi.intelligence.application.catalog.provider.ProviderKind;
import ibmi.intelligence.application.catalog.provider.ProviderManifest;
import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.common.InvariantViolationException;
import ibmi.intelligence.domain.extraction.ProviderDescriptor;
import ibmi.intelligence.domain.system.Capability;
import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** C2-D5: manifesto inmutable que envolve o ProviderDescriptor do dominio. */
class ProviderManifestTest {
    private static final ProviderDescriptor DESC = new ProviderDescriptor("replay-test", "1", "REPLAY", "SINTÉTICO");

    @Test
    void validManifestWrapsTheDomainDescriptor() {
        ProviderManifest m = manifest();
        assertEquals("replay-test", m.providerId());
        assertEquals(CatalogContract.VERSION, m.contractVersion());
        assertEquals(ProviderKind.REPLAY, m.kind());
        assertEquals("REPLAY", m.descriptor().kind());
        assertEquals(DataOrigin.SYNTHETIC, m.declaredOrigin());
        assertNull(m.fingerprint());
        for (OperationKind k : OperationKind.values()) {
            assertTrue(m.declares(k));
        }
    }

    @Test
    void kindMustMatchTheDescriptor() {
        ProviderDescriptor other = new ProviderDescriptor("p", "1", "LIVE", "x");
        InvariantViolationException e = assertThrows(InvariantViolationException.class, () -> new ProviderManifest(other,
                CatalogContract.VERSION, ProviderKind.REPLAY, DataOrigin.SYNTHETIC, EnumSet.allOf(OperationKind.class),
                List.of(), null));
        assertEquals("C2-D5", e.invariant());
    }

    @Test
    void requiredFieldsAndCollectionsAreValidated() {
        Set<OperationKind> all = EnumSet.allOf(OperationKind.class);
        assertThrows(InvariantViolationException.class, () -> new ProviderManifest(null, CatalogContract.VERSION,
                ProviderKind.REPLAY, DataOrigin.SYNTHETIC, all, List.of(), null));
        assertThrows(InvariantViolationException.class, () -> new ProviderManifest(DESC, " ", ProviderKind.REPLAY,
                DataOrigin.SYNTHETIC, all, List.of(), null));
        assertThrows(InvariantViolationException.class, () -> new ProviderManifest(DESC, CatalogContract.VERSION,
                ProviderKind.REPLAY, null, all, List.of(), null));
        assertThrows(InvariantViolationException.class, () -> new ProviderManifest(DESC, CatalogContract.VERSION,
                ProviderKind.REPLAY, DataOrigin.SYNTHETIC, Set.of(), List.of(), null));
        Set<OperationKind> withNull = new HashSet<>(Arrays.asList(OperationKind.LIST_OBJECTS, null));
        assertThrows(InvariantViolationException.class, () -> new ProviderManifest(DESC, CatalogContract.VERSION,
                ProviderKind.REPLAY, DataOrigin.SYNTHETIC, withNull, List.of(), null));
        assertThrows(InvariantViolationException.class, () -> new ProviderManifest(DESC, CatalogContract.VERSION,
                ProviderKind.REPLAY, DataOrigin.SYNTHETIC, all, List.of(" "), null));
        assertThrows(InvariantViolationException.class, () -> new ProviderManifest(DESC, CatalogContract.VERSION,
                ProviderKind.REPLAY, DataOrigin.SYNTHETIC, all, null, null));
        assertThrows(InvariantViolationException.class, () -> new ProviderManifest(DESC, CatalogContract.VERSION,
                ProviderKind.REPLAY, DataOrigin.SYNTHETIC, all, List.of(), " "));
    }

    @Test
    void manifestIsImmutable() {
        Set<OperationKind> ops = EnumSet.of(OperationKind.LIST_LIBRARIES);
        List<String> limits = new ArrayList<>(List.of("SINTÉTICO"));
        ProviderManifest m = new ProviderManifest(DESC, CatalogContract.VERSION, ProviderKind.REPLAY,
                DataOrigin.SYNTHETIC, ops, limits, "sha256:abc");
        ops.add(OperationKind.LIST_OBJECTS);
        limits.add("outra");
        assertFalse(m.declares(OperationKind.LIST_OBJECTS));
        assertEquals(List.of("SINTÉTICO"), m.declaredLimitations());
        assertThrows(UnsupportedOperationException.class, () -> m.declaredOperations().add(OperationKind.LIST_OBJECTS));
        assertThrows(UnsupportedOperationException.class, () -> m.declaredLimitations().add("x"));
    }

    @Test
    void declaredOperationsAreNotVerifiedCapabilities() {
        // O manifesto non expón nin produce ningunha Capability do dominio.
        for (Method method : ProviderManifest.class.getDeclaredMethods()) {
            assertFalse(Capability.class.isAssignableFrom(method.getReturnType()), method.toString());
        }
        for (RecordComponent c : ProviderManifest.class.getRecordComponents()) {
            assertFalse(c.getType().equals(Capability.class), c.toString());
        }
    }
}
