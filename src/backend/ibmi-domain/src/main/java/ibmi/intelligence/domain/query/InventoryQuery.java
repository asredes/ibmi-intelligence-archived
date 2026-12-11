package ibmi.intelligence.domain.query;

import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.coverage.CoverageBasis;
import ibmi.intelligence.domain.coverage.CoverageRecord;
import ibmi.intelligence.domain.coverage.CoverageScope;
import ibmi.intelligence.domain.coverage.CoverageState;
import ibmi.intelligence.domain.extraction.ExtractionCapability;
import ibmi.intelligence.domain.extraction.ExtractionStep;
import ibmi.intelligence.domain.object.ObjectObservation;
import ibmi.intelligence.domain.snapshot.SnapshotData;
import java.util.List;
import java.util.Objects;

/**
 * Consultas de inventario sobre un snapshot. Lóxica pura, sen acceso a ningún sistema.
 *
 * <p>Regra de ausencia (INV-COV-5, G-4, PD-5, PD-10). Unha resposta ABSENT require todo o seguinte:
 * <ol>
 *   <li>os nomes (e o tipo, se se indica) cumpren {@link IbmiNameRule}; noutro caso, UNKNOWN {@code NAME_NOT_VALIDATED};</li>
 *   <li>hai rexistros STEP do ámbito e da capacidade que cobren o tipo consultado (unha consulta sen tipo só a cobre
 *       unha listaxe de todos os tipos); se hai rexistros pero ningún cobre o tipo, UNKNOWN {@code TYPES_NOT_COVERED};
 *       se non hai rexistros, UNKNOWN {@code NO_COVERAGE_FOR_SCOPE};</li>
 *   <li>todos eses rexistros son SCOPE_COMPLETE (PD-5: un reintento completo non anula un intento fallido);
 *       noutro caso, UNKNOWN {@code SCOPE_NOT_COMPLETE}.</li>
 * </ol>
 * A comparación de nomes e tipos é literal. Unha coincidencia literal sempre dá PRESENT.
 */
public final class InventoryQuery {
    private final SnapshotData data;

    public InventoryQuery(SnapshotData data) {
        this.data = Require.notNull(data, "data");
    }

    /** Bibliotecas observadas (obxectos *LIB en QSYS de pasos LIBRARY_INVENTORY). */
    public List<ObjectObservation> libraries() {
        return observationsOf(ExtractionCapability.LIBRARY_INVENTORY, null);
    }

    /** Obxectos observados nunha biblioteca. */
    public List<ObjectObservation> objectsIn(String library) {
        Require.nonBlank(library, "library");
        return observationsOf(ExtractionCapability.OBJECT_INVENTORY, library);
    }

    /** Rexistros STEP de cobertura dun ámbito e capacidade (todos os tipos). */
    public List<CoverageRecord> coverage(CoverageScope scope, ExtractionCapability capability) {
        return data.coverage().stream()
                .filter(c -> c.basis() == CoverageBasis.STEP && c.scope().equals(scope) && c.capability() == capability)
                .toList();
    }

    /** Existe a biblioteca? Ámbito consultado: enumeración de bibliotecas do sistema. */
    public InventoryAnswer findLibrary(String name) {
        Require.nonBlank(name, "name");
        List<ObjectObservation> matches = libraries().stream().filter(o -> o.key().name().equals(name)).toList();
        List<CoverageRecord> cov = coverage(CoverageScope.system(), ExtractionCapability.LIBRARY_INVENTORY);
        return answer(matches, cov, cov, IbmiNameRule.validName(name));
    }

    /**
     * Existe un obxecto nunha biblioteca? Ámbito consultado: o inventario de obxectos desa biblioteca para o tipo.
     *
     * @param type tipo exacto (por exemplo {@code *PGM}); nulo para calquera tipo
     */
    public InventoryAnswer findObject(String library, String name, String type) {
        Require.nonBlank(library, "library");
        Require.nonBlank(name, "name");
        List<ObjectObservation> matches = objectsIn(library).stream()
                .filter(o -> o.key().name().equals(name) && (type == null || o.key().type().equals(type)))
                .toList();
        List<CoverageRecord> all = coverage(CoverageScope.library(library), ExtractionCapability.OBJECT_INVENTORY);
        List<CoverageRecord> relevant = all.stream().filter(c -> c.objectTypes().covers(type)).toList();
        boolean namesValid = IbmiNameRule.validName(library) && IbmiNameRule.validName(name)
                && (type == null || IbmiNameRule.validType(type));
        return answer(matches, all, relevant, namesValid);
    }

    private InventoryAnswer answer(List<ObjectObservation> matches, List<CoverageRecord> all,
                                   List<CoverageRecord> relevant, boolean namesValid) {
        if (!matches.isEmpty()) {
            return new InventoryAnswer(AbsenceAnswer.PRESENT, matches, relevant, "FOUND");
        }
        if (!namesValid) {
            return new InventoryAnswer(AbsenceAnswer.UNKNOWN, List.of(), relevant, "NAME_NOT_VALIDATED");
        }
        if (all.isEmpty()) {
            return new InventoryAnswer(AbsenceAnswer.UNKNOWN, List.of(), relevant, "NO_COVERAGE_FOR_SCOPE");
        }
        if (relevant.isEmpty()) {
            return new InventoryAnswer(AbsenceAnswer.UNKNOWN, List.of(), relevant, "TYPES_NOT_COVERED");
        }
        if (relevant.stream().allMatch(c -> c.state() == CoverageState.SCOPE_COMPLETE)) {
            return new InventoryAnswer(AbsenceAnswer.ABSENT, List.of(), relevant, "SCOPE_COMPLETE");
        }
        return new InventoryAnswer(AbsenceAnswer.UNKNOWN, List.of(), relevant, "SCOPE_NOT_COMPLETE");
    }

    private List<ObjectObservation> observationsOf(ExtractionCapability capability, String library) {
        return data.observations().stream().filter(o -> {
            ExtractionStep s = data.step(o.stepOrdinal()).orElseThrow();
            return s.capability() == capability
                    && (library == null || Objects.equals(s.scope().library(), library));
        }).toList();
    }
}
