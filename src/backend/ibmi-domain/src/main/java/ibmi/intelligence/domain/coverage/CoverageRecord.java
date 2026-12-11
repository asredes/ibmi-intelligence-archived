package ibmi.intelligence.domain.coverage;

import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.extraction.ExtractionCapability;
import ibmi.intelligence.domain.extraction.ExtractionStep;
import ibmi.intelligence.domain.extraction.NotAttemptedReason;
import ibmi.intelligence.domain.extraction.RunInterruption;
import ibmi.intelligence.domain.extraction.StepExecution;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Cobertura dunha extracción sobre un ámbito, unha capacidade e, nas listaxes de obxectos, uns tipos
 * (B5.7, B5.10.3, G-4).
 *
 * <p>Os rexistros non se escriben a man: créanse con {@link #fromStep} (D-3, INV-COV-1, INV-COV-3, INV-COV-4)
 * ou con {@link #aggregate} (INV-COV-2). O snapshot recalcula cada rexistro e rexeita calquera que non coincida.
 *
 * @param objectTypes tipos cubertos: nas listaxes de obxectos (STEP), os pedidos polo paso; no agregado
 *                    de inventario de obxectos, todos os tipos; nulo nas demais capacidades
 * @param stepOrdinal paso (basis STEP) ou paso de enumeración do pai (basis AGGREGATE)
 * @param rowCount filas devoltas polo paso, se se coñecen (só STEP)
 * @param childScopes fillos esperados (só AGGREGATE), ordenados
 * @param reason explicación determinista do estado
 */
public record CoverageRecord(CoverageScope scope, ExtractionCapability capability, ObjectTypeSelection objectTypes,
                             CoverageState state, CoverageBasis basis, int stepOrdinal, Long rowCount,
                             List<CoverageScope> childScopes, String reason) {
    public CoverageRecord {
        Require.notNull(scope, "scope");
        Require.notNull(capability, "capability");
        Require.that((capability == ExtractionCapability.OBJECT_INVENTORY) == (objectTypes != null), "G-4",
                "a cobertura dun inventario de obxectos debe indicar os tipos cubertos, e só ela");
        Require.notNull(state, "state");
        Require.notNull(basis, "basis");
        Require.that(stepOrdinal >= 1, Require.MODEL, "stepOrdinal comeza en 1");
        childScopes = List.copyOf(new TreeSet<>(Require.noNullElements(childScopes, "childScopes")));
        Require.nonBlank(reason, "reason");
        if (basis == CoverageBasis.STEP) {
            Require.that(childScopes.isEmpty(), Require.MODEL, "un rexistro STEP non leva fillos");
        } else {
            Require.that(rowCount == null, Require.MODEL, "un rexistro AGGREGATE non leva rowCount");
        }
    }

    /**
     * Deriva a cobertura dun paso (D-3).
     * <ul>
     *   <li>Non intentado por POLICY → SCOPE_UNAVAILABLE_BY_POLICY (INV-COV-4: só desde a configuración do perfil).</li>
     *   <li>Non intentado por calquera outro motivo → SCOPE_NOT_ATTEMPTED.</li>
     *   <li>Executado: COMPLETED → SCOPE_COMPLETE; COMPLETED_WITH_WARNINGS → SCOPE_PARTIAL (INV-COV-3, PD-4: calquera
     *       aviso impide COMPLETE); UNAUTHORIZED → SCOPE_UNAUTHORIZED; UNAVAILABLE → SCOPE_UNAVAILABLE;
     *       FAILED → SCOPE_FAILED.</li>
     * </ul>
     * Os tipos cubertos son exactamente os pedidos polo paso (G-4).
     */
    public static CoverageRecord fromStep(ExtractionStep step) {
        CoverageState state;
        String reason;
        Long rows = null;
        switch (step.execution()) {
            case StepExecution.NotAttempted na -> {
                state = na.reason() == NotAttemptedReason.POLICY
                        ? CoverageState.SCOPE_UNAVAILABLE_BY_POLICY : CoverageState.SCOPE_NOT_ATTEMPTED;
                reason = "NOT_ATTEMPTED:" + na.reason().name()
                        + (na.policyRule() == null ? "" : ":" + na.policyRule().id());
            }
            case StepExecution.Executed ex -> {
                state = switch (ex.outcome()) {
                    case COMPLETED -> CoverageState.SCOPE_COMPLETE;
                    case COMPLETED_WITH_WARNINGS -> CoverageState.SCOPE_PARTIAL;
                    case UNAUTHORIZED -> CoverageState.SCOPE_UNAUTHORIZED;
                    case UNAVAILABLE -> CoverageState.SCOPE_UNAVAILABLE;
                    case FAILED -> CoverageState.SCOPE_FAILED;
                };
                boolean authWarning = ex.warnings().stream().anyMatch(w -> w.authorizationRelated());
                reason = "EXECUTED:" + ex.outcome().name() + (authWarning ? ":AUTHORIZATION_WARNING" : "");
                rows = ex.rowCount();
            }
        }
        return new CoverageRecord(step.scope(), step.capability(), step.objectTypes(), state, CoverageBasis.STEP,
                step.ordinal(), rows, List.of(), reason);
    }

    /**
     * Agrega o inventario de obxectos do ámbito SYSTEM (INV-COV-2, PD-3 modificada).
     *
     * <p>Requisitos: a enumeración é un rexistro STEP de LIBRARY_INVENTORY no ámbito SYSTEM. Os fillos esperados non
     * os elixe quen chama: o snapshot derívaos da enumeración e do ámbito do perfil e compróbaos.
     *
     * <p>Estado de cada fillo esperado, a partir dos seus rexistros STEP de OBJECT_INVENTORY:
     * <ul>
     *   <li>sen rexistros → SCOPE_NOT_ATTEMPTED;</li>
     *   <li>todos co mesmo estado S → S, salvo que S sexa SCOPE_COMPLETE e ningún rexistro cubra todos os tipos:
     *       entón SCOPE_PARTIAL (completo só para algúns tipos, G-4);</li>
     *   <li>estados distintos → SCOPE_PARTIAL.</li>
     * </ul>
     * O pai é SCOPE_COMPLETE só se a enumeración e todos os fillos o son. Se todos os estados coinciden, o pai toma
     * ese estado; noutro caso, SCOPE_PARTIAL. O detalle por fillo queda en {@code reason}.
     */
    public static CoverageRecord aggregate(CoverageRecord enumeration, Set<CoverageScope> expectedChildren,
                                           List<CoverageRecord> childRecords) {
        return aggregate(enumeration, expectedChildren, childRecords, null);
    }

    /**
     * Agregado tendo en conta unha interrupción (C5b, modelo I1-B3). Se a interrupción é unha listaxe de obxectos
     * dun fillo esperado, ese fillo conta un intento SCOPE_FAILED ademais dos seus rexistros STEP (non se crea ningún
     * rexistro STEP para a interrupción): sen outros rexistros queda SCOPE_FAILED; con outros estados, SCOPE_PARTIAL.
     * O detalle do fillo leva a nota {@code (INTERRUPTED:<causa>)}. Sen interrupción, o resultado é o de sempre.
     *
     * @param interruption interrupción da execución; nula se non houbo
     */
    public static CoverageRecord aggregate(CoverageRecord enumeration, Set<CoverageScope> expectedChildren,
                                           List<CoverageRecord> childRecords, RunInterruption interruption) {
        Require.notNull(enumeration, "enumeration");
        Require.that(enumeration.basis() == CoverageBasis.STEP
                        && enumeration.capability() == ExtractionCapability.LIBRARY_INVENTORY
                        && enumeration.scope().kind() == ScopeKind.SYSTEM, "INV-COV-2",
                "a enumeración dun agregado debe ser un paso LIBRARY_INVENTORY do ámbito SYSTEM");
        List<CoverageState> considered = new ArrayList<>();
        considered.add(enumeration.state());
        Map<CoverageScope, String> perChild = new LinkedHashMap<>();
        for (CoverageScope child : new TreeSet<>(expectedChildren)) {
            Require.that(child.kind() == ScopeKind.LIBRARY, "INV-COV-2", "os fillos do agregado son bibliotecas");
            List<CoverageRecord> records = childRecords.stream()
                    .filter(r -> r.basis() == CoverageBasis.STEP
                            && r.capability() == ExtractionCapability.OBJECT_INVENTORY && r.scope().equals(child))
                    .toList();
            boolean interrupted = interruption != null
                    && interruption.capability() == ExtractionCapability.OBJECT_INVENTORY
                    && interruption.scope().equals(child);
            List<CoverageState> states = new ArrayList<>(records.stream().map(CoverageRecord::state).toList());
            if (interrupted) {
                states.add(CoverageState.SCOPE_FAILED);
            }
            CoverageState childState;
            String note = "";
            if (states.isEmpty()) {
                childState = CoverageState.SCOPE_NOT_ATTEMPTED;
            } else if (states.stream().allMatch(s -> s == states.get(0))) {
                childState = states.get(0);
                if (childState == CoverageState.SCOPE_COMPLETE
                        && records.stream().noneMatch(r -> r.objectTypes().all())) {
                    childState = CoverageState.SCOPE_PARTIAL;
                    note = "(COMPLETE_ONLY_FOR_SOME_TYPES)";
                }
            } else {
                childState = CoverageState.SCOPE_PARTIAL;
            }
            if (interrupted) {
                note = note + "(INTERRUPTED:" + interruption.cause().name() + ")";
            }
            perChild.put(child, childState.name() + note);
            considered.add(childState);
        }
        Set<CoverageState> distinct = EnumSet.copyOf(considered);
        CoverageState state = distinct.size() == 1 ? considered.get(0) : CoverageState.SCOPE_PARTIAL;
        StringBuilder reason = new StringBuilder("AGGREGATE:enumeration=").append(enumeration.state().name());
        perChild.forEach((k, v) -> reason.append(';').append(k.key()).append('=').append(v));
        return new CoverageRecord(CoverageScope.system(), ExtractionCapability.OBJECT_INVENTORY,
                ObjectTypeSelection.allTypes(), state, CoverageBasis.AGGREGATE, enumeration.stepOrdinal(), null,
                List.copyOf(perChild.keySet()), reason.toString());
    }

    /** Orde determinista para a forma canónica. */
    public String sortKey() {
        return scope.key() + "|" + capability.name() + "|" + basis.name() + "|" + String.format("%09d", stepOrdinal);
    }
}
