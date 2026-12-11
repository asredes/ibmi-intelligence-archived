package ibmi.intelligence.domain.system;

import ibmi.intelligence.domain.common.Require;
import java.util.List;

/**
 * Un valor de identidade obtido nunha sesión, coa canle e a orde que o obtiveron (B5.1).
 *
 * @param type tipo de identificador
 * @param availability OBSERVED se se obtivo un valor; UNAVAILABLE se non se puido obter (A1.2.2, regra 5)
 * @param value valor literal observado; nulo se UNAVAILABLE
 * @param channel canle (por exemplo "REPLAY" na pista L)
 * @param source orde, consulta ou fonte que o obtivo
 * @param evidenceId evidencia que o sustenta (opcional)
 * @param assumptionIds supostos PV- dos que depende o valor (PD-12); obrigatorios en snapshots sintéticos
 */
public record ObservedIdentifier(IdentifierType type, IdentifierAvailability availability, String value,
                                 String channel, String source, String evidenceId, List<String> assumptionIds) {
    public ObservedIdentifier {
        Require.notNull(type, "type");
        Require.notNull(availability, "availability");
        Require.nonBlank(channel, "channel");
        Require.nonBlank(source, "source");
        if (availability == IdentifierAvailability.OBSERVED) {
            Require.that(value != null, "A1.2.2-5", "un identificador OBSERVED debe ter valor");
        } else {
            Require.that(value == null, "A1.2.2-5",
                    "un identificador UNAVAILABLE non pode ter valor: non se substitúe en silencio");
        }
        if (evidenceId != null) {
            Require.nonBlank(evidenceId, "evidenceId");
        }
        assumptionIds = Require.noNullElements(assumptionIds, "assumptionIds").stream().sorted().distinct().toList();
    }

    public static ObservedIdentifier observed(IdentifierType type, String value, String channel, String source,
                                              String evidenceId, List<String> assumptionIds) {
        return new ObservedIdentifier(type, IdentifierAvailability.OBSERVED, value, channel, source, evidenceId,
                assumptionIds);
    }

    public static ObservedIdentifier unavailable(IdentifierType type, String channel, String source,
                                                 String evidenceId, List<String> assumptionIds) {
        return new ObservedIdentifier(type, IdentifierAvailability.UNAVAILABLE, null, channel, source, evidenceId,
                assumptionIds);
    }
}
