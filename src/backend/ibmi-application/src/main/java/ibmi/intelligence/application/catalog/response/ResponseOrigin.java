package ibmi.intelligence.application.catalog.response;

import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.hash.HashValue;
import ibmi.intelligence.domain.snapshot.Assumption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Procedencia dos bytes recibidos. Na pista L só existe a reprodución de gravacións; non se declaran orixes futuras
 * antes de tempo.
 *
 * <p><b>Supostos da fonte (C3-D3).</b> Unha fonte sintética declara o que os seus bytes <b>non</b> validan (supostos
 * {@code PV-}, B4.12). Son unha propiedade da fonte: o mesmo sobre que os declara é o que identifica
 * {@code sourceHash}. A obriga de declaralos é específica de {@link Kind#REPLAYED_RECORDING}; un tipo de orixe futuro
 * definirá a súa propia regra e non ten que inventar supostos de gravación. Quen constrúe o paso (C4/C5) copia os
 * identificadores a {@code ExtractionStep.assumptionIds}; esta clase non constrúe pasos nin snapshots.
 *
 * @param kind tipo de orixe
 * @param sourceId identificador da fonte (por exemplo, a gravación reproducida)
 * @param sourceHash hash da fonte, se se coñece; opcional
 * @param sourceAssumptions supostos declarados pola fonte, ordenados por identificador e sen identificadores
 *        repetidos. Obrigatorios e non baleiros para {@link Kind#REPLAYED_RECORDING}
 */
public record ResponseOrigin(Kind kind, String sourceId, HashValue sourceHash, List<Assumption> sourceAssumptions) {
    public enum Kind {
        /** Os bytes proceden dunha gravación reproducida (provedor REPLAY, Etapa C3). */
        REPLAYED_RECORDING
    }

    public ResponseOrigin {
        Require.notNull(kind, "kind");
        Require.nonBlank(sourceId, "sourceId");
        Require.noNullElements(sourceAssumptions, "sourceAssumptions");
        Set<String> ids = new HashSet<>();
        for (Assumption a : sourceAssumptions) {
            Require.that(ids.add(a.id()), "C3-D3", "suposto repetido na fonte " + sourceId + ": " + a.id());
        }
        if (kind == Kind.REPLAYED_RECORDING) {
            Require.that(!sourceAssumptions.isEmpty(), "C3-D3",
                    "unha gravación reproducida debe declarar polo menos un suposto PV- (B4.12): " + sourceId);
        }
        List<Assumption> sorted = new ArrayList<>(sourceAssumptions);
        sorted.sort(Comparator.comparing(Assumption::id));
        sourceAssumptions = List.copyOf(sorted);
    }

    /** Identificadores dos supostos, na orde de {@link #sourceAssumptions()}. */
    public List<String> sourceAssumptionIds() {
        return sourceAssumptions.stream().map(Assumption::id).toList();
    }
}
