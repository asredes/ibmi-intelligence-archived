package ibmi.intelligence.application.extraction;

import static ibmi.intelligence.domain.TestSnapshots.ASSUMPTION;
import static ibmi.intelligence.domain.TestSnapshots.PV;
import static ibmi.intelligence.domain.TestSnapshots.RECORDER;
import static ibmi.intelligence.domain.TestSnapshots.SYSTEM;
import static ibmi.intelligence.domain.TestSnapshots.artifact;
import static ibmi.intelligence.domain.TestSnapshots.declaration;
import static ibmi.intelligence.domain.TestSnapshots.executed;
import static ibmi.intelligence.domain.TestSnapshots.profile;
import static ibmi.intelligence.domain.TestSnapshots.run;

import ibmi.intelligence.application.catalog.operation.CatalogOperation;
import ibmi.intelligence.application.catalog.provider.ProviderInvocationException;
import ibmi.intelligence.domain.C5bSnapshots;
import ibmi.intelligence.domain.coverage.CoverageScope;
import ibmi.intelligence.domain.coverage.ObjectTypeSelection;
import ibmi.intelligence.domain.coverage.ScopeKind;
import ibmi.intelligence.domain.evidence.Evidence;
import ibmi.intelligence.domain.evidence.Preservation;
import ibmi.intelligence.domain.extraction.DeliveryReport;
import ibmi.intelligence.domain.extraction.ExtractionCapability;
import ibmi.intelligence.domain.extraction.ExtractionStep;
import ibmi.intelligence.domain.extraction.InterruptionCause;
import ibmi.intelligence.domain.extraction.NotAttemptedReason;
import ibmi.intelligence.domain.extraction.RunInterruption;
import ibmi.intelligence.domain.extraction.RunState;
import ibmi.intelligence.domain.extraction.StepExecution;
import ibmi.intelligence.domain.extraction.StepOutcome;
import ibmi.intelligence.domain.snapshot.ContentModel;
import ibmi.intelligence.domain.snapshot.RawArtifact;
import ibmi.intelligence.domain.snapshot.Snapshot;
import ibmi.intelligence.domain.snapshot.SnapshotBuilder;
import ibmi.intelligence.domain.system.ConnectionProfile;
import ibmi.intelligence.domain.system.PolicyRule;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.SortedMap;

/**
 * Snapshots I1-B3 sintéticos construídos a partir dunha secuencia de representacións (C5d-1). Os pasos levan os
 * identificadores e parámetros literais das operacións de C2, como os que produciría o orquestrador, pero non simulan
 * o orquestrador: só serven para probar a correspondencia plan–snapshot (PS-1). Todos os snapshots pasan polo
 * validador do dominio ao construírse.
 *
 * <p>Regras de construción, para que cada snapshot sexa internamente válido:
 * <ul>
 *   <li>o paso 1, se é a identidade e non hai aborto por identidade nin interrupción da identidade, confirma a
 *       identidade esperada do perfil;</li>
 *   <li>unha listaxe dunha biblioteca non permitida queda NotAttempted POLICY (E10, INV-COV-4);</li>
 *   <li>os pasos posteriores a unha interrupción ou a un aborto por identidade quedan RUN_ABORTED;</li>
 *   <li>os demais pasos execútanse con resultado FAILED (ou COMPLETED sen filas se se indica).</li>
 * </ul>
 */
final class PlanSnapshots {
    static final Instant T = Instant.parse("2026-11-20T10:00:00Z");
    static final ConnectionProfile PROFILE = profile();

    private PlanSnapshots() {
    }

    /** O que un paso ou unha interrupción din da operación: identificador, capacidade, ámbito, tipos e parámetros. */
    record Rep(String operation, ExtractionCapability capability, CoverageScope scope, ObjectTypeSelection types,
               SortedMap<String, String> parameters) {
        static Rep of(CatalogOperation op) {
            return new Rep(op.kind().id(), op.kind().capability(), op.scope(), op.objectTypes(), op.parameters());
        }

        boolean libraryNotAllowed() {
            return scope.kind() == ScopeKind.LIBRARY && !PROFILE.allowsLibrary(scope.library());
        }
    }

    static List<Rep> reps(List<CatalogOperation> plan) {
        return plan.stream().map(Rep::of).toList();
    }

    /** Sen interrupción: un paso por elemento, na mesma orde. */
    static Snapshot complete(String id, List<CatalogOperation> plan) {
        return build(id, reps(plan), null, null, false, Set.of());
    }

    /** Interrupción do elemento k+1 (PROVIDER_FAILURE); os demais elementos son pasos (PS-1). */
    static Snapshot interrupted(String id, List<CatalogOperation> plan, int k) {
        List<Rep> steps = new ArrayList<>(reps(plan));
        Rep interrupted = steps.remove(k);
        return build(id, steps, k, interrupted, false, Set.of());
    }

    /** Aborto por identidade (caso C de §5.5): paso 1 FAILED sen identificadores; os demais RUN_ABORTED ou POLICY. */
    static Snapshot identityAborted(String id, List<CatalogOperation> plan) {
        return build(id, reps(plan), null, null, true, Set.of());
    }

    /**
     * @param steps representacións dos pasos, na orde dos ordinais 1..m
     * @param afterOrdinal posición da interrupción; nulo se non hai
     * @param interrupted representación da interrupción; nula se non hai
     * @param identityAbort se o paso 1 é unha identidade fallida e a execución aborta por identidade
     * @param completed ordinais que se executan COMPLETED sen filas en vez de FAILED
     */
    static Snapshot build(String id, List<Rep> steps, Integer afterOrdinal, Rep interrupted, boolean identityAbort,
                          Set<Integer> completed) {
        boolean aborted = identityAbort || interrupted != null;
        SnapshotBuilder b = new SnapshotBuilder(id, ContentModel.I1_B3)
                .run(run("r-" + id, T, aborted ? RunState.ABORTED : RunState.FINISHED))
                .profile(PROFILE).assumption(ASSUMPTION).evidence(declaration());
        for (int i = 0; i < steps.size(); i++) {
            int ordinal = i + 1;
            Rep rep = steps.get(i);
            boolean afterAbort = (interrupted != null && ordinal > afterOrdinal) || (identityAbort && ordinal > 1);
            StepExecution execution;
            if (rep.libraryNotAllowed()) {
                execution = new StepExecution.NotAttempted(NotAttemptedReason.POLICY, PolicyRule.ALLOWED_LIBRARIES,
                        rep.scope().library() + " non está en allowed_libraries");
            } else if (afterAbort) {
                execution = new StepExecution.NotAttempted(NotAttemptedReason.RUN_ABORTED, null,
                        identityAbort ? "identidade UNCONFIRMED" : "execución interrompida");
            } else if (ordinal == 1 && rep.capability() == ExtractionCapability.SYSTEM_IDENTITY && !identityAbort) {
                RawArtifact a1 = artifact("{\"synthetic\":true,\"rows\":[[\"TSTSYS\",\"TSER0001\",\"TSTSYS\"]]}");
                Evidence e1 = Evidence.catalogRow(SYSTEM, Preservation.PRIMARY_PRESERVED, a1.hash(), 1, 0,
                        List.of("SYSNAME", "SERIAL", "RDB"), RECORDER);
                b.artifact(a1).evidence(e1).observedIdentity(C5bSnapshots.identity(e1));
                execution = executed(a1, StepOutcome.COMPLETED, 1L, List.of(), T.plusMillis(ordinal));
            } else if (completed.contains(ordinal)) {
                RawArtifact a = artifact("{\"synthetic\":true,\"step\":" + ordinal + ",\"rows\":[]}");
                b.artifact(a);
                execution = executed(a, StepOutcome.COMPLETED, 0L, List.of(), T.plusMillis(ordinal));
            } else {
                RawArtifact a = artifact("{\"synthetic\":true,\"step\":" + ordinal + ",\"error\":\"SINTÉTICO\"}");
                b.artifact(a);
                execution = executed(a, StepOutcome.FAILED, null, List.of(), T.plusMillis(ordinal));
            }
            b.step(new ExtractionStep(ordinal, rep.operation(), rep.capability(), rep.scope(), rep.types(),
                    rep.parameters(), PV, execution));
        }
        if (interrupted != null) {
            b.interruption(new RunInterruption(afterOrdinal, interrupted.operation(), interrupted.capability(),
                    interrupted.scope(), interrupted.types(), interrupted.parameters(), List.of(),
                    InterruptionCause.PROVIDER_FAILURE, null, null, DeliveryReport.UNDETERMINED, null, null,
                    ProviderInvocationException.MESSAGE, null), List.of(), null);
        }
        return b.build();
    }
}
