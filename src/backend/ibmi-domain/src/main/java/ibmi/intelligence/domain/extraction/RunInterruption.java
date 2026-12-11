package ibmi.intelligence.domain.extraction;

import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.coverage.CoverageScope;
import ibmi.intelligence.domain.coverage.ObjectTypeSelection;
import ibmi.intelligence.domain.hash.HashValue;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Interrupción da execución nun elemento do plan (C5b, modelo I1-B3). <b>Non é un paso nin unha execución</b> (D-3):
 * non ocupa ordinal, non xera rexistro de cobertura STEP e non sustenta evidencias. Representa un elemento que se
 * intentou (o elemento autorizado consumiuse) pero do que non se pode afirmar un paso sen falsificalo.
 *
 * <p>Posición: o elemento interrompido vai despois do paso {@code afterOrdinal} (0 se é o primeiro). Os pasos con
 * ordinal maior son os elementos posteriores do plan, que non se intentaron. A correspondencia co plan completo
 * (PS-1, PS-2) é responsabilidade do planificador (C5d): o snapshot non garda o plan.
 *
 * <p>Regras locais:
 * <ul>
 *   <li>UNREPRESENTABLE_RESPONSE leva {@code abstentionReason} e {@code classificationRule} (a regra que se abstivo)
 *       e un texto coherente coa entrega: SENT con {@code sentText}; NOT_SENT ou UNDETERMINED con
 *       {@code attemptedText}. Só esta causa pode referenciar os bytes recibidos ({@code artifactHash}).</li>
 *   <li>PROVIDER_FAILURE e PROVIDER_CANNOT_SERVE non teñen resposta: sen textos, sen artefacto, sen regra de
 *       clasificación, sen supostos citados (non hai orixe que os declare) e con entrega UNDETERMINED (o contrato do
 *       provedor non garante que non se enviase nada).</li>
 * </ul>
 *
 * @param afterOrdinal ordinal do último paso anterior á interrupción (0 se non hai)
 * @param assumptionIds supostos citados, ordenados e sen repetir; os resolve {@code SnapshotBuilder}
 * @param artifactHash bytes recibidos conservados no snapshot; nulo se non hai ou non se conservan
 */
public record RunInterruption(int afterOrdinal, String operation, ExtractionCapability capability, CoverageScope scope,
                              ObjectTypeSelection objectTypes, SortedMap<String, String> parameters,
                              List<String> assumptionIds, InterruptionCause cause, String abstentionReason,
                              String classificationRule, DeliveryReport deliveryReport, String sentText,
                              String attemptedText, String detail, HashValue artifactHash) {
    /** Regra das invariantes locais da interrupción. */
    public static final String RULE = "C5B-INTERRUPTION";

    public RunInterruption {
        Require.that(afterOrdinal >= 0, RULE, "afterOrdinal non pode ser negativo");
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
        Require.notNull(cause, "cause");
        Require.notNull(deliveryReport, "deliveryReport");
        Require.nonBlank(detail, "detail");
        if (sentText != null) {
            Require.nonBlank(sentText, "sentText");
        }
        if (attemptedText != null) {
            Require.nonBlank(attemptedText, "attemptedText");
        }
        if (cause == InterruptionCause.UNREPRESENTABLE_RESPONSE) {
            Require.that(abstentionReason != null && !abstentionReason.isBlank(), RULE,
                    "unha resposta non representable indica o motivo da abstención");
            Require.that(classificationRule != null && !classificationRule.isBlank(), RULE,
                    "unha resposta non representable indica a regra que se abstivo");
            if (deliveryReport == DeliveryReport.SENT) {
                Require.that(sentText != null && attemptedText == null, RULE,
                        "unha resposta SENT leva só o texto que o provedor declara ter enviado");
            } else {
                Require.that(sentText == null && attemptedText != null, RULE,
                        "unha resposta " + deliveryReport + " leva só o texto intentado");
            }
        } else {
            Require.that(abstentionReason == null && classificationRule == null, RULE,
                    "sen resposta non hai abstención nin regra de clasificación");
            Require.that(sentText == null && attemptedText == null, RULE,
                    "sen resposta o provedor non declarou ningún texto");
            Require.that(deliveryReport == DeliveryReport.UNDETERMINED, RULE,
                    "sen resposta a entrega é UNDETERMINED: o contrato do provedor non garante que non se enviase nada");
            Require.that(artifactHash == null, RULE, "sen resposta non hai bytes recibidos");
            Require.that(assumptionIds.isEmpty(), RULE,
                    "sen resposta non hai orixe: unha interrupción " + cause + " non cita supostos da orixe");
        }
    }

    /** A mesma interrupción cos supostos e o artefacto resoltos (uso de {@code SnapshotBuilder}). */
    public RunInterruption withResolution(List<String> resolvedAssumptionIds, HashValue resolvedArtifactHash) {
        return new RunInterruption(afterOrdinal, operation, capability, scope, objectTypes, parameters,
                resolvedAssumptionIds, cause, abstentionReason, classificationRule, deliveryReport, sentText,
                attemptedText, detail, resolvedArtifactHash);
    }
}
