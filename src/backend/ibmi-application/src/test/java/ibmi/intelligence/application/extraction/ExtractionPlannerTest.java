package ibmi.intelligence.application.extraction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.application.catalog.operation.CatalogOperation;
import ibmi.intelligence.application.catalog.operation.ListLibraries;
import ibmi.intelligence.application.catalog.operation.ListObjects;
import ibmi.intelligence.application.catalog.operation.SystemIdentity;
import ibmi.intelligence.application.catalog.operation.SystemProfileProbe;
import ibmi.intelligence.application.extraction.ExtractionRequest.ObjectListing;
import ibmi.intelligence.domain.TestSnapshots;
import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.common.InvariantViolationException;
import ibmi.intelligence.domain.coverage.ObjectTypeSelection;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Planificador de C5d-1 (I-1_C5D.md §5.1, PS-2): tests P-1, P-2, P-3 e P-5 e o contrato do pedido. */
class ExtractionPlannerTest {
    static final ObjectTypeSelection ALL = ObjectTypeSelection.allTypes();

    static ExtractionRequest request(boolean systemProfile, ObjectListing... listings) {
        return new ExtractionRequest("snap-c5d1", "run-c5d1", "0.1.0-test", TestSnapshots.profile(),
                DataOrigin.SYNTHETIC, systemProfile, List.of(listings));
    }

    static ObjectListing listing(String library, ObjectTypeSelection types) {
        return new ObjectListing(library, types);
    }

    // --- P-1: orde canónica -------------------------------------------------------------------------------------

    @Test
    void p1TheCanonicalPlanIsIdentityProfileLibrariesAndOrderedListings() {
        List<CatalogOperation> plan = ExtractionPlanner.plan(request(true,
                listing("TLIBB", ALL), listing("TLIBA", ObjectTypeSelection.of("*PGM")), listing("TLIBA", ALL)));
        assertEquals(List.of(new SystemIdentity(), new SystemProfileProbe(), new ListLibraries(),
                new ListObjects("TLIBA", ALL), new ListObjects("TLIBA", ObjectTypeSelection.of("*PGM")),
                new ListObjects("TLIBB", ALL)), plan);
    }

    @Test
    void optionalOperationsAreOmittedWhenNotRequested() {
        // Sen perfil nin listaxes: só a identidade (B2.2-2).
        assertEquals(List.of(new SystemIdentity()), ExtractionPlanner.plan(request(false)));
        // Só o perfil: sen enumeración de bibliotecas, porque non hai listaxes.
        assertEquals(List.of(new SystemIdentity(), new SystemProfileProbe()), ExtractionPlanner.plan(request(true)));
        // Listaxes sen perfil: a enumeración vai sempre antes das listaxes.
        assertEquals(List.of(new SystemIdentity(), new ListLibraries(), new ListObjects("TLIBA", ALL)),
                ExtractionPlanner.plan(request(false, listing("TLIBA", ALL))));
    }

    @Test
    void librariesAreOrderedByLiteralStringOrderWithoutNormalisation() {
        List<CatalogOperation> plan = ExtractionPlanner.plan(request(false, listing("tliba", ALL),
                listing("TLIB2", ALL), listing("TLIB10", ALL), listing("QGPL", ALL)));
        // Orde de String: «QGPL» < «TLIB10» < «TLIB2» < «tliba» (as maiúsculas van antes; non se normaliza).
        assertEquals(List.of("QGPL", "TLIB10", "TLIB2", "tliba"), libraries(plan));
    }

    @Test
    void typeSelectionsOfTheSameLibraryAreOrderedByKey() {
        List<CatalogOperation> plan = ExtractionPlanner.plan(request(false,
                listing("TLIBA", ObjectTypeSelection.of("*PGM", "*FILE")), listing("TLIBA", ObjectTypeSelection.of("*DTAARA")),
                listing("TLIBA", ALL)));
        assertEquals(List.of("ALL", "LIST:*DTAARA", "LIST:*FILE,*PGM"),
                plan.stream().filter(o -> o instanceof ListObjects).map(o -> ((ListObjects) o).types().key()).toList());
    }

    @Test
    void theLibraryOrderTakesPrecedenceOverTheTypeOrder() {
        List<CatalogOperation> plan = ExtractionPlanner.plan(request(false,
                listing("TLIBB", ALL), listing("TLIBA", ObjectTypeSelection.of("*PGM"))));
        assertEquals(List.of(new ListObjects("TLIBA", ObjectTypeSelection.of("*PGM")), new ListObjects("TLIBB", ALL)),
                plan.subList(2, 4));
    }

    // --- Determinismo -------------------------------------------------------------------------------------------

    @Test
    void theSameRequestGivesTheSamePlanAndKeysWhateverTheOrderOfItsListings() {
        List<ObjectListing> listings = List.of(listing("TLIBB", ALL), listing("TLIBA", ObjectTypeSelection.of("*PGM")),
                listing("TLIBA", ALL), listing("QGPL", ObjectTypeSelection.of("*FILE")));
        List<CatalogOperation> reference = ExtractionPlanner.plan(request(true, listings.toArray(ObjectListing[]::new)));
        List<String> referenceKeys = reference.stream().map(ExtractionPlanner::canonicalKey).toList();
        for (int rotation = 0; rotation < listings.size(); rotation++) {
            List<ObjectListing> permuted = new ArrayList<>(listings);
            java.util.Collections.rotate(permuted, rotation);
            if (rotation % 2 == 1) {
                java.util.Collections.reverse(permuted);
            }
            List<CatalogOperation> again = ExtractionPlanner.plan(request(true, permuted.toArray(ObjectListing[]::new)));
            assertEquals(reference, again);
            assertEquals(referenceKeys, again.stream().map(ExtractionPlanner::canonicalKey).toList());
        }
        assertEquals(reference, ExtractionPlanner.plan(request(true, listings.toArray(ObjectListing[]::new))));
    }

    @Test
    void thePlanIsImmutable() {
        List<CatalogOperation> plan = ExtractionPlanner.plan(request(false, listing("TLIBA", ALL)));
        assertThrows(UnsupportedOperationException.class, () -> plan.add(new ListLibraries()));
        assertThrows(UnsupportedOperationException.class, () -> plan.remove(0));
    }

    // --- Pedido inválido ----------------------------------------------------------------------------------------

    @Test
    void anIncompleteRequestIsRejectedByItsContract() {
        var profile = TestSnapshots.profile();
        List<ObjectListing> none = List.of();
        assertThrows(InvariantViolationException.class,
                () -> new ExtractionRequest(null, "r", "v", profile, DataOrigin.SYNTHETIC, false, none));
        assertThrows(InvariantViolationException.class,
                () -> new ExtractionRequest(" ", "r", "v", profile, DataOrigin.SYNTHETIC, false, none));
        assertThrows(InvariantViolationException.class,
                () -> new ExtractionRequest("s", "", "v", profile, DataOrigin.SYNTHETIC, false, none));
        assertThrows(InvariantViolationException.class,
                () -> new ExtractionRequest("s", "r", null, profile, DataOrigin.SYNTHETIC, false, none));
        assertThrows(InvariantViolationException.class,
                () -> new ExtractionRequest("s", "r", "v", null, DataOrigin.SYNTHETIC, false, none));
        assertThrows(InvariantViolationException.class,
                () -> new ExtractionRequest("s", "r", "v", profile, null, false, none));
        assertThrows(InvariantViolationException.class,
                () -> new ExtractionRequest("s", "r", "v", profile, DataOrigin.SYNTHETIC, false, null));
        assertThrows(InvariantViolationException.class, () -> new ExtractionRequest("s", "r", "v", profile,
                DataOrigin.SYNTHETIC, false, Arrays.asList(listing("TLIBA", ALL), null)));
        assertThrows(InvariantViolationException.class, () -> new ObjectListing(null, ALL));
        assertThrows(InvariantViolationException.class, () -> new ObjectListing("TLIBA", null));
        assertThrows(InvariantViolationException.class, () -> ExtractionPlanner.plan(null));
    }

    @Test
    void theRequestKeepsAnImmutableCopyOfItsListings() {
        List<ObjectListing> listings = new ArrayList<>(List.of(listing("TLIBA", ALL)));
        ExtractionRequest r = new ExtractionRequest("s", "r", "v", TestSnapshots.profile(), DataOrigin.SYNTHETIC,
                false, listings);
        listings.add(listing("TLIBB", ALL));
        assertEquals(1, r.listings().size());
        assertThrows(UnsupportedOperationException.class, () -> r.listings().add(listing("TLIBC", ALL)));
    }

    @Test
    void theStructureAndAuthorisationOfLibrariesAreLeftToThePreflight() {
        // Unha biblioteca baleira ou fóra do perfil non se rexeita nin se elimina aquí: o preflight de C2
        // (PARAM-STRUCT-V1, ALLOWED_LIBRARIES) é quen informa de todos os rexeitamentos do plan.
        List<CatalogOperation> plan = ExtractionPlanner.plan(request(false, listing("", ALL), listing("TLIBX", ALL)));
        assertEquals(List.of("", "TLIBX"), libraries(plan));
    }

    // --- P-2: duplicados ----------------------------------------------------------------------------------------

    @Test
    void p2ARepeatedListingIsRejectedWithItsKeyAndPositions() {
        DuplicatePlanElement e = assertThrows(DuplicatePlanElement.class, () -> ExtractionPlanner.plan(request(true,
                listing("TLIBA", ALL), listing("TLIBB", ALL), listing("TLIBA", ALL))));
        assertEquals("{\"operation\":\"CATALOG.LIST_OBJECTS/1\",\"parameters\":{\"library\":\"TLIBA\",\"types\":\"ALL\"}}",
                e.canonicalKey());
        // Plan: 1 identidade, 2 perfil, 3 bibliotecas, 4 e 5 TLIBA ALL (repetido), 6 TLIBB.
        assertEquals(4, e.firstPosition());
        assertEquals(5, e.secondPosition());
        assertTrue(e.getMessage().contains(e.canonicalKey()));
    }

    @Test
    void p2TheSameTypeListWrittenInAnotherOrderIsAlsoADuplicate() {
        // ObjectTypeSelection ordena os tipos: as dúas seleccións teñen a mesma clave LIST:*FILE,*PGM.
        DuplicatePlanElement e = assertThrows(DuplicatePlanElement.class, () -> ExtractionPlanner.plan(request(false,
                listing("TLIBA", ObjectTypeSelection.of("*PGM", "*FILE")),
                listing("TLIBA", ObjectTypeSelection.of("*FILE", "*PGM")))));
        assertTrue(e.canonicalKey().contains("\"types\":\"LIST:*FILE,*PGM\""));
    }

    @Test
    void p2ThePlannerIsAPureFunctionWithoutCollaboratorsOrState() {
        // O planificador non pode chamar ao preflight nin ao provedor: non ten ningún colaborador nin estado
        // (sen campos de instancia, só constantes estáticas finais) e só recibe o pedido ou unha operación.
        for (Field f : ExtractionPlanner.class.getDeclaredFields()) {
            assertTrue(Modifier.isStatic(f.getModifiers()) && Modifier.isFinal(f.getModifiers()), f.getName());
        }
        Set<Class<?>> parameterTypes = new HashSet<>();
        for (Method m : ExtractionPlanner.class.getDeclaredMethods()) {
            if (Modifier.isPublic(m.getModifiers())) {
                parameterTypes.addAll(List.of(m.getParameterTypes()));
            }
        }
        assertEquals(Set.of(ExtractionRequest.class, CatalogOperation.class), parameterTypes);
        assertEquals(0, ExtractionPlanner.class.getConstructors().length);
    }

    // --- P-3: elementos distintos -------------------------------------------------------------------------------

    @Test
    void p3TheSameLibraryWithOtherTypesOrOtherLibrariesAreDistinctElements() {
        List<CatalogOperation> plan = ExtractionPlanner.plan(request(false, listing("TLIBA", ALL),
                listing("TLIBA", ObjectTypeSelection.of("*PGM")), listing("TLIBB", ALL)));
        assertEquals(5, plan.size());
        Set<String> keys = new HashSet<>(plan.stream().map(ExtractionPlanner::canonicalKey).toList());
        assertEquals(5, keys.size());
    }

    @Test
    void theKeyCannotBeForgedWithSeparatorsInsideALibraryName() {
        // CANON-V1 escapa as comiñas: unha biblioteca que contén o texto doutra clave non colisiona con ela.
        CatalogOperation honest = new ListObjects("TLIBA", ALL);
        CatalogOperation forged = new ListObjects("TLIBA\",\"types\":\"ALL", ObjectTypeSelection.of("X"));
        assertNotEquals(ExtractionPlanner.canonicalKey(honest), ExtractionPlanner.canonicalKey(forged));
        assertEquals(4, ExtractionPlanner.plan(request(false, listing("TLIBA", ALL),
                listing("TLIBA\",\"types\":\"ALL", ObjectTypeSelection.of("X")))).size());
    }

    // --- P-5: clave canónica ------------------------------------------------------------------------------------

    @Test
    void p5TheCanonicalKeyIsTheLiteralCanonicalJsonOfOperationAndParameters() {
        assertEquals("{\"operation\":\"CATALOG.SYSTEM_IDENTITY/1\",\"parameters\":{}}",
                ExtractionPlanner.canonicalKey(new SystemIdentity()));
        assertEquals("{\"operation\":\"CATALOG.SYSTEM_PROFILE/1\",\"parameters\":{}}",
                ExtractionPlanner.canonicalKey(new SystemProfileProbe()));
        assertEquals("{\"operation\":\"CATALOG.LIST_LIBRARIES/1\",\"parameters\":{}}",
                ExtractionPlanner.canonicalKey(new ListLibraries()));
        assertEquals("{\"operation\":\"CATALOG.LIST_OBJECTS/1\",\"parameters\":{\"library\":\"TLIBA\","
                        + "\"types\":\"LIST:*FILE,*PGM\"}}",
                ExtractionPlanner.canonicalKey(new ListObjects("TLIBA", ObjectTypeSelection.of("*PGM", "*FILE"))));
        assertThrows(InvariantViolationException.class, () -> ExtractionPlanner.canonicalKey(null));
    }

    static List<String> libraries(List<CatalogOperation> plan) {
        return plan.stream().filter(o -> o instanceof ListObjects).map(o -> ((ListObjects) o).library()).toList();
    }
}
