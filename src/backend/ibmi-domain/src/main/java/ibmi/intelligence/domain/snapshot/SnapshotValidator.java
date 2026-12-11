package ibmi.intelligence.domain.snapshot;

import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.coverage.CoverageBasis;
import ibmi.intelligence.domain.coverage.CoverageRecord;
import ibmi.intelligence.domain.coverage.CoverageScope;
import ibmi.intelligence.domain.coverage.ScopeKind;
import ibmi.intelligence.domain.diagnostic.Diagnostic;
import ibmi.intelligence.domain.evidence.Evidence;
import ibmi.intelligence.domain.evidence.EvidenceKind;
import ibmi.intelligence.domain.evidence.Preservation;
import ibmi.intelligence.domain.extraction.DeliveryReport;
import ibmi.intelligence.domain.extraction.ExtractionCapability;
import ibmi.intelligence.domain.extraction.ExtractionRun;
import ibmi.intelligence.domain.extraction.ExtractionStep;
import ibmi.intelligence.domain.extraction.NotAttemptedReason;
import ibmi.intelligence.domain.extraction.RunInterruption;
import ibmi.intelligence.domain.extraction.RunState;
import ibmi.intelligence.domain.extraction.StepExecution;
import ibmi.intelligence.domain.object.ObjectObservation;
import ibmi.intelligence.domain.system.Capability;
import ibmi.intelligence.domain.system.ConnectionProfile;
import ibmi.intelligence.domain.system.IdentityCheckResult;
import ibmi.intelligence.domain.system.IdentityGuard;
import ibmi.intelligence.domain.system.ObservedIdentifier;
import ibmi.intelligence.domain.system.ObservedSystemIdentity;
import ibmi.intelligence.domain.system.PolicyRule;
import ibmi.intelligence.domain.system.SystemProfile;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Invariantes que relacionan varias entidades dun snapshot. Cada comprobación cita a súa regra.
 */
final class SnapshotValidator {
    private SnapshotValidator() {
    }

    /**
     * Fillos esperados do agregado de inventario de obxectos (PD-3 modificada): as bibliotecas observadas pola
     * enumeración que pertencen ao ámbito do perfil (bibliotecas permitidas). Non dependen de quen chama.
     */
    static Set<CoverageScope> expectedAggregateChildren(int enumerationStep, List<ObjectObservation> observations,
                                                        ConnectionProfile profile) {
        Set<CoverageScope> out = new TreeSet<>();
        for (ObjectObservation o : observations) {
            if (o.stepOrdinal() == enumerationStep && o.key().isLibrary() && profile.allowsLibrary(o.key().name())) {
                out.add(CoverageScope.library(o.key().name()));
            }
        }
        return out;
    }

    /** Regra das invariantes do modelo I1-B3 que relacionan a interrupción co resto do snapshot. */
    static final String INTERRUPTION_RULE = RunInterruption.RULE;

    static void validate(ContentModel model, ExtractionRun run, ConnectionProfile profile,
                         ObservedSystemIdentity observedIdentity, IdentityCheckResult identityCheck,
                         SystemProfile systemProfile, List<Capability> capabilities, List<ExtractionStep> steps,
                         List<RawArtifact> artifacts, List<Evidence> evidence, List<CoverageRecord> coverage,
                         List<ObjectObservation> observations, List<Diagnostic> diagnostics,
                         List<Assumption> assumptions, RunInterruption interruption) {
        boolean synthetic = run.dataOrigin() == DataOrigin.SYNTHETIC;

        // Modelo de contido: I1-B2 está conxelado e non ten as construcións de I1-B3.
        if (model == ContentModel.I1_B2) {
            Require.that(interruption == null, Require.MODEL, "un snapshot I1-B2 non pode levar unha interrupción");
            for (ExtractionStep s : steps) {
                Require.that(!(s.execution() instanceof StepExecution.Executed ex)
                                || ex.deliveryReport() == DeliveryReport.SENT, Require.MODEL,
                        "un snapshot I1-B2 só admite pasos SENT (paso " + s.ordinal() + ")");
                // C5d (DC-2): o vocabulario de I1-B2 non cambia.
                Require.that(!(s.execution() instanceof StepExecution.NotAttempted na)
                                || na.reason() != NotAttemptedReason.PREREQUISITE_NOT_ESTABLISHED, Require.MODEL,
                        "un snapshot I1-B2 non admite o motivo PREREQUISITE_NOT_ESTABLISHED (paso " + s.ordinal() + ")");
            }
        }

        // C5d (R-3): PREREQUISITE_NOT_ESTABLISHED só nun inventario de obxectos de ámbito biblioteca.
        for (ExtractionStep s : steps) {
            if (s.execution() instanceof StepExecution.NotAttempted na
                    && na.reason() == NotAttemptedReason.PREREQUISITE_NOT_ESTABLISHED) {
                Require.that(s.capability() == ExtractionCapability.OBJECT_INVENTORY
                                && s.scope().kind() == ScopeKind.LIBRARY, Require.MODEL,
                        "o motivo PREREQUISITE_NOT_ESTABLISHED só se admite nun inventario de obxectos de ámbito"
                                + " biblioteca (paso " + s.ordinal() + ": " + s.capability() + ", " + s.scope().kind() + ")");
            }
        }

        // B2.2, regras 3 e 4: o snapshot leva o perfil; o modo vén do perfil.
        Require.that(run.systemId().equals(profile.systemId()), "B2.2-3", "a execución e o perfil pertencen a sistemas distintos");
        Require.that(run.profileId().equals(profile.profileId()), "B2.2-3", "a execución non corresponde ao perfil");
        Require.that(run.mode() == profile.mode(), "B2.2-4", "o modo da execución debe ser o do perfil");

        // Evidencias e artefactos: identificadores únicos e sistema da execución (INV-EV-5).
        Map<String, Evidence> evidenceById = new HashMap<>();
        for (Evidence e : evidence) {
            Require.that(evidenceById.put(e.id(), e) == null, Require.MODEL, "evidencia duplicada: " + e.id());
            Require.that(e.systemId().equals(run.systemId()), "INV-EV-5",
                    "a evidencia " + e.id() + " pertence a outro sistema; non pode sustentar feitos deste");
        }
        Map<String, RawArtifact> artifactByHash = new HashMap<>();
        for (RawArtifact a : artifacts) {
            Require.that(artifactByHash.put(a.hash().toString(), a) == null, Require.MODEL, "artefacto duplicado: " + a.hash());
        }

        // Supostos (B4.12, PD-12).
        Set<String> assumptionIds = new HashSet<>();
        for (Assumption a : assumptions) {
            Require.that(assumptionIds.add(a.id()), Require.MODEL, "suposto duplicado: " + a.id());
        }

        // A1.2.2: o resultado da garda debe ser o que dan as regras.
        IdentityCheckResult recomputed = IdentityGuard.check(profile.expectedIdentity(), observedIdentity);
        Require.that(recomputed.equals(identityCheck), "A1.2.2",
                "o resultado gardado da garda de identidade non coincide co recalculado");
        for (ObservedIdentifier o : observedIdentity.identifiers()) {
            if (o.evidenceId() != null) {
                Require.that(evidenceById.containsKey(o.evidenceId()), "INV-EV-1",
                        "identificador observado cunha evidencia inexistente: " + o.evidenceId());
            }
            checkAssumptions(o.assumptionIds(), assumptionIds, synthetic, "o identificador " + o.type().label());
        }
        String declaration = profile.expectedIdentity().declarationEvidenceId();
        if (declaration != null) {
            Evidence d = evidenceById.get(declaration);
            Require.that(d != null && d.kind() == EvidenceKind.HUMAN_DECLARATION, "INV-EV-1",
                    "a declaración de expected_identity debe ser unha HUMAN_DECLARATION do snapshot");
        }

        // Pasos: ordinais 1..n.
        Map<Integer, ExtractionStep> stepByOrdinal = new HashMap<>();
        for (int i = 0; i < steps.size(); i++) {
            ExtractionStep s = steps.get(i);
            Require.that(s.ordinal() == i + 1, Require.MODEL, "os ordinais dos pasos deben ser consecutivos desde 1");
            stepByOrdinal.put(s.ordinal(), s);
        }

        Set<String> referencedArtifacts = new HashSet<>();
        for (ExtractionStep s : steps) {
            for (String id : s.assumptionIds()) {
                Require.that(assumptionIds.contains(id), "B4.12", "o paso " + s.ordinal() + " cita un suposto non declarado: " + id);
            }
            boolean libraryNotAllowed = s.scope().kind() == ScopeKind.LIBRARY && !profile.allowsLibrary(s.scope().library());
            if (s.execution() instanceof StepExecution.Executed ex) {
                Require.that(artifactByHash.containsKey(ex.artifactHash().toString()), "D-3",
                        "o paso executado " + s.ordinal() + " referencia un RawArtifact inexistente");
                referencedArtifacts.add(ex.artifactHash().toString());
                if (ex.deliveryReport() == DeliveryReport.NOT_SENT) {
                    // C2-D14: se non se enviou nada, non se recibiu nada.
                    Require.that(artifactByHash.get(ex.artifactHash().toString()).size() == 0,
                            StepExecution.Executed.DELIVERY_RULE,
                            "o paso NOT_SENT " + s.ordinal() + " non pode ter bytes recibidos");
                }
                if (synthetic) {
                    Require.that(!s.assumptionIds().isEmpty(), "B4.12",
                            "o paso sintético " + s.ordinal() + " debe declarar os supostos que non valida");
                }
                Require.that(!libraryNotAllowed, "B2.2-5",
                        "executouse unha operación sobre unha biblioteca non permitida polo perfil: " + s.scope().library());
            } else if (s.execution() instanceof StepExecution.NotAttempted na) {
                if (na.reason() == NotAttemptedReason.POLICY) {
                    // INV-COV-4: a política debe proceder realmente da configuración do perfil.
                    Require.that(na.policyRule() == PolicyRule.ALLOWED_LIBRARIES && libraryNotAllowed, "INV-COV-4",
                            "o paso " + s.ordinal() + " marcado como non intentado por política non está excluído pola configuración do perfil");
                } else {
                    // E10: unha biblioteca non permitida só pode quedar sen intentar por POLICY.
                    Require.that(!libraryNotAllowed, "E10",
                            "a biblioteca " + s.scope().library() + " non está permitida: o motivo debe ser POLICY, non " + na.reason());
                }
                if (na.reason() == NotAttemptedReason.RUN_ABORTED) {
                    Require.that(run.state() == RunState.ABORTED, Require.MODEL,
                            "un paso RUN_ABORTED require unha execución ABORTED");
                }
            }
        }

        // Interrupción (I1-B3): non é un paso; relaciónase coa execución, cos pasos posteriores, cos supostos e co
        // artefacto que conserva.
        if (interruption != null) {
            Require.that(run.state() == RunState.ABORTED, INTERRUPTION_RULE,
                    "unha execución interrompida debe estar ABORTED");
            Require.that(interruption.afterOrdinal() <= steps.size(), INTERRUPTION_RULE,
                    "a interrupción vai despois dun paso inexistente: " + interruption.afterOrdinal());
            for (ExtractionStep s : steps) {
                if (s.ordinal() <= interruption.afterOrdinal()) {
                    // O elemento interrompido intentouse despois deste paso: a execución non estaba abortada aínda.
                    Require.that(!(s.execution() instanceof StepExecution.NotAttempted na
                                    && na.reason() == NotAttemptedReason.RUN_ABORTED), INTERRUPTION_RULE,
                            "o paso " + s.ordinal() + " é anterior á interrupción: non pode quedar sen intentar por"
                                    + " RUN_ABORTED");
                } else {
                    Require.that(s.execution() instanceof StepExecution.NotAttempted na
                                    && (na.reason() == NotAttemptedReason.RUN_ABORTED
                                    || na.reason() == NotAttemptedReason.POLICY), INTERRUPTION_RULE,
                            "o paso " + s.ordinal() + " é posterior á interrupción: só pode quedar sen intentar"
                                    + " (RUN_ABORTED ou POLICY)");
                }
            }
            for (String id : interruption.assumptionIds()) {
                Require.that(assumptionIds.contains(id), "B4.12", "a interrupción cita un suposto non declarado: " + id);
            }
            boolean interruptedLibraryNotAllowed = interruption.scope().kind() == ScopeKind.LIBRARY
                    && !profile.allowsLibrary(interruption.scope().library());
            Require.that(!interruptedLibraryNotAllowed, "B2.2-5",
                    "intentouse unha operación sobre unha biblioteca non permitida polo perfil: "
                            + interruption.scope().library());
            if (interruption.artifactHash() != null) {
                Require.that(artifactByHash.containsKey(interruption.artifactHash().toString()), INTERRUPTION_RULE,
                        "a interrupción referencia un RawArtifact inexistente");
                referencedArtifacts.add(interruption.artifactHash().toString());
                if (interruption.deliveryReport() == DeliveryReport.NOT_SENT) {
                    // C2-D14, igual ca nos pasos: o artefacto dunha interrupción NOT_SENT, se o hai, está baleiro.
                    Require.that(artifactByHash.get(interruption.artifactHash().toString()).size() == 0,
                            StepExecution.Executed.DELIVERY_RULE,
                            "a interrupción NOT_SENT non pode ter bytes recibidos");
                }
                if (synthetic) {
                    // PD-12 estendida (C5b, DB-1): os bytes sintéticos conservados citan os supostos que non validan.
                    Require.that(!interruption.assumptionIds().isEmpty(), "PD-12",
                            "a interrupción sintética conserva bytes recibidos e debe citar polo menos un suposto");
                }
            }
        }

        // B2.2, regra 2 (G-3): sen identidade confirmada ou debilitada, despois da identidade non se executa nada.
        if (!identityCheck.status().allowsExtraction()) {
            Require.that(run.state() == RunState.ABORTED, "B2.2-2",
                    "unha identidade " + identityCheck.status() + " obriga a deter a execución");
            for (ExtractionStep s : steps) {
                Require.that(!s.executed() || s.capability() == ExtractionCapability.SYSTEM_IDENTITY, "B2.2-2",
                        "con identidade " + identityCheck.status() + " non se pode executar o paso " + s.ordinal());
            }
            Require.that(interruption == null || interruption.capability() == ExtractionCapability.SYSTEM_IDENTITY,
                    "B2.2-2", "con identidade " + identityCheck.status() + " só se pode intentar a identidade");
        }

        // Evidencias: localizadores e derivacións.
        for (Evidence e : evidence) {
            if (e.artifactHash() != null) {
                Require.that(artifactByHash.containsKey(e.artifactHash().toString()), "INV-EV-1",
                        "a evidencia " + e.id() + " referencia un RawArtifact inexistente");
                referencedArtifacts.add(e.artifactHash().toString());
            }
            if (e.kind() == EvidenceKind.CATALOG_ROW || e.kind() == EvidenceKind.COMMAND_OUTPUT) {
                ExtractionStep s = stepByOrdinal.get(e.locator().stepOrdinal());
                Require.that(s != null && s.execution() instanceof StepExecution.Executed, "INV-EV-6",
                        "a evidencia " + e.id() + " localízase nun paso inexistente ou non executado");
                StepExecution.Executed ex = s.executedOrThrow();
                Require.that(ex.artifactHash().equals(e.artifactHash()), "INV-EV-1",
                        "a evidencia " + e.id() + " non referencia o RawArtifact do seu paso");
                if (e.locator().rowIndex() != null && ex.rowCount() != null) {
                    Require.that(e.locator().rowIndex() < ex.rowCount(), Require.MODEL,
                            "a fila da evidencia " + e.id() + " supera as filas devoltas");
                }
            }
            if (e.kind() == EvidenceKind.DERIVED) {
                Preservation weakest = Preservation.PRIMARY_PRESERVED;
                boolean artifactFromSource = false;
                for (String src : e.derivedFrom()) {
                    Evidence source = evidenceById.get(src);
                    Require.that(source != null, "INV-EV-6", "a evidencia derivada " + e.id() + " cita unha orixe inexistente: " + src);
                    if (source.preservation().strength() < weakest.strength()) {
                        weakest = source.preservation();
                    }
                    artifactFromSource |= e.artifactHash().equals(source.artifactHash());
                }
                Require.that(!e.preservation().isStrongerThan(weakest), "INV-EV-2",
                        "a evidencia derivada " + e.id() + " non pode ter máis conservación que a súa orixe máis débil");
                Require.that(artifactFromSource, "INV-EV-6",
                        "a evidencia derivada " + e.id() + " debe referenciar o RawArtifact orixinal dunha das súas orixes");
            }
        }
        for (RawArtifact a : artifacts) {
            Require.that(referencedArtifacts.contains(a.hash().toString()), Require.MODEL,
                    "artefacto sen referencias: " + a.hash());
        }

        // Observacións.
        Set<String> obsKeys = new HashSet<>();
        for (ObjectObservation o : observations) {
            Require.that(obsKeys.add(o.stepOrdinal() + ":" + o.rowIndex()), Require.MODEL,
                    "observación duplicada " + o.stepOrdinal() + ":" + o.rowIndex());
            ExtractionStep s = stepByOrdinal.get(o.stepOrdinal());
            Require.that(s != null && s.executed(), "D-3", "unha observación só pode proceder dun paso executado");
            Long rowCount = s.executedOrThrow().rowCount();
            Require.that(rowCount == null || o.rowIndex() < rowCount, Require.MODEL, "a fila da observación supera as filas devoltas");
            Require.that(o.key().systemId().equals(run.systemId()), "INV-EV-5", "observación doutro sistema");
            if (s.capability() == ExtractionCapability.LIBRARY_INVENTORY) {
                Require.that(o.key().isLibrary(), "B4.1", "un paso de inventario de bibliotecas só observa obxectos *LIB en QSYS");
            } else if (s.capability() == ExtractionCapability.OBJECT_INVENTORY) {
                Require.that(s.scope().kind() == ScopeKind.LIBRARY && s.scope().library().equals(o.key().library()),
                        "B4.2", "unha observación de obxecto debe pertencer á biblioteca do ámbito do paso");
                // G-4: unha listaxe só devolve os tipos pedidos.
                Require.that(s.objectTypes().covers(o.key().type()), "G-4",
                        "o paso " + s.ordinal() + " pediu " + s.objectTypes().key() + " e observouse un " + o.key().type());
            } else {
                Require.that(false, Require.MODEL, "o paso " + s.ordinal() + " (" + s.capability() + ") non produce observacións de obxectos");
            }
            Require.that(evidenceById.containsKey(o.evidenceId()), "INV-EV-1", "observación cunha evidencia inexistente");
            Require.that(tracesToRow(o, evidenceById), "INV-EV-6",
                    "a evidencia da observación " + o.stepOrdinal() + ":" + o.rowIndex() + " non leva ata a súa fila orixinal");
        }

        // Cobertura: INV-COV-1 (exactamente un rexistro por paso e derivado del) e INV-COV-2 (agregados recalculados).
        Map<Integer, Integer> stepRecords = new HashMap<>();
        List<CoverageRecord> stepBased = coverage.stream().filter(c -> c.basis() == CoverageBasis.STEP).toList();
        for (CoverageRecord c : stepBased) {
            ExtractionStep s = stepByOrdinal.get(c.stepOrdinal());
            Require.that(s != null, "INV-COV-1", "cobertura dun paso inexistente: " + c.stepOrdinal());
            Require.that(CoverageRecord.fromStep(s).equals(c), "INV-COV-1",
                    "a cobertura do paso " + s.ordinal() + " non é a derivada do seu estado");
            stepRecords.merge(c.stepOrdinal(), 1, Integer::sum);
        }
        for (ExtractionStep s : steps) {
            Require.that(stepRecords.getOrDefault(s.ordinal(), 0) == 1, "INV-COV-1",
                    "o paso " + s.ordinal() + " debe ter exactamente un CoverageRecord");
        }
        Set<String> aggregateKeys = new HashSet<>();
        for (CoverageRecord c : coverage) {
            if (c.basis() != CoverageBasis.AGGREGATE) {
                continue;
            }
            Require.that(c.scope().kind() == ScopeKind.SYSTEM && c.capability() == ExtractionCapability.OBJECT_INVENTORY,
                    "INV-COV-2", "en I-1 só existe o agregado de inventario de obxectos do ámbito SYSTEM");
            Require.that(aggregateKeys.add(c.scope().key() + "|" + c.capability()), "INV-COV-2",
                    "agregado duplicado para " + c.scope().key() + " / " + c.capability());
            CoverageRecord enumeration = stepBased.stream().filter(r -> r.stepOrdinal() == c.stepOrdinal())
                    .findFirst().orElse(null);
            Require.that(enumeration != null, "INV-COV-2", "o agregado " + c.scope().key() + " cita unha enumeración inexistente");
            Set<CoverageScope> expected = expectedAggregateChildren(c.stepOrdinal(), observations, profile);
            Require.that(expected.equals(new TreeSet<>(c.childScopes())), "INV-COV-2",
                    "os fillos do agregado non son os derivados da enumeración e do ámbito: " + expected);
            CoverageRecord again = CoverageRecord.aggregate(enumeration, expected, stepBased, interruption);
            Require.that(again.equals(c), "INV-COV-2", "o agregado " + c.scope().key() + " non coincide co recalculado");
        }

        // Diagnósticos, perfil do sistema e capacidades.
        Set<String> diagnosticIds = new HashSet<>();
        for (Diagnostic d : diagnostics) {
            Require.that(diagnosticIds.add(d.id()), Require.MODEL, "diagnóstico duplicado");
            if (d.stepOrdinal() != null) {
                Require.that(stepByOrdinal.containsKey(d.stepOrdinal()), Require.MODEL, "diagnóstico dun paso inexistente");
            }
            if (d.evidenceId() != null) {
                Require.that(evidenceById.containsKey(d.evidenceId()), Require.MODEL, "diagnóstico cunha evidencia inexistente");
            }
        }
        if (systemProfile != null) {
            for (String id : systemProfile.evidenceIds()) {
                Require.that(evidenceById.containsKey(id), "INV-EV-1", "perfil do sistema cunha evidencia inexistente");
            }
        }
        Set<String> capabilityNames = new HashSet<>();
        for (Capability c : capabilities) {
            Require.that(capabilityNames.add(c.name()), Require.MODEL, "capacidade duplicada: " + c.name());
            for (String id : c.evidenceIds()) {
                Require.that(evidenceById.containsKey(id), "INV-EV-1", "capacidade cunha evidencia inexistente");
            }
            checkAssumptions(c.assumptionIds(), assumptionIds, synthetic, "a capacidade " + c.name());
        }
    }

    /** PD-12: supostos declarados e, en snapshots sintéticos, obrigatorios. */
    private static void checkAssumptions(List<String> cited, Set<String> declared, boolean synthetic, String what) {
        for (String id : cited) {
            Require.that(declared.contains(id), "B4.12", what + " cita un suposto non declarado: " + id);
        }
        if (synthetic) {
            Require.that(!cited.isEmpty(), "PD-12", what + " é sintético e debe citar os supostos que non valida");
        }
    }

    private static boolean tracesToRow(ObjectObservation o, Map<String, Evidence> evidenceById) {
        Deque<String> pending = new ArrayDeque<>(List.of(o.evidenceId()));
        Set<String> seen = new HashSet<>();
        while (!pending.isEmpty()) {
            Evidence e = evidenceById.get(pending.pop());
            if (e == null || !seen.add(e.id())) {
                continue;
            }
            if (e.kind() == EvidenceKind.CATALOG_ROW && e.locator().stepOrdinal() == o.stepOrdinal()
                    && e.locator().rowIndex() == o.rowIndex()) {
                return true;
            }
            pending.addAll(e.derivedFrom());
        }
        return false;
    }
}
