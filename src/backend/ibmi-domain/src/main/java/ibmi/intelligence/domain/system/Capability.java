package ibmi.intelligence.domain.system;

import ibmi.intelligence.domain.common.Require;
import java.util.List;

/**
 * Capacidade (B5.1): (nome, estado, evidencia). O nome é libre e descritivo
 * (por exemplo {@code CATALOG.OBJECT_STATISTICS} ou {@code CATALOG.OBJECT_STATISTICS.COLUMN.OBJCREATED}).
 *
 * <p>Invariantes:
 * <ul>
 *   <li>PD-9 (rexeitada na Etapa B′): en I-1 non existe ningunha política formal de capacidades, polo que
 *       {@code UNAVAILABLE_BY_POLICY} non se pode asignar a unha capacidade. Cando exista unha política, terá
 *       unha regra explícita en {@link PolicyRule}.</li>
 *   <li>AVAILABLE, UNAVAILABLE e UNAUTHORIZED requiren evidencia. UNKNOWN pode non tela.</li>
 *   <li>PD-12: {@code assumptionIds} cita os supostos PV- dos que depende; obrigatorio en snapshots sintéticos.</li>
 * </ul>
 */
public record Capability(String name, CapabilityState state, String detail, List<String> evidenceIds,
                         List<String> assumptionIds) {
    public Capability {
        Require.nonBlank(name, "name");
        Require.notNull(state, "state");
        evidenceIds = Require.noNullElements(evidenceIds, "evidenceIds").stream().sorted().distinct().toList();
        assumptionIds = Require.noNullElements(assumptionIds, "assumptionIds").stream().sorted().distinct().toList();
        Require.that(state != CapabilityState.UNAVAILABLE_BY_POLICY, "PD-9",
                "non hai ningunha política formal de capacidades en I-1: UNAVAILABLE_BY_POLICY non é asignable");
        if (state == CapabilityState.AVAILABLE || state == CapabilityState.UNAVAILABLE
                || state == CapabilityState.UNAUTHORIZED) {
            Require.that(!evidenceIds.isEmpty(), "INV-EV-1", "a capacidade " + name + " en estado " + state
                    + " require evidencia");
        }
    }
}
