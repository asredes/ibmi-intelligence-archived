package ibmi.intelligence.application.extraction;

import static ibmi.intelligence.application.extraction.ExtractionPlannerTest.ALL;
import static ibmi.intelligence.application.extraction.ExtractionPlannerTest.listing;
import static ibmi.intelligence.application.extraction.ExtractionPlannerTest.request;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.application.catalog.operation.CatalogOperation;
import ibmi.intelligence.application.catalog.operation.ListLibraries;
import ibmi.intelligence.application.catalog.operation.ListObjects;
import ibmi.intelligence.application.catalog.operation.SystemIdentity;
import ibmi.intelligence.application.catalog.operation.SystemProfileProbe;
import ibmi.intelligence.application.extraction.PlanCorrespondence.Mismatch;
import ibmi.intelligence.application.extraction.PlanSnapshots.Rep;
import ibmi.intelligence.domain.C5bSnapshots;
import ibmi.intelligence.domain.coverage.CoverageScope;
import ibmi.intelligence.domain.coverage.ObjectTypeSelection;
import ibmi.intelligence.domain.extraction.ExtractionStep;
import ibmi.intelligence.domain.extraction.NotAttemptedReason;
import ibmi.intelligence.domain.extraction.RunState;
import ibmi.intelligence.domain.extraction.StepExecution;
import ibmi.intelligence.domain.query.AbsenceAnswer;
import ibmi.intelligence.domain.query.InventoryQuery;
import ibmi.intelligence.domain.snapshot.Snapshot;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

/** Correspondencia plan–snapshot de C5d-1 (PS-1, PS-2): tests C-2, C-8 e P-4 e os casos límite da §2.1. */
class PlanCorrespondenceTest {
    /** 1 identidade, 2 perfil, 3 bibliotecas, 4 TLIBA ALL, 5 TLIBA *PGM, 6 TLIBB ALL, 7 TLIBX ALL (non permitida). */
    static final List<CatalogOperation> PLAN = ExtractionPlanner.plan(request(true, listing("TLIBX", ALL),
            listing("TLIBB", ALL), listing("TLIBA", ObjectTypeSelection.of("*PGM")), listing("TLIBA", ALL)));
    /** O mesmo plan sen TLIBX, para poder interromper o último elemento (B2.2-5 prohibe interromper TLIBX). */
    static final List<CatalogOperation> ALLOWED_PLAN = PLAN.subList(0, 6);

    static Mismatch mismatch(List<CatalogOperation> plan, Snapshot snapshot) {
        return assertThrows(Mismatch.class, () -> PlanCorrespondence.verify(plan, snapshot));
    }

    @Test
    void theReferencePlanHasTheExpectedShape() {
        assertEquals(7, PLAN.size());
        assertEquals(new ListObjects("TLIBX", ALL), PLAN.get(6));
    }

    // --- Correspondencia correcta (PS-1) ------------------------------------------------------------------------

    @Test
    void withoutInterruptionEveryElementIsTheStepWithTheSameOrdinal() {
        Snapshot s = PlanSnapshots.complete("c5d1-complete", PLAN);
        assertNull(s.data().interruption());
        assertEquals(PLAN.size(), s.data().steps().size());
        assertDoesNotThrow(() -> PlanCorrespondence.verify(PLAN, s));
        // TLIBX é un paso POLICY: segue sendo a representación do elemento 7.
        assertEquals(NotAttemptedReason.POLICY,
                ((StepExecution.NotAttempted) s.data().steps().get(6).execution()).reason());
    }

    @Test
    void anInterruptionOfTheFirstElementRepresentsTheIdentity() {
        Snapshot s = PlanSnapshots.interrupted("c5d1-k0", PLAN, 0);
        assertEquals(0, s.data().interruption().afterOrdinal());
        assertEquals(PLAN.size() - 1, s.data().steps().size());
        assertEquals(new SystemIdentity().kind().id(), s.data().interruption().operation());
        // Os pasos son os elementos 2..N: RUN_ABORTED, e POLICY para TLIBX.
        for (ExtractionStep step : s.data().steps()) {
            assertInstanceOf(StepExecution.NotAttempted.class, step.execution());
        }
        assertDoesNotThrow(() -> PlanCorrespondence.verify(PLAN, s));
    }

    @Test
    void anInterruptionInTheMiddleShiftsTheLaterStepsByOne() {
        // k = 3: os pasos 1..3 son os elementos 1..3, a interrupción é o elemento 4 e o paso j > 3 é o elemento j+1.
        Snapshot s = PlanSnapshots.interrupted("c5d1-k3", PLAN, 3);
        assertEquals(3, s.data().interruption().afterOrdinal());
        assertEquals(PLAN.get(3).parameters(), s.data().interruption().parameters());
        List<ExtractionStep> steps = s.data().steps();
        assertEquals(6, steps.size());
        assertEquals(PLAN.get(4).parameters(), steps.get(3).parameters());
        assertEquals(PLAN.get(5).parameters(), steps.get(4).parameters());
        assertEquals(PLAN.get(6).parameters(), steps.get(5).parameters());
        assertEquals(NotAttemptedReason.RUN_ABORTED,
                ((StepExecution.NotAttempted) steps.get(3).execution()).reason());
        assertDoesNotThrow(() -> PlanCorrespondence.verify(PLAN, s));
    }

    @Test
    void anInterruptionOfTheLastElementLeavesNoLaterSteps() {
        int k = ALLOWED_PLAN.size() - 1;
        Snapshot s = PlanSnapshots.interrupted("c5d1-klast", ALLOWED_PLAN, k);
        assertEquals(k, s.data().interruption().afterOrdinal());
        assertEquals(k, s.data().steps().size());
        assertEquals(ALLOWED_PLAN.get(k).parameters(), s.data().interruption().parameters());
        assertDoesNotThrow(() -> PlanCorrespondence.verify(ALLOWED_PLAN, s));
    }

    @Test
    void everyInterruptionPositionCorrespondsToItsPlan() {
        for (int k = 0; k < ALLOWED_PLAN.size(); k++) {
            Snapshot s = PlanSnapshots.interrupted("c5d1-k-" + k, ALLOWED_PLAN, k);
            assertDoesNotThrow(() -> PlanCorrespondence.verify(ALLOWED_PLAN, s), "k = " + k);
        }
    }

    @Test
    void anIdentityAbortHasNStepsAndNoInterruption() {
        // Caso C da §5.5: o paso de identidade existe (FAILED) e o resto non se intenta; non hai interrupción.
        Snapshot s = PlanSnapshots.identityAborted("c5d1-identity", PLAN);
        assertEquals(RunState.ABORTED, s.data().run().state());
        assertNull(s.data().interruption());
        assertEquals(PLAN.size(), s.data().steps().size());
        assertDoesNotThrow(() -> PlanCorrespondence.verify(PLAN, s));
    }

    // --- O elemento k+1 é exactamente a interrupción ------------------------------------------------------------

    @Test
    void theInterruptionMustBeTheElementAfterK() {
        // Interrupción que representa o elemento 5 colocada despois do paso 3: o elemento 4 queda desprazado.
        List<Rep> reps = PlanSnapshots.reps(PLAN);
        List<Rep> steps = new ArrayList<>(reps);
        Rep interrupted = steps.remove(4);
        Snapshot s = PlanSnapshots.build("c5d1-wrong-k", steps, 3, interrupted, false, Set.of());
        Mismatch m = mismatch(PLAN, s);
        assertEquals(4, m.planPosition());
        assertEquals("interrupción", m.representation());
        assertEquals("objectTypes", m.field());
    }

    @Test
    void anInterruptedSnapshotDoesNotCorrespondToThePlanWithoutTheInterruptedElement() {
        // Os N−1 pasos coinciden cun plan de N−1 elementos, pero entón a interrupción non representaría nada.
        Snapshot s = PlanSnapshots.interrupted("c5d1-k3-short", PLAN, 3);
        List<CatalogOperation> withoutInterrupted = new ArrayList<>(PLAN);
        withoutInterrupted.remove(3);
        Mismatch m = mismatch(withoutInterrupted, s);
        assertEquals("length", m.field());
    }

    // --- C-2: snapshot alterado ou plan distinto ----------------------------------------------------------------

    @Test
    void c2AMissingStepIsDetected() {
        // Un snapshot sen interrupción non pode ocultar un elemento do plan.
        Snapshot s = PlanSnapshots.complete("c5d1-missing", PLAN.subList(0, 6));
        Mismatch m = mismatch(PLAN, s);
        assertEquals(0, m.planPosition());
        assertEquals("length", m.field());
        assertEquals("7 pasos", m.expected());
        assertEquals("6 pasos", m.actual());
    }

    @Test
    void c2AnAdditionalStepIsDetected() {
        List<CatalogOperation> longer = new ArrayList<>(PLAN);
        longer.add(new ListObjects("TLIBB", ObjectTypeSelection.of("*FILE")));
        Mismatch m = mismatch(PLAN, PlanSnapshots.complete("c5d1-extra", longer));
        assertEquals("length", m.field());
    }

    @Test
    void c2ADisplacedStepIsDetected() {
        List<CatalogOperation> swapped = new ArrayList<>(PLAN);
        Collections.swap(swapped, 3, 4);
        Mismatch m = mismatch(PLAN, PlanSnapshots.complete("c5d1-swapped", swapped));
        assertEquals(4, m.planPosition());
        assertEquals("paso 4", m.representation());
        assertEquals("objectTypes", m.field());
    }

    @Test
    void c2ADifferentOperationIsDetected() {
        List<CatalogOperation> other = new ArrayList<>(PLAN);
        other.set(1, new ListLibraries());
        other.set(2, new SystemProfileProbe());
        Mismatch m = mismatch(PLAN, PlanSnapshots.complete("c5d1-operation", other));
        assertEquals(2, m.planPosition());
        assertEquals("operation", m.field());
        assertEquals("CATALOG.SYSTEM_PROFILE/1", m.expected());
        assertEquals("CATALOG.LIST_LIBRARIES/1", m.actual());
    }

    @Test
    void c2ADifferentLibraryIsDetected() {
        List<CatalogOperation> other = new ArrayList<>(PLAN);
        other.set(5, new ListObjects("TLIBA", ObjectTypeSelection.of("*FILE")));
        Mismatch m = mismatch(PLAN, PlanSnapshots.complete("c5d1-parameter", other));
        assertEquals(6, m.planPosition());
        assertEquals("scope", m.field());
    }

    @Test
    void c2ADifferentLiteralParameterIsDetected() {
        // Mesma operación, capacidade, ámbito e tipos, pero un parámetro máis: só difiren os parámetros literais.
        List<Rep> reps = new ArrayList<>(PlanSnapshots.reps(PLAN));
        Rep four = reps.get(3);
        TreeMap<String, String> parameters = new TreeMap<>(four.parameters());
        parameters.put("extra", "SINTÉTICO");
        reps.set(3, new Rep(four.operation(), four.capability(), four.scope(), four.types(), parameters));
        Mismatch m = mismatch(PLAN, PlanSnapshots.build("c5d1-literal", reps, null, null, false, Set.of()));
        assertEquals(4, m.planPosition());
        assertEquals("parameters", m.field());
    }

    @Test
    void c2AStepWhoseScopeDisagreesWithItsParametersIsDetected() {
        // O dominio non relaciona ámbito e parámetros: este snapshot é válido, pero non é o elemento 6 do plan.
        List<Rep> reps = new ArrayList<>(PlanSnapshots.reps(PLAN));
        Rep six = reps.get(5);
        reps.set(5, new Rep(six.operation(), six.capability(), CoverageScope.library("TLIBA"), six.types(),
                six.parameters()));
        Mismatch m = mismatch(PLAN, PlanSnapshots.build("c5d1-scope", reps, null, null, false, Set.of()));
        assertEquals(6, m.planPosition());
        assertEquals("scope", m.field());
    }

    @Test
    void c2ADifferentPlanOrderOrLengthIsDetected() {
        Snapshot s = PlanSnapshots.complete("c5d1-plan", PLAN);
        List<CatalogOperation> reordered = new ArrayList<>(PLAN);
        Collections.swap(reordered, 4, 5);
        assertEquals(5, mismatch(reordered, s).planPosition());
        assertEquals("length", mismatch(PLAN.subList(0, 6), s).field());
        List<CatalogOperation> longer = new ArrayList<>(PLAN);
        longer.add(new ListObjects("TLIBB", ObjectTypeSelection.of("*FILE")));
        assertEquals("length", mismatch(longer, s).field());
        assertEquals("length", mismatch(List.of(), s).field());
    }

    @Test
    void c2AValidSnapshotOfAnotherPlanDoesNotCorrespond() {
        // Fixture histórico I1-B3 de C5b: válido no dominio, pero os seus pasos non son operacións de C2.
        Snapshot historical = C5bSnapshots.interrupted("c5b-interrupted", "r1", PlanSnapshots.T);
        List<CatalogOperation> sameShape = List.of(new SystemIdentity(), new ListLibraries(),
                new ListObjects("TLIBA", ALL), new ListObjects("TLIBB", ALL), new ListObjects("TLIBX", ALL),
                new SystemProfileProbe());
        Mismatch m = mismatch(sameShape, historical);
        assertEquals(1, m.planPosition());
        assertEquals("operation", m.field());
        assertEquals("TEST_OP_SYSTEM_IDENTITY", m.actual());
    }

    // --- C-8: plan obrigatorio ----------------------------------------------------------------------------------

    @Test
    void c8WithoutTheOriginalPlanTheCorrespondenceCannotBeVerified() {
        Snapshot s = PlanSnapshots.complete("c5d1-noplan", PLAN);
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> PlanCorrespondence.verify(null, s));
        assertTrue(e.getMessage().contains("plan orixinal é obrigatorio"));
        assertThrows(IllegalArgumentException.class, () -> PlanCorrespondence.verify(PLAN, null));
        assertThrows(IllegalArgumentException.class,
                () -> PlanCorrespondence.verify(Arrays.asList(new SystemIdentity(), null), s));
        // Non hai ningunha variante só co snapshot.
        assertEquals(1, Arrays.stream(PlanCorrespondence.class.getDeclaredMethods())
                .filter(m -> m.getName().equals("verify")).count());
        assertEquals(2, Arrays.stream(PlanCorrespondence.class.getDeclaredMethods())
                .filter(m -> m.getName().equals("verify")).findFirst().orElseThrow().getParameterCount());
    }

    @Test
    void anEmptyPlanOnlyCorrespondsToNoRepresentation() {
        Mismatch m = mismatch(List.of(), PlanSnapshots.interrupted("c5d1-empty", ALLOWED_PLAN, 2));
        assertEquals("length", m.field());
        assertEquals("ningunha representación", m.expected());
    }

    // --- P-4: reintentos lexítimos (PS-2, PD-5) -----------------------------------------------------------------

    @Test
    void p4RepeatedKeysInASnapshotAreComparedByPosition() {
        // Escenario de InventoryQueryTest.e13RetryAfterFailureStaysUnknown reconstruído aquí: os pasos 4 e 7 teñen a
        // mesma clave (TLIBA, ALL); o 4 complétase sen filas e o 7 falla.
        List<CatalogOperation> retryPlan = List.of(new SystemIdentity(), new SystemProfileProbe(), new ListLibraries(),
                new ListObjects("TLIBA", ALL), new ListObjects("TLIBB", ALL), new ListObjects("TLIBX", ALL),
                new ListObjects("TLIBA", ALL));
        assertEquals(ExtractionPlanner.canonicalKey(retryPlan.get(3)), ExtractionPlanner.canonicalKey(retryPlan.get(6)));
        Snapshot s = PlanSnapshots.build("c5d1-retry", PlanSnapshots.reps(retryPlan), null, null, false, Set.of(4));

        // O snapshot é válido no dominio e a consulta responde UNKNOWN, como en e13.
        var answer = new InventoryQuery(s.data()).findObject("TLIBA", "PGMQ", "*PGM");
        assertEquals(AbsenceAnswer.UNKNOWN, answer.answer());
        assertEquals("SCOPE_NOT_COMPLETE", answer.reason());

        // A correspondencia compara por posición: o plan con claves repetidas corresponde.
        assertDoesNotThrow(() -> PlanCorrespondence.verify(retryPlan, s));
        // A repetición non fai intercambiables as posicións: mover o reintento detéctase.
        List<CatalogOperation> moved = new ArrayList<>(retryPlan);
        Collections.swap(moved, 5, 6);
        assertEquals(6, mismatch(moved, s).planPosition());

        // O planificador non produce ese plan: rexeita o pedido repetido (PS-2).
        assertThrows(DuplicatePlanElement.class, () -> ExtractionPlanner.plan(request(true, listing("TLIBA", ALL),
                listing("TLIBB", ALL), listing("TLIBX", ALL), listing("TLIBA", ALL))));
    }
}
