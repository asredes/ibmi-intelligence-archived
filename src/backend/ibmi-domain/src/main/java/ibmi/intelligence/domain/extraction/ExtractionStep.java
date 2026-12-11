package ibmi.intelligence.domain.extraction;

import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.coverage.CoverageScope;
import ibmi.intelligence.domain.coverage.ObjectTypeSelection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Unha operación planificada dunha ExtractionRun (B5.4), executada ou non (D-3).
 *
 * @param ordinal orde no plan, desde 1
 * @param operation identificador da operación tipada (a allowlist defínese na capa de aplicación)
 * @param capability capacidade á que pertence
 * @param scope ámbito pedido
 * @param objectTypes tipos de obxecto pedidos (G-4): obrigatorio en OBJECT_INVENTORY e nulo no resto
 * @param parameters parámetros da operación (ordenados)
 * @param assumptionIds supostos PV-xx dos que depende o dato (B4.12), ordenados
 * @param execution estado de execución
 */
public record ExtractionStep(int ordinal, String operation, ExtractionCapability capability, CoverageScope scope,
                             ObjectTypeSelection objectTypes, SortedMap<String, String> parameters,
                             List<String> assumptionIds, StepExecution execution) {
    public ExtractionStep {
        Require.that(ordinal >= 1, Require.MODEL, "o ordinal do paso comeza en 1");
        Require.nonBlank(operation, "operation");
        Require.notNull(capability, "capability");
        Require.notNull(scope, "scope");
        if (capability == ExtractionCapability.OBJECT_INVENTORY) {
            Require.that(objectTypes != null, "G-4", "unha listaxe de obxectos debe declarar os tipos pedidos");
        } else {
            Require.that(objectTypes == null, "G-4", "só as listaxes de obxectos declaran tipos pedidos");
        }
        Require.notNull(parameters, "parameters");
        for (Map.Entry<String, String> e : parameters.entrySet()) {
            Require.nonBlank(e.getKey(), "parameters.key");
            Require.notNull(e.getValue(), "parameters[" + e.getKey() + "]");
        }
        parameters = Collections.unmodifiableSortedMap(new TreeMap<>(parameters));
        assumptionIds = Require.noNullElements(assumptionIds, "assumptionIds").stream().sorted().distinct().toList();
        Require.notNull(execution, "execution");
    }

    public boolean executed() {
        return execution instanceof StepExecution.Executed;
    }

    public StepExecution.Executed executedOrThrow() {
        if (execution instanceof StepExecution.Executed e) {
            return e;
        }
        throw new IllegalStateException("o paso " + ordinal + " non se executou");
    }
}
