package ibmi.intelligence.domain.snapshot;

import ibmi.intelligence.domain.canonical.CanonicalJson;
import ibmi.intelligence.domain.coverage.CoverageRecord;
import ibmi.intelligence.domain.coverage.CoverageScope;
import ibmi.intelligence.domain.coverage.ObjectTypeSelection;
import ibmi.intelligence.domain.extraction.ExtractionStep;
import ibmi.intelligence.domain.extraction.ProviderDescriptor;
import ibmi.intelligence.domain.extraction.RunInterruption;
import ibmi.intelligence.domain.extraction.StepExecution;
import ibmi.intelligence.domain.extraction.StepWarning;
import ibmi.intelligence.domain.hash.HashValue;
import ibmi.intelligence.domain.hash.Sha256;
import ibmi.intelligence.domain.object.ObjectIncarnation;
import ibmi.intelligence.domain.object.ObjectKey;
import ibmi.intelligence.domain.object.ObjectObservation;
import ibmi.intelligence.domain.object.ObservedValue;
import ibmi.intelligence.domain.system.Capability;
import ibmi.intelligence.domain.system.ConnectionProfile;
import ibmi.intelligence.domain.system.ExpectedIdentifier;
import ibmi.intelligence.domain.system.IdentityFinding;
import ibmi.intelligence.domain.system.ObservedIdentifier;
import ibmi.intelligence.domain.system.PtfGroupObservation;
import ibmi.intelligence.domain.system.SystemProfile;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Formas canónicas do snapshot (D-4; Proposta nova, non validada pola investigación).
 *
 * <p><b>Contido (CANON-V1).</b> {@code content_hash = SHA-256("CANON-V1" + X'0A' + JSON CANON-V1 do contido)}.
 * Os campos que identifican a execución ou dependen do reloxo (snapshotId, runId, instantes e duracións)
 * substitúense polo marcador {@value #VOLATILE}, como fai Inv. 6.8.1 §7.2.1 coa representación de comparación;
 * os valores orixinais consérvanse no manifesto. A versión da ferramenta e os provedores son metadatos do ambiente:
 * van só no manifesto. Dúas execucións equivalentes dan o mesmo content_hash.
 *
 * <p><b>Manifesto (MANIFEST-V1).</b> {@code manifest_hash = SHA-256("MANIFEST-V1" + X'0A' + JSON CANON-V1 do manifesto)}.
 * Inclúe o content_hash, os identificadores da execución, os instantes, a ferramenta, os provedores e a lista de
 * artefactos (hash, tamaño, tipo). Identifica unha execución concreta: dúas execucións distintas teñen
 * manifest_hash distintos aínda que o seu contido sexa igual. Igualdade de contido non é identidade de execución.
 */
public final class SnapshotCanonicalForm {
    public static final String CONTENT_RULE = "CANON-V1";
    public static final String MANIFEST_RULE = "MANIFEST-V1";
    public static final String VOLATILE = "<volatile>";
    /**
     * Versión do modelo de contido que se canonicaliza (Etapa B′). CANON-V1 (a serialización) non cambia; o que
     * cambia entre modelos son os campos do contido. Os hashes de modelos distintos non se comparan entre si.
     * I1-B1: Etapa B. I1-B2: Etapa B′ (tipos pedidos, declarante e data, supostos en capacidades e identidade,
     * columna da data de creación). I1-B3: C5b (entrega declarada dos pasos e interrupción da execución).
     *
     * <p>Esta constante identifica o modelo conxelado I1-B2. Ata C5b era o único que cargaba a persistencia; desde
     * C5c a persistencia carga I1-B2 e I1-B3 e non usa esta constante. A forma canónica dun contido concreto usa
     * sempre o seu propio modelo ({@link SnapshotData#contentModel()}): o contido I1-B2 produce exactamente os mesmos
     * bytes que antes de C5b, e o I1-B3 engade os seus campos.
     */
    public static final String CONTENT_MODEL = ContentModel.I1_B2.id();

    private SnapshotCanonicalForm() {
    }

    public static String contentJson(SnapshotData d) {
        return CanonicalJson.write(content(d));
    }

    public static HashValue contentHash(SnapshotData d) {
        return Sha256.ofLabelled(CONTENT_RULE, CanonicalJson.writeUtf8(content(d)));
    }

    public static String manifestJson(SnapshotData d, HashValue contentHash) {
        return CanonicalJson.write(manifest(d, contentHash));
    }

    public static HashValue manifestHash(String manifestJson) {
        return Sha256.ofLabelled(MANIFEST_RULE, manifestJson.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    static Map<String, Object> content(SnapshotData d) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("canon", CONTENT_RULE);
        m.put("contentModel", d.contentModel().id());
        m.put("snapshotId", VOLATILE);
        Map<String, Object> run = new LinkedHashMap<>();
        run.put("runId", VOLATILE);
        run.put("systemId", d.run().systemId().value());
        run.put("profileId", d.run().profileId());
        run.put("mode", d.run().mode().name());
        run.put("dataOrigin", d.run().dataOrigin().name());
        run.put("state", d.run().state().name());
        run.put("startedAt", VOLATILE);
        run.put("endedAt", VOLATILE);
        m.put("run", run);
        m.put("profile", profile(d.profile()));
        m.put("observedIdentity", d.observedIdentity().identifiers().stream()
                .sorted(Comparator.comparing((ObservedIdentifier o) -> o.type().name())
                        .thenComparing(ObservedIdentifier::channel).thenComparing(ObservedIdentifier::source)
                        .thenComparing(o -> o.value() == null ? "" : o.value()))
                .map(SnapshotCanonicalForm::observedIdentifier).toList());
        Map<String, Object> check = new LinkedHashMap<>();
        check.put("status", d.identityCheck().status().name());
        check.put("findings", d.identityCheck().findings().stream().map(SnapshotCanonicalForm::finding).toList());
        m.put("identityCheck", check);
        m.put("systemProfile", d.systemProfile() == null ? null : systemProfile(d.systemProfile()));
        m.put("capabilities", d.capabilities().stream().map(SnapshotCanonicalForm::capability).toList());
        boolean b3 = d.contentModel() == ContentModel.I1_B3;
        m.put("steps", d.steps().stream().map(s -> step(s, b3)).toList());
        if (b3) {
            m.put("interruption", d.interruption() == null ? null : interruption(d.interruption()));
        }
        m.put("artifacts", d.artifacts().stream().map(SnapshotCanonicalForm::artifact).toList());
        m.put("evidence", d.evidence().stream().map(e -> (Object) e.canonical()).toList());
        m.put("coverage", d.coverage().stream().map(SnapshotCanonicalForm::coverage).toList());
        m.put("observations", d.observations().stream().map(SnapshotCanonicalForm::observation).toList());
        m.put("diagnostics", d.diagnostics().stream().map(x -> (Object) x.canonical()).toList());
        m.put("assumptions", d.assumptions().stream().map(a -> {
            Map<String, Object> x = new LinkedHashMap<>();
            x.put("id", a.id());
            x.put("statement", a.statement());
            return (Object) x;
        }).toList());
        return m;
    }

    static Map<String, Object> manifest(SnapshotData d, HashValue contentHash) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("format", MANIFEST_RULE);
        m.put("canon", CONTENT_RULE);
        m.put("contentModel", d.contentModel().id());
        m.put("contentHash", contentHash.toString());
        m.put("snapshotId", d.snapshotId());
        m.put("runId", d.run().runId());
        m.put("dataOrigin", d.run().dataOrigin().name());
        m.put("toolVersion", d.run().toolVersion());
        m.put("startedAt", d.run().startedAt().toString());
        m.put("endedAt", d.run().endedAt().toString());
        List<Object> providers = new ArrayList<>();
        for (ProviderDescriptor p : d.run().providers()) {
            Map<String, Object> x = new LinkedHashMap<>();
            x.put("providerId", p.providerId());
            x.put("version", p.version());
            x.put("kind", p.kind());
            x.put("footprint", p.footprintStatement());
            providers.add(x);
        }
        m.put("providers", providers);
        List<Object> timings = new ArrayList<>();
        for (ExtractionStep s : d.steps()) {
            if (s.execution() instanceof StepExecution.Executed ex) {
                Map<String, Object> x = new LinkedHashMap<>();
                x.put("step", (long) s.ordinal());
                x.put("startedAt", ex.startedAt().toString());
                x.put("durationMillis", ex.durationMillis());
                timings.add(x);
            }
        }
        m.put("stepTimings", timings);
        m.put("artifacts", d.artifacts().stream().map(SnapshotCanonicalForm::artifact).toList());
        return m;
    }

    private static Object profile(ConnectionProfile p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("profileId", p.profileId());
        m.put("systemId", p.systemId().value());
        m.put("mode", p.mode().name());
        m.put("allowedLibraries", p.allowedLibraries());
        m.put("providerId", p.providerId());
        Map<String, Object> exp = new LinkedHashMap<>();
        exp.put("declarationEvidenceId", p.expectedIdentity().declarationEvidenceId());
        exp.put("identifiers", p.expectedIdentity().identifiers().stream()
                .sorted(Comparator.comparing((ExpectedIdentifier e) -> e.type().name()))
                .map(e -> {
                    Map<String, Object> x = new LinkedHashMap<>();
                    x.put("type", e.type().label());
                    x.put("role", e.role().name());
                    x.put("value", e.value());
                    return (Object) x;
                }).toList());
        m.put("expectedIdentity", exp);
        return m;
    }

    private static Object observedIdentifier(ObservedIdentifier o) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("type", o.type().label());
        m.put("availability", o.availability().name());
        m.put("value", o.value());
        m.put("channel", o.channel());
        m.put("source", o.source());
        m.put("evidenceId", o.evidenceId());
        m.put("assumptionIds", o.assumptionIds());
        return m;
    }

    private static Object finding(IdentityFinding f) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("code", f.code().name());
        m.put("type", f.type().label());
        m.put("detail", f.detail());
        return m;
    }

    private static Object systemProfile(SystemProfile p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("releaseRaw", p.releaseRaw());
        m.put("jobCcsidRaw", p.jobCcsidRaw());
        m.put("evidenceIds", p.evidenceIds());
        List<Object> groups = new ArrayList<>();
        for (PtfGroupObservation g : p.ptfGroups()) {
            Map<String, Object> x = new LinkedHashMap<>();
            x.put("groupId", g.groupId());
            x.put("levelRaw", g.levelRaw());
            x.put("statusRaw", g.statusRaw());
            groups.add(x);
        }
        m.put("ptfGroups", groups);
        return m;
    }

    private static Object capability(Capability c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", c.name());
        m.put("state", c.state().name());
        m.put("detail", c.detail());
        m.put("evidenceIds", c.evidenceIds());
        m.put("assumptionIds", c.assumptionIds());
        return m;
    }

    /** Interrupción (só I1-B3). Non ten instantes: non hai campos volátiles. */
    private static Object interruption(RunInterruption i) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("afterOrdinal", (long) i.afterOrdinal());
        m.put("operation", i.operation());
        m.put("capability", i.capability().name());
        m.put("scope", i.scope().key());
        m.put("objectTypes", types(i.objectTypes()));
        m.put("parameters", new LinkedHashMap<String, Object>(i.parameters()));
        m.put("assumptionIds", i.assumptionIds());
        m.put("cause", i.cause().name());
        m.put("abstentionReason", i.abstentionReason());
        m.put("classificationRule", i.classificationRule());
        m.put("deliveryReport", i.deliveryReport().name());
        m.put("sentText", i.sentText());
        m.put("attemptedText", i.attemptedText());
        m.put("detail", i.detail());
        m.put("artifactHash", i.artifactHash() == null ? null : i.artifactHash().toString());
        return m;
    }

    private static Object step(ExtractionStep s, boolean b3) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ordinal", (long) s.ordinal());
        m.put("operation", s.operation());
        m.put("capability", s.capability().name());
        m.put("scope", s.scope().key());
        m.put("objectTypes", types(s.objectTypes()));
        m.put("parameters", new LinkedHashMap<String, Object>(s.parameters()));
        m.put("assumptionIds", s.assumptionIds());
        Map<String, Object> ex = new LinkedHashMap<>();
        switch (s.execution()) {
            case StepExecution.NotAttempted na -> {
                ex.put("kind", "NOT_ATTEMPTED");
                ex.put("reason", na.reason().name());
                ex.put("policyRule", na.policyRule() == null ? null : na.policyRule().id());
                ex.put("detail", na.detail());
            }
            case StepExecution.Executed e -> {
                ex.put("kind", "EXECUTED");
                ex.put("channel", e.channel());
                if (b3) {
                    ex.put("deliveryReport", e.deliveryReport().name());
                    ex.put("attemptedText", e.attemptedText());
                }
                ex.put("sentText", e.sentText());
                ex.put("outcome", e.outcome().name());
                ex.put("classificationRule", e.classificationRule());
                ex.put("sqlState", e.sqlState());
                ex.put("sqlCode", e.sqlCode());
                ex.put("rowCount", e.rowCount());
                ex.put("warnings", e.warnings().stream().map(SnapshotCanonicalForm::warning).toList());
                ex.put("startedAt", VOLATILE);
                ex.put("durationMillis", VOLATILE);
                ex.put("artifactHash", e.artifactHash().toString());
            }
        }
        m.put("execution", ex);
        return m;
    }

    private static Object warning(StepWarning w) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("codeKind", w.codeKind().name());
        m.put("code", w.code());
        m.put("message", w.messageLiteral());
        m.put("authorizationRelated", w.authorizationRelated());
        m.put("classificationRule", w.classificationRule());
        return m;
    }

    private static Object artifact(RawArtifact a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("hash", a.hash().toString());
        m.put("size", (long) a.size());
        m.put("mediaType", a.mediaType());
        return m;
    }

    private static Object coverage(CoverageRecord c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("scope", c.scope().key());
        m.put("capability", c.capability().name());
        m.put("objectTypes", types(c.objectTypes()));
        m.put("state", c.state().name());
        m.put("basis", c.basis().name());
        m.put("step", (long) c.stepOrdinal());
        m.put("rowCount", c.rowCount());
        m.put("childScopes", c.childScopes().stream().map(CoverageScope::key).toList());
        m.put("reason", c.reason());
        return m;
    }

    private static Object observation(ObjectObservation o) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("step", (long) o.stepOrdinal());
        m.put("row", (long) o.rowIndex());
        ObjectKey k = o.key();
        Map<String, Object> key = new LinkedHashMap<>();
        key.put("systemId", k.systemId().value());
        key.put("namespace", k.namespace());
        key.put("library", k.library());
        key.put("name", k.name());
        key.put("type", k.type());
        m.put("key", key);
        Map<String, Object> inc = new LinkedHashMap<>();
        inc.put("id", o.incarnation().incarnationId());
        inc.put("known", o.incarnation() instanceof ObjectIncarnation.Known);
        inc.put("created", o.incarnation() instanceof ObjectIncarnation.Known kn ? kn.observedCreationRaw() : null);
        m.put("incarnation", inc);
        Map<String, Object> attrs = new LinkedHashMap<>();
        for (Map.Entry<String, ObservedValue> e : o.attributes().entrySet()) {
            Map<String, Object> v = new LinkedHashMap<>();
            v.put("kind", e.getValue().kind().name());
            v.put("raw", e.getValue().raw());
            attrs.put(e.getKey(), v);
        }
        m.put("attributes", attrs);
        m.put("creationAttribute", o.creationAttribute());
        m.put("evidenceId", o.evidenceId());
        return m;
    }

    private static Object types(ObjectTypeSelection t) {
        if (t == null) {
            return null;
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("all", t.all());
        m.put("types", t.types());
        return m;
    }
}
