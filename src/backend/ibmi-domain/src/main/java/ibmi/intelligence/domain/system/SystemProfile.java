package ibmi.intelligence.domain.system;

import ibmi.intelligence.domain.common.Require;
import java.util.Comparator;
import java.util.List;

/**
 * Perfil do sistema nunha ExtractionRun (B5.1; RESEARCH_BASELINE §2.4): release, grupos PTF e CCSID do traballo,
 * tal como se observaron. A existencia de servizos e columnas exprésase como {@link Capability}.
 * Un valor nulo significa "non observado", nunca "non existe".
 */
public record SystemProfile(String releaseRaw, List<PtfGroupObservation> ptfGroups, String jobCcsidRaw,
                            List<String> evidenceIds) {
    public SystemProfile {
        ptfGroups = Require.noNullElements(ptfGroups, "ptfGroups").stream()
                .sorted(Comparator.comparing(PtfGroupObservation::groupId)).toList();
        evidenceIds = Require.noNullElements(evidenceIds, "evidenceIds").stream().sorted().distinct().toList();
        long distinctGroups = ptfGroups.stream().map(PtfGroupObservation::groupId).distinct().count();
        Require.that(distinctGroups == ptfGroups.size(), Require.MODEL, "grupo PTF duplicado");
        Require.that(!evidenceIds.isEmpty(), "INV-EV-1", "o perfil do sistema debe apoiarse en polo menos unha evidencia");
    }
}
