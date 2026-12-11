package ibmi.intelligence.application.catalog.policy;

import ibmi.intelligence.application.catalog.operation.OperationKind;
import ibmi.intelligence.domain.system.ProfileMode;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * Táboa pechada operación × modo da allowlist {@value OperationAllowlist#VERSION} (C2-D6).
 *
 * <p>Clasificación (B6.7): as catro operacións son SELECT sobre catálogos e servizos, E0 con etiqueta
 * <b>Inferido</b>. Regra de modo (B6.3):
 * <ul>
 *   <li>LAB: permite E0. Na pista L non hai operacións E1–E3, así que non se permite ningunha outra clase.</li>
 *   <li>STRICT_READ_ONLY: só E0 cunha clasificación que non sexa só inferida. Con B6.7 tal como está, <b>ningunha</b>
 *       das catro operacións queda permitida. Non se relaxa: cambialo require cambiar a clasificación documentada.</li>
 * </ul>
 * Un cambio desta táboa é unha versión nova da allowlist.
 */
public final class ModePolicy {
    static final String B67 = "ARCHITECTURE_PHASE_A_B v0.3 B6.7: SELECT sobre catálogos e servizos, E0, Inferido";

    private static final Map<OperationKind, OperationClassification> CLASSIFICATION;

    static {
        EnumMap<OperationKind, OperationClassification> m = new EnumMap<>(OperationKind.class);
        for (OperationKind k : OperationKind.values()) {
            m.put(k, new OperationClassification(OperationClassification.Effect.E0,
                    OperationClassification.Label.INFERRED, B67));
        }
        CLASSIFICATION = Collections.unmodifiableMap(m);
    }

    private ModePolicy() {
    }

    /** Clasificación da operación. Todas as operacións teñen unha. */
    public static OperationClassification classification(OperationKind kind) {
        return CLASSIFICATION.get(kind);
    }

    /** Regra de B6.3 aplicada a unha clasificación. */
    public static boolean permits(ProfileMode mode, OperationClassification c) {
        return switch (mode) {
            case LAB -> c.effect() == OperationClassification.Effect.E0;
            case STRICT_READ_ONLY -> c.effect() == OperationClassification.Effect.E0
                    && c.label() != OperationClassification.Label.INFERRED;
        };
    }

    /** A operación está permitida no modo? */
    public static boolean permits(ProfileMode mode, OperationKind kind) {
        return permits(mode, classification(kind));
    }
}
