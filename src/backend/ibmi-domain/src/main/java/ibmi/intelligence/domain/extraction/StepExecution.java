package ibmi.intelligence.domain.extraction;

import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.hash.HashValue;
import ibmi.intelligence.domain.system.PolicyRule;
import java.time.Instant;
import java.util.List;

/**
 * Estado de execución dun paso (D-3). Un paso non iniciado nunca se representa como unha execución:
 * non ten texto enviado, resultado, duración nin RawArtifact. Un paso executado ten todos eses datos,
 * tamén cando falla (B5.4: un paso fallido consérvase igual que un correcto).
 */
public sealed interface StepExecution permits StepExecution.NotAttempted, StepExecution.Executed {

    /**
     * Paso planificado que non se iniciou.
     *
     * @param policyRule regra do perfil; obrigatoria se e só se o motivo é POLICY (INV-COV-4)
     * @param detail explicación literal da ferramenta
     */
    record NotAttempted(NotAttemptedReason reason, PolicyRule policyRule, String detail) implements StepExecution {
        public NotAttempted {
            Require.notNull(reason, "reason");
            Require.nonBlank(detail, "detail");
            if (reason == NotAttemptedReason.POLICY) {
                Require.that(policyRule != null, "INV-COV-4",
                        "un paso non intentado por política debe indicar a regra do perfil");
            } else {
                Require.that(policyRule == null, "INV-COV-4",
                        "só un paso non intentado por POLICY pode levar regra de política");
            }
        }
    }

    /**
     * Paso executado (correcto ou non): o paso iniciouse.
     *
     * <p>Entrega (C5b, modelo I1-B3). {@code deliveryReport} é o que declara o provedor, non unha confirmación de
     * recepción nin de procesamento polo sistema:
     * <ul>
     *   <li>SENT: {@code sentText} obrigatorio (o texto que o provedor declara ter enviado) e {@code attemptedText}
     *       nulo;</li>
     *   <li>NOT_SENT ou UNDETERMINED: {@code sentText} nulo, {@code attemptedText} obrigatorio (o texto intentado),
     *       resultado FAILED, sen SQLSTATE, SQLCODE, filas nin avisos. Con NOT_SENT o artefacto está baleiro
     *       (compróbao o snapshot).</li>
     * </ul>
     * O construtor sen entrega (o do modelo I1-B2) crea un paso SENT. Un snapshot I1-B2 só admite pasos SENT.
     *
     * @param channel canle usada (na pista L, sempre a do provedor de reprodución)
     * @param deliveryReport entrega declarada polo provedor
     * @param sentText texto que o provedor declara ter enviado; só con SENT
     * @param attemptedText texto intentado; só con NOT_SENT ou UNDETERMINED
     * @param outcome resultado clasificado
     * @param classificationRule regra versionada que clasificou o resultado
     * @param sqlState SQLSTATE final literal; opcional
     * @param sqlCode SQLCODE final literal; opcional
     * @param rowCount filas devoltas; opcional (non coñecido)
     * @param warnings avisos devoltos
     * @param startedAt inicio (reloxo da ferramenta)
     * @param durationMillis duración
     * @param artifactHash hash do RawArtifact co resultado literal
     */
    record Executed(String channel, DeliveryReport deliveryReport, String sentText, String attemptedText,
                    StepOutcome outcome, String classificationRule, String sqlState, Long sqlCode, Long rowCount,
                    List<StepWarning> warnings, Instant startedAt, long durationMillis, HashValue artifactHash)
            implements StepExecution {
        public Executed {
            Require.nonBlank(channel, "channel");
            Require.notNull(deliveryReport, "deliveryReport");
            if (deliveryReport == DeliveryReport.SENT) {
                Require.nonBlank(sentText, "sentText");
                Require.that(attemptedText == null, DELIVERY_RULE, "un paso SENT non leva attemptedText");
            } else {
                Require.that(sentText == null, DELIVERY_RULE,
                        "un paso " + deliveryReport + " non leva sentText: o provedor non declara ter enviado nada");
                Require.nonBlank(attemptedText, "attemptedText");
                Require.that(outcome == StepOutcome.FAILED, DELIVERY_RULE,
                        "un paso " + deliveryReport + " só pode clasificarse como FAILED");
                Require.that(sqlState == null && sqlCode == null && rowCount == null, DELIVERY_RULE,
                        "un paso " + deliveryReport + " non ten SQLSTATE, SQLCODE nin filas");
                Require.that(warnings != null && warnings.isEmpty(), DELIVERY_RULE,
                        "un paso " + deliveryReport + " non ten avisos");
            }
            Require.notNull(outcome, "outcome");
            Require.nonBlank(classificationRule, "classificationRule");
            warnings = List.copyOf(Require.noNullElements(warnings, "warnings"));
            Require.notNull(startedAt, "startedAt");
            Require.that(durationMillis >= 0, Require.MODEL, "durationMillis non pode ser negativo");
            Require.that(artifactHash != null, "D-3", "un paso executado debe conservar o seu resultado literal (RawArtifact)");
            Require.that(rowCount == null || rowCount >= 0, Require.MODEL, "rowCount non pode ser negativo");
            if (outcome == StepOutcome.COMPLETED) {
                Require.that(warnings.isEmpty(), "INV-COV-3", "un paso con avisos non pode clasificarse como COMPLETED");
            }
            if (outcome == StepOutcome.COMPLETED_WITH_WARNINGS) {
                Require.that(!warnings.isEmpty(), Require.MODEL, "COMPLETED_WITH_WARNINGS require polo menos un aviso");
            }
            // E9: un SQLSTATE de clase 01 (aviso) non pode quedar sen o aviso rexistrado. Como COMPLETED non admite
            // avisos, tampouco pode clasificarse como COMPLETED.
            if (sqlState != null && sqlState.startsWith(SQLSTATE_WARNING_CLASS)) {
                Require.that(!warnings.isEmpty(), "E9",
                        "SQLSTATE " + sqlState + " é de clase 01 (aviso) e o paso non rexistra ningún aviso");
            }
        }

        /** Clase de SQLSTATE dos avisos (decisión E9, segundo a clasificación estándar de SQLSTATE). */
        public static final String SQLSTATE_WARNING_CLASS = "01";

        /** Regra das combinacións de entrega (C5b). */
        public static final String DELIVERY_RULE = "C5B-DELIVERY";

        /** Paso SENT (forma do modelo I1-B2): o texto é o que o provedor declara ter enviado. */
        public Executed(String channel, String sentText, StepOutcome outcome, String classificationRule,
                        String sqlState, Long sqlCode, Long rowCount, List<StepWarning> warnings, Instant startedAt,
                        long durationMillis, HashValue artifactHash) {
            this(channel, DeliveryReport.SENT, sentText, null, outcome, classificationRule, sqlState, sqlCode,
                    rowCount, warnings, startedAt, durationMillis, artifactHash);
        }
    }
}
