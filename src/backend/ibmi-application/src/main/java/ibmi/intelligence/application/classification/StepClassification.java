package ibmi.intelligence.application.classification;

import ibmi.intelligence.application.catalog.response.ProviderResponse;
import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.diagnostic.Diagnostic;
import ibmi.intelligence.domain.evidence.Evidence;
import ibmi.intelligence.domain.extraction.ExtractionStep;
import ibmi.intelligence.domain.extraction.StepExecution;
import ibmi.intelligence.domain.object.ObjectObservation;
import ibmi.intelligence.domain.snapshot.Assumption;
import ibmi.intelligence.domain.snapshot.RawArtifact;
import ibmi.intelligence.domain.system.ObservedIdentifier;
import ibmi.intelligence.domain.system.SystemProfile;
import java.util.List;

/**
 * Resultado de clasificar unha resposta do gateway (C4). Non é un estado do dominio: o dominio non cambia.
 */
public sealed interface StepClassification permits StepClassification.Classified, StepClassification.NotRepresentable {

    /**
     * A resposta represéntase sen afirmar nada falso. Todo ou nada: se o paso non é COMPLETED nin
     * COMPLETED_WITH_WARNINGS, non hai evidencias de fila, observacións, identificadores, perfil nin colocacións.
     *
     * @param step paso do dominio, cos supostos aplicados e a execución clasificada
     * @param artifact bytes recibidos (o mesmo hash que cita a execución)
     * @param evidence unha evidencia de fila por fila correspondida, en orde de fila
     * @param observations observacións de bibliotecas ou obxectos, en orde de fila
     * @param identifiers identificadores de sistema (só SYSTEM_IDENTITY)
     * @param systemProfile perfil do sistema (só SYSTEM_PROFILE con éxito); nulo no resto
     * @param libraries colocación de cada biblioteca enumerada (só LIST_LIBRARIES), en orde de fila
     * @param diagnostics diagnósticos sen identificadores repetidos, na orde da primeira aparición
     * @param assumptions supostos citados polo paso (os da orixe e os das regras aplicadas), ordenados por id
     */
    record Classified(ExtractionStep step, RawArtifact artifact, List<Evidence> evidence,
                      List<ObjectObservation> observations, List<ObservedIdentifier> identifiers,
                      SystemProfile systemProfile, List<LibraryPlacement> libraries, List<Diagnostic> diagnostics,
                      List<Assumption> assumptions) implements StepClassification {
        public Classified {
            Require.notNull(step, "step");
            Require.notNull(artifact, "artifact");
            Require.that(step.execution() instanceof StepExecution.Executed ex && ex.artifactHash().equals(artifact.hash()),
                    "C4", "o paso clasificado debe estar executado e citar o artefacto");
            evidence = List.copyOf(Require.noNullElements(evidence, "evidence"));
            observations = List.copyOf(Require.noNullElements(observations, "observations"));
            identifiers = List.copyOf(Require.noNullElements(identifiers, "identifiers"));
            libraries = List.copyOf(Require.noNullElements(libraries, "libraries"));
            diagnostics = List.copyOf(Require.noNullElements(diagnostics, "diagnostics"));
            assumptions = List.copyOf(Require.noNullElements(assumptions, "assumptions"));
            Require.that(assumptions.stream().map(Assumption::id).toList().equals(step.assumptionIds()), "C4",
                    "os supostos devoltos deben ser exactamente os citados polo paso");
        }

        public StepExecution.Executed execution() {
            return (StepExecution.Executed) step.execution();
        }

        /** Identificadores dos supostos citados polo paso. */
        public List<String> stepAssumptionIds() {
            return step.assumptionIds();
        }
    }

    /**
     * Abstención: representar a resposta esixiría afirmar algo falso ou que o dominio rexeita. Non se produce ningún
     * paso; que facer con el decídeo C5.
     *
     * <p>Conservación: {@code response} é a resposta recibida, completa e sen cambios (bytes, orixe, avisos, erros e,
     * nun fallo de transporte, o informe local). {@code receivedDiagnostics} é a súa representación como diagnósticos
     * (un por aviso ou erro recibido, ou o informe local), sen paso asociado. {@code abstentionDiagnostic} é adicional
     * e só explica a abstención.
     *
     * @param reason motivo
     * @param response resposta orixinal, sen cambios
     * @param abstentionDiagnostic diagnóstico TOOL de {@value ClassifySynV1#ID} que explica a abstención
     * @param receivedDiagnostics diagnósticos recibidos, sen paso, sen identificadores repetidos (a multiplicidade
     *        consérvase en {@code response})
     * @param sourceAssumptions supostos declarados pola orixe da resposta
     */
    record NotRepresentable(AbstentionReason reason, ProviderResponse response, Diagnostic abstentionDiagnostic,
                            List<Diagnostic> receivedDiagnostics, List<Assumption> sourceAssumptions)
            implements StepClassification {
        public NotRepresentable {
            Require.notNull(reason, "reason");
            Require.notNull(response, "response");
            Require.notNull(abstentionDiagnostic, "abstentionDiagnostic");
            receivedDiagnostics = List.copyOf(Require.noNullElements(receivedDiagnostics, "receivedDiagnostics"));
            sourceAssumptions = List.copyOf(Require.noNullElements(sourceAssumptions, "sourceAssumptions"));
        }
    }

    /** Motivos de abstención de {@value ClassifySynV1#ID}. */
    enum AbstentionReason {
        /** T1: non se enviou nada; o dominio esixe o texto enviado. */
        TRANSPORT_NOT_SENT,
        /** T1: non se sabe se se enviou. */
        TRANSPORT_UNDETERMINED,
        /** R1: a canle devolveu un aviso ou erro de tipo TOOL. */
        TOOL_CODE_IN_RESPONSE,
        /** R2: SQLSTATE da clase de aviso sen ningún aviso (E9). */
        WARNING_STATE_WITHOUT_WARNING,
        /** R3: erros con SQLSTATE de éxito. */
        ERRORS_WITH_SUCCESS_STATE,
        /** R4: avisos con SQLSTATE de éxito. */
        WARNINGS_WITH_SUCCESS_STATE,
        /** Un suposto da orixe ten o identificador dun suposto dunha regra pero outro enunciado. */
        ASSUMPTION_CONFLICT
    }
}
