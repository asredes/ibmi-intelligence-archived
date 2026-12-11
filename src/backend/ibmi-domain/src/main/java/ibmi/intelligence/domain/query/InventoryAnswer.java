package ibmi.intelligence.domain.query;

import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.coverage.CoverageRecord;
import ibmi.intelligence.domain.object.ObjectObservation;
import java.util.List;

/**
 * Resultado dunha consulta de existencia, coa cobertura que a sustenta.
 *
 * @param reason motivo determinista: {@code FOUND}, {@code SCOPE_COMPLETE}, {@code NO_COVERAGE_FOR_SCOPE}
 *               ou {@code SCOPE_NOT_COMPLETE}
 */
public record InventoryAnswer(AbsenceAnswer answer, List<ObjectObservation> matches, List<CoverageRecord> coverage,
                              String reason) {
    public InventoryAnswer {
        Require.notNull(answer, "answer");
        matches = List.copyOf(Require.noNullElements(matches, "matches"));
        coverage = List.copyOf(Require.noNullElements(coverage, "coverage"));
        Require.nonBlank(reason, "reason");
        Require.that((answer == AbsenceAnswer.PRESENT) == !matches.isEmpty(), "INV-COV-5",
                "PRESENT se e só se hai coincidencias");
        if (answer == AbsenceAnswer.ABSENT) {
            Require.that(!coverage.isEmpty() && coverage.stream()
                            .allMatch(c -> c.state() == ibmi.intelligence.domain.coverage.CoverageState.SCOPE_COMPLETE),
                    "INV-COV-5", "ABSENT só se a cobertura de todo o ámbito é SCOPE_COMPLETE");
        }
    }
}
