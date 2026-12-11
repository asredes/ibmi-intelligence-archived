package ibmi.intelligence.domain.snapshot;

import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.coverage.CoverageRecord;
import ibmi.intelligence.domain.diagnostic.Diagnostic;
import ibmi.intelligence.domain.evidence.Evidence;
import ibmi.intelligence.domain.extraction.ExtractionRun;
import ibmi.intelligence.domain.extraction.ExtractionStep;
import ibmi.intelligence.domain.extraction.RunInterruption;
import ibmi.intelligence.domain.object.ObjectObservation;
import ibmi.intelligence.domain.system.Capability;
import ibmi.intelligence.domain.system.ConnectionProfile;
import ibmi.intelligence.domain.system.IdentityCheckResult;
import ibmi.intelligence.domain.system.ObservedSystemIdentity;
import ibmi.intelligence.domain.system.SystemProfile;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Contido completo dun snapshot, sen os hashes. O construtor ordena as listas de forma determinista
 * e comproba todas as invariantes cruzadas ({@link SnapshotValidator}). Non pode existir unha instancia inválida.
 *
 * <p>O construtor sen modelo crea un contido I1-B2 sen interrupción (o modelo conxelado). I1-B3 só se crea indicando
 * o modelo explicitamente (C5b).
 *
 * @param systemProfile nulo se non se obtivo (por exemplo, o paso fallou): "non observado", non "non existe"
 * @param contentModel modelo de contido co que se valida e se canonicaliza
 * @param interruption interrupción da execución; nula se non houbo (só I1-B3)
 */
public record SnapshotData(String snapshotId, ExtractionRun run, ConnectionProfile profile,
                           ObservedSystemIdentity observedIdentity, IdentityCheckResult identityCheck,
                           SystemProfile systemProfile, List<Capability> capabilities, List<ExtractionStep> steps,
                           List<RawArtifact> artifacts, List<Evidence> evidence, List<CoverageRecord> coverage,
                           List<ObjectObservation> observations, List<Diagnostic> diagnostics,
                           List<Assumption> assumptions, ContentModel contentModel, RunInterruption interruption) {
    public SnapshotData {
        Require.nonBlank(snapshotId, "snapshotId");
        Require.notNull(run, "run");
        Require.notNull(profile, "profile");
        Require.notNull(observedIdentity, "observedIdentity");
        Require.notNull(identityCheck, "identityCheck");
        Require.notNull(contentModel, "contentModel");
        capabilities = sorted(capabilities, "capabilities", Comparator.comparing(Capability::name));
        steps = sorted(steps, "steps", Comparator.comparingInt(ExtractionStep::ordinal));
        artifacts = sorted(artifacts, "artifacts", Comparator.comparing(a -> a.hash().toString()));
        evidence = sorted(evidence, "evidence", Comparator.comparing(Evidence::id));
        coverage = sorted(coverage, "coverage", Comparator.comparing(CoverageRecord::sortKey));
        observations = sorted(observations, "observations",
                Comparator.comparingInt(ObjectObservation::stepOrdinal).thenComparingInt(ObjectObservation::rowIndex));
        diagnostics = sorted(diagnostics, "diagnostics", Comparator.comparing(Diagnostic::id));
        assumptions = sorted(assumptions, "assumptions", Comparator.comparing(Assumption::id));
        SnapshotValidator.validate(contentModel, run, profile, observedIdentity, identityCheck, systemProfile,
                capabilities, steps, artifacts, evidence, coverage, observations, diagnostics, assumptions,
                interruption);
    }

    /** Contido I1-B2 (modelo conxelado), sen interrupción. */
    public SnapshotData(String snapshotId, ExtractionRun run, ConnectionProfile profile,
                        ObservedSystemIdentity observedIdentity, IdentityCheckResult identityCheck,
                        SystemProfile systemProfile, List<Capability> capabilities, List<ExtractionStep> steps,
                        List<RawArtifact> artifacts, List<Evidence> evidence, List<CoverageRecord> coverage,
                        List<ObjectObservation> observations, List<Diagnostic> diagnostics,
                        List<Assumption> assumptions) {
        this(snapshotId, run, profile, observedIdentity, identityCheck, systemProfile, capabilities, steps, artifacts,
                evidence, coverage, observations, diagnostics, assumptions, ContentModel.I1_B2, null);
    }

    private static <T> List<T> sorted(List<T> list, String field, Comparator<T> order) {
        return Require.noNullElements(list, field).stream().sorted(order).toList();
    }

    public Optional<ExtractionStep> step(int ordinal) {
        return steps.stream().filter(s -> s.ordinal() == ordinal).findFirst();
    }

    public Optional<Evidence> evidenceById(String id) {
        return evidence.stream().filter(e -> e.id().equals(id)).findFirst();
    }

    public Optional<RawArtifact> artifact(String hash) {
        return artifacts.stream().filter(a -> a.hash().toString().equals(hash)).findFirst();
    }
}
