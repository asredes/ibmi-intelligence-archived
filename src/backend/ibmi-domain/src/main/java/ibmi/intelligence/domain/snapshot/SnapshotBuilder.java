package ibmi.intelligence.domain.snapshot;

import ibmi.intelligence.domain.canonical.CanonicalJson;
import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.common.InvariantViolationException;
import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.coverage.CoverageBasis;
import ibmi.intelligence.domain.coverage.CoverageRecord;
import ibmi.intelligence.domain.diagnostic.CodeKind;
import ibmi.intelligence.domain.diagnostic.Diagnostic;
import ibmi.intelligence.domain.diagnostic.DiagnosticSeverity;
import ibmi.intelligence.domain.evidence.Evidence;
import ibmi.intelligence.domain.extraction.ExtractionRun;
import ibmi.intelligence.domain.extraction.DeliveryReport;
import ibmi.intelligence.domain.extraction.ExtractionStep;
import ibmi.intelligence.domain.extraction.InterruptionCause;
import ibmi.intelligence.domain.extraction.RunInterruption;
import ibmi.intelligence.domain.extraction.StepExecution;
import ibmi.intelligence.domain.hash.HashValue;
import ibmi.intelligence.domain.object.ObjectObservation;
import ibmi.intelligence.domain.system.Capability;
import ibmi.intelligence.domain.system.ConnectionProfile;
import ibmi.intelligence.domain.system.IdentityGuard;
import ibmi.intelligence.domain.system.ObservedSystemIdentity;
import ibmi.intelligence.domain.system.SystemProfile;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Construtor dun snapshot aberto. {@link #build()} valida, sela e pecha o construtor: despois non admite cambios
 * (B5.4). A cobertura STEP non se engade a man: derívase de cada paso (INV-COV-1, D-3). Os agregados
 * decláranse coa súa enumeración e os fillos esperados e calcúlanse no peche (INV-COV-2).
 * A garda de identidade calcúlase desde o perfil e a identidade observada (A1.2.2).
 *
 * <p><b>Modelo de contido.</b> Desde C5c (decisión D1), {@link #SnapshotBuilder(String)} constrúe I1-B3, o modelo
 * actual. I1-B2 (o modelo conxelado) só se constrúe indicándoo explicitamente
 * ({@link #SnapshotBuilder(String, ContentModel)}); a súa forma canónica non cambia.
 *
 * <p><b>Interrupción (I1-B3, C5b).</b> {@link #interruption} recibe a interrupción sen resolver, os supostos da
 * orixe da resposta e os bytes recibidos. Todos os supostos relevantes (pasos, identificadores, capacidades) deben
 * entregarse antes de {@link #build()}: non hai unha segunda fase. En {@code build()}, despois de reunir os
 * supostos declarados, aplícase {@value #ASSUMPTIONS_RULE} de forma determinista:
 * <ol>
 *   <li>os supostos da orixe ordénanse por identificador (orde lexicográfica de {@code String}); un identificador
 *       repetido co mesmo enunciado procésase unha vez, e con enunciados distintos é unha violación de modelo;</li>
 *   <li>mesmo identificador e enunciado xa declarado: citable; identificador non declarado: citable e declárase;
 *       mesmo identificador con outro enunciado: conflito;</li>
 *   <li>a interrupción cita exactamente os citables, ordenados por identificador;</li>
 *   <li>cada conflito produce un diagnóstico TOOL {@value #CONFLICT_CODE}, sen ordinal;</li>
 *   <li>DB-4: nun snapshot SYNTHETIC con bytes recibidos e sen ningún suposto citable, a interrupción non
 *       referencia os bytes, estes non se engaden ao snapshot e o seu hash e tamaño quedan, literais, nun
 *       diagnóstico TOOL {@value #NOT_PRESERVED_CODE}. Nun snapshot REAL, os bytes consérvanse sempre.</li>
 * </ol>
 * O resultado non depende da orde das chamadas ao builder.
 */
public final class SnapshotBuilder {
    /** Regra versionada da resolución de supostos dunha interrupción (C5b). */
    public static final String ASSUMPTIONS_RULE = "C5-ASSUMPTIONS-V1";
    /** Código do diagnóstico dun suposto da orixe que non se pode declarar por conflito. */
    public static final String CONFLICT_CODE = "C5-ASSUMPTION-CONFLICT";
    /** Código do diagnóstico de bytes recibidos que non se conservan no snapshot (DB-4). */
    public static final String NOT_PRESERVED_CODE = "C5-ARTIFACT-NOT-PRESERVED";

    private final String snapshotId;
    private final ContentModel contentModel;
    private RunInterruption interruption;
    private List<Assumption> interruptionOriginAssumptions;
    private RawArtifact interruptionReceived;
    private ExtractionRun run;
    private ConnectionProfile profile;
    private ObservedSystemIdentity observedIdentity = new ObservedSystemIdentity(List.of());
    private SystemProfile systemProfile;
    private final List<Capability> capabilities = new ArrayList<>();
    private final List<ExtractionStep> steps = new ArrayList<>();
    private final Map<String, RawArtifact> artifacts = new LinkedHashMap<>();
    private final Map<String, Evidence> evidence = new LinkedHashMap<>();
    private final List<Integer> aggregates = new ArrayList<>();
    private final List<ObjectObservation> observations = new ArrayList<>();
    private final Map<String, Diagnostic> diagnostics = new LinkedHashMap<>();
    private final Map<String, Assumption> assumptions = new LinkedHashMap<>();
    private boolean sealed;

    /** Snapshot I1-B3, o modelo por defecto desde C5c (D1). */
    public SnapshotBuilder(String snapshotId) {
        this(snapshotId, ContentModel.I1_B3);
    }

    /** Snapshot do modelo indicado. I1-B2 (conxelado) só se constrúe por esta vía. */
    public SnapshotBuilder(String snapshotId, ContentModel contentModel) {
        this.snapshotId = Require.nonBlank(snapshotId, "snapshotId");
        this.contentModel = Require.notNull(contentModel, "contentModel");
    }

    /**
     * Interrupción da execución (só I1-B3; como moito unha).
     *
     * <p><b>Contrato dos supostos (C5b, MINOR-4).</b> A interrupción só cita supostos <b>da orixe da resposta</b>: os
     * que declara a fonte dos bytes recibidos (en C2/C4, {@code ResponseOrigin.sourceAssumptions}, que
     * {@code NotRepresentable.sourceAssumptions} expón sen cambios). Non existen "supostos do plan": a operación
     * planificada non leva supostos, e os dos pasos fíxaos C4 a partir da orixe e das regras que aplica; cando C4 se
     * abstén non aplica ningunha regra. Quen chama non debe engadir a esta lista supostos doutros pasos, das regras de
     * C4 nin doutra procedencia: iso faría citables supostos que non declara a orixe e ocultaría DB-4. Sen resposta
     * (PROVIDER_FAILURE, PROVIDER_CANNOT_SERVE) non hai orixe: a lista é baleira.
     *
     * @param pending interrupción sen resolver: sen supostos citados nin artefacto (resólveos {@code build()})
     * @param responseOriginAssumptions supostos declarados pola orixe da resposta; baleiro se non houbo resposta
     * @param received bytes recibidos; nulo se non hai resposta. Só nunha resposta non representable; con NOT_SENT,
     *        baleiro (C2-D14)
     */
    public SnapshotBuilder interruption(RunInterruption pending, List<Assumption> responseOriginAssumptions,
                                        RawArtifact received) {
        open();
        Require.that(contentModel == ContentModel.I1_B3, Require.MODEL,
                "só un snapshot I1-B3 pode levar unha interrupción (este é " + contentModel.id() + ")");
        Require.that(interruption == null, RunInterruption.RULE, "un snapshot ten como moito unha interrupción");
        Require.notNull(pending, "pending");
        Require.noNullElements(responseOriginAssumptions, "responseOriginAssumptions");
        Require.that(pending.assumptionIds().isEmpty() && pending.artifactHash() == null, RunInterruption.RULE,
                "a interrupción entrégase sen resolver: os supostos citados e o artefacto resólveos o snapshot");
        Require.that(received == null || pending.cause() == InterruptionCause.UNREPRESENTABLE_RESPONSE,
                RunInterruption.RULE, "só unha resposta non representable ten bytes recibidos");
        Require.that(responseOriginAssumptions.isEmpty()
                        || pending.cause() == InterruptionCause.UNREPRESENTABLE_RESPONSE, RunInterruption.RULE,
                "sen resposta non hai orixe: unha interrupción " + pending.cause() + " non recibe supostos da orixe");
        // C2-D14: se non se enviou nada, non se recibiu nada. Compróbase aquí porque, en DB-4, os bytes non chegan ao
        // snapshot e o validador non os vería.
        Require.that(received == null || pending.deliveryReport() != DeliveryReport.NOT_SENT || received.size() == 0,
                StepExecution.Executed.DELIVERY_RULE, "unha interrupción NOT_SENT non pode ter bytes recibidos");
        this.interruptionOriginAssumptions = List.copyOf(responseOriginAssumptions);
        this.interruptionReceived = received;
        this.interruption = pending;
        return this;
    }

    public SnapshotBuilder run(ExtractionRun run) {
        open();
        this.run = run;
        return this;
    }

    public SnapshotBuilder profile(ConnectionProfile profile) {
        open();
        this.profile = profile;
        return this;
    }

    public SnapshotBuilder observedIdentity(ObservedSystemIdentity identity) {
        open();
        this.observedIdentity = identity;
        return this;
    }

    public SnapshotBuilder systemProfile(SystemProfile systemProfile) {
        open();
        this.systemProfile = systemProfile;
        return this;
    }

    public SnapshotBuilder capability(Capability c) {
        open();
        capabilities.add(c);
        return this;
    }

    public SnapshotBuilder step(ExtractionStep s) {
        open();
        steps.add(s);
        return this;
    }

    /** Engade un artefacto. Engadir de novo os mesmos bytes non ten efecto (identidade por hash). */
    public SnapshotBuilder artifact(RawArtifact a) {
        open();
        artifacts.putIfAbsent(a.hash().toString(), a);
        return this;
    }

    /** Engade unha evidencia. O mesmo contido ten o mesmo identificador e non se duplica. */
    public SnapshotBuilder evidence(Evidence e) {
        open();
        evidence.putIfAbsent(e.id(), e);
        return this;
    }

    /**
     * Declara o agregado de inventario de obxectos do ámbito SYSTEM a partir dun paso de enumeración de bibliotecas
     * (PD-3 modificada). Os fillos esperados non se pasan: derívanse no peche da enumeración e do ámbito do perfil.
     */
    public SnapshotBuilder aggregateObjectInventory(int enumerationStep) {
        open();
        aggregates.add(enumerationStep);
        return this;
    }

    public SnapshotBuilder observation(ObjectObservation o) {
        open();
        observations.add(o);
        return this;
    }

    public SnapshotBuilder diagnostic(Diagnostic d) {
        open();
        diagnostics.putIfAbsent(d.id(), d);
        return this;
    }

    public SnapshotBuilder assumption(Assumption a) {
        open();
        Assumption previous = assumptions.putIfAbsent(a.id(), a);
        Require.that(previous == null || previous.equals(a), Require.MODEL, "o suposto " + a.id() + " xa existe con outro enunciado");
        return this;
    }

    /** Valida, sela e pecha. Tras esta chamada calquera modificación lanza unha violación de B5.4. */
    public Snapshot build() {
        open();
        Require.notNull(run, "run");
        Require.notNull(profile, "profile");
        // Copias locais: se a construción falla, o builder queda como estaba.
        Map<String, RawArtifact> finalArtifacts = new LinkedHashMap<>(artifacts);
        Map<String, Diagnostic> finalDiagnostics = new LinkedHashMap<>(diagnostics);
        Map<String, Assumption> finalAssumptions = new LinkedHashMap<>(assumptions);
        RunInterruption finalInterruption = interruption == null ? null
                : resolveInterruption(finalArtifacts, finalDiagnostics, finalAssumptions);

        List<CoverageRecord> coverage = new ArrayList<>();
        for (ExtractionStep s : steps) {
            coverage.add(CoverageRecord.fromStep(s));
        }
        List<CoverageRecord> stepBased = List.copyOf(coverage);
        for (int enumerationStep : aggregates) {
            CoverageRecord enumeration = stepBased.stream()
                    .filter(c -> c.basis() == CoverageBasis.STEP && c.stepOrdinal() == enumerationStep)
                    .findFirst()
                    .orElseThrow(() -> new InvariantViolationException("INV-COV-2",
                            "o agregado cita unha enumeración inexistente: paso " + enumerationStep));
            coverage.add(CoverageRecord.aggregate(enumeration,
                    SnapshotValidator.expectedAggregateChildren(enumerationStep, observations, profile), stepBased,
                    finalInterruption));
        }
        SnapshotData data = new SnapshotData(snapshotId, run, profile, observedIdentity,
                IdentityGuard.check(profile.expectedIdentity(), observedIdentity), systemProfile,
                capabilities, steps, List.copyOf(finalArtifacts.values()), List.copyOf(evidence.values()), coverage,
                observations, List.copyOf(finalDiagnostics.values()), List.copyOf(finalAssumptions.values()),
                contentModel, finalInterruption);
        Snapshot snapshot = Snapshot.seal(data);
        sealed = true;
        return snapshot;
    }

    /**
     * {@value #ASSUMPTIONS_RULE}: resolve os supostos citados e o artefacto da interrupción sobre as copias locais do
     * snapshot. Determinista: só usa listas ordenadas e mapas ordenados por identificador.
     */
    private RunInterruption resolveInterruption(Map<String, RawArtifact> finalArtifacts,
                                                Map<String, Diagnostic> finalDiagnostics,
                                                Map<String, Assumption> finalAssumptions) {
        // 1. Orde por identificador; repetidos co mesmo enunciado unha vez; con outro enunciado, violación de modelo.
        TreeMap<String, Assumption> source = new TreeMap<>();
        for (Assumption a : interruptionOriginAssumptions.stream().sorted(Comparator.comparing(Assumption::id)).toList()) {
            Assumption previous = source.putIfAbsent(a.id(), a);
            Require.that(previous == null || previous.equals(a), Require.MODEL,
                    "a orixe da interrupción declara o suposto " + a.id() + " con dous enunciados distintos");
        }
        // 2. Citables e conflitos fronte aos supostos xa declarados.
        List<String> citable = new ArrayList<>();
        List<Diagnostic> conflicts = new ArrayList<>();
        for (Assumption a : source.values()) {
            Assumption declared = finalAssumptions.get(a.id());
            if (declared == null) {
                finalAssumptions.put(a.id(), a);
                citable.add(a.id());
            } else if (declared.equals(a)) {
                citable.add(a.id());
            } else {
                conflicts.add(Diagnostic.of(DiagnosticSeverity.WARNING, CodeKind.TOOL, CONFLICT_CODE,
                        ASSUMPTIONS_RULE + ": o suposto " + CanonicalJson.write(a.id())
                                + " non se cita na interrupción por conflito; enunciado declarado="
                                + CanonicalJson.write(declared.statement()) + "; enunciado da orixe="
                                + CanonicalJson.write(a.statement()),
                        null, null, ASSUMPTIONS_RULE));
            }
        }
        conflicts.forEach(d -> finalDiagnostics.putIfAbsent(d.id(), d));
        // 3. Bytes recibidos: consérvanse salvo DB-4 (sintético e sen ningún suposto citable).
        HashValue artifactHash = null;
        if (interruptionReceived != null) {
            boolean synthetic = run.dataOrigin() == DataOrigin.SYNTHETIC;
            if (synthetic && citable.isEmpty()) {
                Diagnostic lost = Diagnostic.of(DiagnosticSeverity.ERROR, CodeKind.TOOL, NOT_PRESERVED_CODE,
                        ASSUMPTIONS_RULE + ": os bytes recibidos non se conservan no snapshot (ningún suposto da"
                                + " orixe é citable); hash=" + interruptionReceived.hash() + "; tamaño="
                                + interruptionReceived.size(),
                        null, null, ASSUMPTIONS_RULE);
                finalDiagnostics.putIfAbsent(lost.id(), lost);
            } else {
                finalArtifacts.putIfAbsent(interruptionReceived.hash().toString(), interruptionReceived);
                artifactHash = interruptionReceived.hash();
            }
        }
        return interruption.withResolution(citable, artifactHash);
    }

    private void open() {
        if (sealed) {
            throw new InvariantViolationException("B5.4-IMMUTABLE",
                    "o snapshot " + snapshotId + " xa está finalizado: unha corrección require unha nova ExtractionRun");
        }
    }
}
