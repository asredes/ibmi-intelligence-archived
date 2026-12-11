package ibmi.intelligence.application.extraction;

import ibmi.intelligence.application.catalog.operation.CatalogOperation;
import ibmi.intelligence.domain.coverage.CoverageScope;
import ibmi.intelligence.domain.coverage.ObjectTypeSelection;
import ibmi.intelligence.domain.extraction.ExtractionCapability;
import ibmi.intelligence.domain.extraction.ExtractionStep;
import ibmi.intelligence.domain.extraction.RunInterruption;
import ibmi.intelligence.domain.snapshot.Snapshot;
import java.util.List;
import java.util.Objects;
import java.util.SortedMap;

/**
 * Correspondencia entre o plan orixinal e o snapshot (PS-1, I-1_C5D.md §2.1).
 *
 * <p>Cada elemento do plan corresponde a exactamente unha representación no snapshot: un {@link ExtractionStep} ou a
 * {@link RunInterruption}. Sexa N o número de elementos do plan:
 * <ul>
 *   <li>sen interrupción, hai N pasos e o paso de ordinal j é o elemento j;</li>
 *   <li>con interrupción e {@code afterOrdinal = k}, hai N−1 pasos: o paso j ≤ k é o elemento j, a interrupción é o
 *       elemento k+1 e o paso j > k é o elemento j+1. A interrupción non ocupa ordinal (D-3).</li>
 * </ul>
 * A comparación é posición a posición: identificador da operación, capacidade, ámbito, tipos e parámetros literais. A
 * clave canónica (PS-2) non se usa como identificador: un plan pode repetila e distínguese pola posición.
 *
 * <p><b>Validez interna fronte a correspondencia.</b> As invariantes internas do snapshot (ordinais consecutivos,
 * {@code afterOrdinal} en rango, {@code C5B-INTERRUPTION}, B2.2-2…) compróbaas o dominio ao construír o
 * {@link Snapshot}; esta clase non as substitúe nin as relaxa. A correspondencia co plan histórico só se pode
 * comprobar co plan orixinal, que o snapshot non garda: non hai ningunha variante sen plan.
 */
public final class PlanCorrespondence {
    /** Regra que aplica esta comprobación. */
    public static final String RULE = "PS-1";

    private PlanCorrespondence() {
    }

    /**
     * Comproba que o snapshot representa, posición a posición, o plan orixinal.
     *
     * @param originalPlan plan executado, obrigatorio e sen elementos nulos
     * @param snapshot snapshot construído ou cargado, obrigatorio
     * @throws IllegalArgumentException se falta o plan, o snapshot ou algún elemento do plan (erro de contrato)
     * @throws Mismatch se o snapshot non corresponde ao plan
     */
    public static void verify(List<CatalogOperation> originalPlan, Snapshot snapshot) {
        if (originalPlan == null) {
            throw new IllegalArgumentException(RULE + ": o plan orixinal é obrigatorio; sen el non se pode comprobar "
                    + "a correspondencia co plan, só as invariantes internas do snapshot");
        }
        if (snapshot == null) {
            throw new IllegalArgumentException(RULE + ": o snapshot é obrigatorio");
        }
        for (int i = 0; i < originalPlan.size(); i++) {
            if (originalPlan.get(i) == null) {
                throw new IllegalArgumentException(RULE + ": o elemento " + (i + 1) + " do plan é nulo");
            }
        }
        List<ExtractionStep> steps = snapshot.data().steps();
        RunInterruption interruption = snapshot.data().interruption();
        int n = originalPlan.size();
        int expectedSteps = interruption == null ? n : n - 1;
        if (steps.size() != expectedSteps) {
            String expected = interruption == null ? n + " pasos"
                    : n == 0 ? "ningunha representación" : (n - 1) + " pasos e unha interrupción";
            throw new Mismatch(0, "snapshot", "length", expected,
                    steps.size() + " pasos" + (interruption == null ? "" : " e unha interrupción"));
        }
        int k = interruption == null ? n : interruption.afterOrdinal();
        for (int position = 1; position <= n; position++) {
            CatalogOperation expected = originalPlan.get(position - 1);
            if (interruption != null && position == k + 1) {
                compare(position, "interrupción", expected, interruption.operation(), interruption.capability(),
                        interruption.scope(), interruption.objectTypes(), interruption.parameters());
            } else {
                // O dominio garante ordinais consecutivos desde 1 e a lista ordenada: o índice é o ordinal − 1.
                int ordinal = interruption != null && position > k + 1 ? position - 1 : position;
                ExtractionStep step = steps.get(ordinal - 1);
                compare(position, "paso " + ordinal, expected, step.operation(), step.capability(), step.scope(),
                        step.objectTypes(), step.parameters());
            }
        }
    }

    private static void compare(int position, String representation, CatalogOperation expected, String operation,
                                ExtractionCapability capability, CoverageScope scope, ObjectTypeSelection objectTypes,
                                SortedMap<String, String> parameters) {
        check(position, representation, "operation", expected.kind().id(), operation);
        check(position, representation, "capability", expected.kind().capability(), capability);
        check(position, representation, "scope", expected.scope(), scope);
        check(position, representation, "objectTypes", expected.objectTypes(), objectTypes);
        check(position, representation, "parameters", expected.parameters(), parameters);
    }

    private static void check(int position, String representation, String field, Object expected, Object actual) {
        if (!Objects.equals(expected, actual)) {
            throw new Mismatch(position, representation, field, String.valueOf(expected), String.valueOf(actual));
        }
    }

    /** O snapshot non corresponde ao plan orixinal (PS-1). */
    public static final class Mismatch extends RuntimeException {
        private final int planPosition;
        private final String representation;
        private final String field;
        private final String expected;
        private final String actual;

        /**
         * @param planPosition posición do elemento do plan (desde 1); 0 se a diferenza é da lonxitude
         * @param representation representación comparada no snapshot ({@code paso j}, {@code interrupción} ou
         *                       {@code snapshot})
         * @param field campo que difire
         */
        public Mismatch(int planPosition, String representation, String field, String expected, String actual) {
            super(RULE + ": o snapshot non corresponde ao plan orixinal"
                    + (planPosition > 0 ? " no elemento " + planPosition : "") + " (" + representation + ", " + field
                    + "): esperado " + expected + ", atopado " + actual);
            this.planPosition = planPosition;
            this.representation = representation;
            this.field = field;
            this.expected = expected;
            this.actual = actual;
        }

        public int planPosition() {
            return planPosition;
        }

        public String representation() {
            return representation;
        }

        public String field() {
            return field;
        }

        public String expected() {
            return expected;
        }

        public String actual() {
            return actual;
        }
    }
}
