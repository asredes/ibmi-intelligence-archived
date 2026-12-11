package ibmi.intelligence.persistence.sqlite;

import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.coverage.CoverageBasis;
import ibmi.intelligence.domain.coverage.CoverageRecord;
import ibmi.intelligence.domain.coverage.CoverageScope;
import ibmi.intelligence.domain.coverage.CoverageState;
import ibmi.intelligence.domain.coverage.ObjectTypeSelection;
import ibmi.intelligence.domain.coverage.ScopeKind;
import ibmi.intelligence.domain.diagnostic.CodeKind;
import ibmi.intelligence.domain.diagnostic.Diagnostic;
import ibmi.intelligence.domain.diagnostic.DiagnosticSeverity;
import ibmi.intelligence.domain.evidence.Evidence;
import ibmi.intelligence.domain.evidence.EvidenceKind;
import ibmi.intelligence.domain.evidence.EvidenceLocator;
import ibmi.intelligence.domain.evidence.Preservation;
import ibmi.intelligence.domain.evidence.ProducedBy;
import ibmi.intelligence.domain.extraction.DeliveryReport;
import ibmi.intelligence.domain.extraction.ExtractionCapability;
import ibmi.intelligence.domain.extraction.ExtractionRun;
import ibmi.intelligence.domain.extraction.ExtractionStep;
import ibmi.intelligence.domain.extraction.InterruptionCause;
import ibmi.intelligence.domain.extraction.NotAttemptedReason;
import ibmi.intelligence.domain.extraction.ProviderDescriptor;
import ibmi.intelligence.domain.extraction.RunInterruption;
import ibmi.intelligence.domain.extraction.RunState;
import ibmi.intelligence.domain.extraction.StepExecution;
import ibmi.intelligence.domain.extraction.StepOutcome;
import ibmi.intelligence.domain.extraction.StepWarning;
import ibmi.intelligence.domain.hash.HashValue;
import ibmi.intelligence.domain.object.ObjectIncarnation;
import ibmi.intelligence.domain.object.ObjectKey;
import ibmi.intelligence.domain.object.ObjectObservation;
import ibmi.intelligence.domain.object.ObservedValue;
import ibmi.intelligence.domain.snapshot.Assumption;
import ibmi.intelligence.domain.snapshot.ContentModel;
import ibmi.intelligence.domain.snapshot.RawArtifact;
import ibmi.intelligence.domain.snapshot.Snapshot;
import ibmi.intelligence.domain.snapshot.SnapshotCanonicalForm;
import ibmi.intelligence.domain.snapshot.SnapshotData;
import ibmi.intelligence.domain.system.Capability;
import ibmi.intelligence.domain.system.CapabilityState;
import ibmi.intelligence.domain.system.ConnectionProfile;
import ibmi.intelligence.domain.system.ExpectedIdentifier;
import ibmi.intelligence.domain.system.ExpectedIdentity;
import ibmi.intelligence.domain.system.IdentifierAvailability;
import ibmi.intelligence.domain.system.IdentifierRole;
import ibmi.intelligence.domain.system.IdentifierType;
import ibmi.intelligence.domain.system.IdentityCheckResult;
import ibmi.intelligence.domain.system.IdentityCheckStatus;
import ibmi.intelligence.domain.system.IdentityFinding;
import ibmi.intelligence.domain.system.ObservedIdentifier;
import ibmi.intelligence.domain.system.ObservedSystemIdentity;
import ibmi.intelligence.domain.system.PolicyRule;
import ibmi.intelligence.domain.system.ProfileMode;
import ibmi.intelligence.domain.system.PtfGroupObservation;
import ibmi.intelligence.domain.system.SystemId;
import ibmi.intelligence.domain.system.SystemProfile;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Gardado e carga de snapshots en SQLite.
 *
 * <ul>
 *   <li>{@link #save}: nunha soa transacción insire o snapshot en WRITING e todas as súas filas, e pásao a
 *       FINALIZED. A orde de inserción permite que os triggers de V003 comproben as invariantes que dependen doutras
 *       filas (bibliotecas permitidas antes dos pasos, pasos antes das evidencias). Os triggers impiden calquera
 *       cambio posterior (B5.4, G-1) e mesturar orixes (D-5, G-2).
 *       <b>I-PERS-MODEL (C5b):</b> antes de abrir a transacción compróbase que o modelo do snapshot se pode
 *       escribir co esquema realmente aplicado (ver {@link #WRITABLE_MODELS}); a etiqueta {@code content_model}
 *       gardada é sempre a do propio snapshot. Nun snapshot I1-B3 gárdanse ademais a entrega declarada dos pasos
 *       ({@code delivery_report}, {@code attempted_text}) e a interrupción ({@code run_interruption} e as súas
 *       táboas fillas); nun I1-B2 esas columnas quedan nulas e non hai interrupción.</li>
 *   <li>{@link #load}: carga os modelos de {@link #LOADABLE_MODELS} (C5c: I1-B2 e I1-B3), cada un cos seus propios
 *       construtores. Calquera outro modelo (por exemplo I1-B1) rexéitase explicitamente, sen reinterpretalo. Antes
 *       de reconstruír o contido compróbase que as filas corresponden ao modelo gardado ({@link #modelCoherence});
 *       despois o dominio volve comprobar todas as invariantes e recalcula content_hash e manifest_hash, que deben
 *       coincidir cos gardados.</li>
 * </ul>
 */
public final class SqliteSnapshotRepository {
    /**
     * Modelos de contido que se poden escribir con cada versión de esquema (número de migracións aplicadas e
     * verificadas). Coinciden cos que admite o trigger {@code trg_snapshot_insert_writing_same_origin} desa versión:
     * V003 só I1-B2; V004 (C5c) I1-B2 e I1-B3; V005 (C5d-0) os mesmos que V004. Unha versión que non estea aquí non
     * admite ningunha escritura.
     */
    static final Map<Integer, Set<String>> WRITABLE_MODELS = Map.of(
            3, Set.of(ContentModel.I1_B2.id()),
            4, Set.of(ContentModel.I1_B2.id(), ContentModel.I1_B3.id()),
            5, Set.of(ContentModel.I1_B2.id(), ContentModel.I1_B3.id()));

    /** Modelos de contido que este código carga e verifica (C5c). I1-B1 non se reinterpreta. */
    static final Set<ContentModel> LOADABLE_MODELS = Set.of(ContentModel.I1_B2, ContentModel.I1_B3);

    private final SqliteDatabase db;
    private final Connection c;

    public SqliteSnapshotRepository(SqliteDatabase db) {
        this.db = db;
        this.c = db.connection();
    }

    // ---------------------------------------------------------------- gardado

    public void save(Snapshot snapshot) {
        SnapshotData d = snapshot.data();
        if (d.run().dataOrigin() != db.origin()) {
            throw new PersistenceException("D-5", "un snapshot " + d.run().dataOrigin()
                    + " non se pode gardar nunha base de datos " + db.origin());
        }
        requireWritableModel(d.contentModel().id());
        if (exists(d.snapshotId())) {
            throw new PersistenceException("B5.4", "o snapshot xa existe e é inmutable: " + d.snapshotId());
        }
        try {
            c.setAutoCommit(false);
            try {
                insertAll(snapshot);
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new PersistenceException("SQLITE", "non se puido gardar o snapshot " + d.snapshotId()
                    + ": " + e.getMessage(), e);
        }
    }

    /**
     * I-PERS-MODEL (C5b): o modelo só se escribe se o admite a versión de esquema realmente aplicada. A versión só se
     * acepta se {@link MigrationRunner#verify} non atopa ningunha diferenza (todas as migracións do código aplicadas,
     * en secuencia, cos mesmos nomes e checksums, e ningunha descoñecida); entón é o número de migracións do código.
     * Se non se pode determinar con seguridade, rexéitase. Execútase antes de abrir a transacción: non deixa filas.
     */
    private void requireWritableModel(String model) {
        List<String> problems = MigrationRunner.verify(c);
        if (!problems.isEmpty()) {
            throw new PersistenceException("MODEL", "non se pode determinar con seguridade a versión do esquema; non"
                    + " se garda ningún snapshot: " + problems);
        }
        int version = MigrationRunner.MIGRATIONS.size();
        Set<String> writable = WRITABLE_MODELS.getOrDefault(version, Set.of());
        if (!writable.contains(model)) {
            throw new PersistenceException("MODEL", "o esquema aplicado (versión " + version + ") non admite gardar"
                    + " snapshots do modelo " + model + "; modelos admitidos: " + new java.util.TreeSet<>(writable));
        }
    }

    private void insertAll(Snapshot s) throws SQLException {
        SnapshotData d = s.data();
        String id = d.snapshotId();
        SystemProfile sp = d.systemProfile();
        exec("INSERT INTO snapshot (snapshot_id, state, data_origin, content_model, content_hash, manifest_hash, "
                        + "manifest_json, canon_rule, manifest_rule, identity_status, has_system_profile, release_raw, "
                        + "job_ccsid_raw) VALUES (?, 'WRITING', ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                id, d.run().dataOrigin().name(), d.contentModel().id(), s.contentHash().toString(),
                s.manifestHash().toString(), s.manifestJson(), SnapshotCanonicalForm.CONTENT_RULE,
                SnapshotCanonicalForm.MANIFEST_RULE, d.identityCheck().status().name(), sp == null ? 0 : 1,
                sp == null ? null : sp.releaseRaw(), sp == null ? null : sp.jobCcsidRaw());

        ExtractionRun r = d.run();
        exec("INSERT INTO extraction_run (snapshot_id, run_id, system_id, profile_id, mode, data_origin, tool_version, "
                        + "started_at, ended_at, state) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                id, r.runId(), r.systemId().value(), r.profileId(), r.mode().name(), r.dataOrigin().name(),
                r.toolVersion(), r.startedAt().toString(), r.endedAt().toString(), r.state().name());
        for (ProviderDescriptor p : r.providers()) {
            exec("INSERT INTO run_provider (snapshot_id, provider_id, version, kind, footprint) VALUES (?, ?, ?, ?, ?)",
                    id, p.providerId(), p.version(), p.kind(), p.footprintStatement());
        }
        for (RawArtifact a : d.artifacts()) {
            exec("INSERT INTO raw_artifact (snapshot_id, hash, media_type, size, bytes) VALUES (?, ?, ?, ?, ?)",
                    id, a.hash().toString(), a.mediaType(), a.size(), a.bytes());
        }
        for (Assumption a : d.assumptions()) {
            exec("INSERT INTO assumption (snapshot_id, assumption_id, statement) VALUES (?, ?, ?)", id, a.id(), a.statement());
        }
        ConnectionProfile p = d.profile();
        for (String lib : p.allowedLibraries()) {
            exec("INSERT INTO profile_allowed_library (snapshot_id, library) VALUES (?, ?)", id, lib);
        }
        boolean b3 = d.contentModel() == ContentModel.I1_B3;
        for (ExtractionStep st : d.steps()) {
            insertStep(id, st, b3);
        }
        for (Evidence e : d.evidence()) {
            exec("INSERT INTO evidence (snapshot_id, evidence_id, system_id, kind, preservation, artifact_hash, locator_step, "
                            + "locator_row, produced_by_process, produced_by_rule, produced_by_version, declaration_text, "
                            + "declared_by, declared_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    id, e.id(), e.systemId().value(), e.kind().name(), e.preservation().name(),
                    e.artifactHash() == null ? null : e.artifactHash().toString(), e.locator().stepOrdinal(),
                    e.locator().rowIndex(), e.producedBy().process(), e.producedBy().rule(), e.producedBy().version(),
                    e.declarationText(), e.declaredBy(), e.declaredAt() == null ? null : e.declaredAt().toString());
            List<String> cols = e.locator().columns();
            for (int i = 0; i < cols.size(); i++) {
                exec("INSERT INTO evidence_column (snapshot_id, evidence_id, ordinal, column_name) VALUES (?, ?, ?, ?)",
                        id, e.id(), i, cols.get(i));
            }
        }
        for (Evidence e : d.evidence()) {
            for (String src : e.derivedFrom()) {
                exec("INSERT INTO evidence_source (snapshot_id, evidence_id, source_evidence_id) VALUES (?, ?, ?)",
                        id, e.id(), src);
            }
        }
        exec("INSERT INTO profile (snapshot_id, profile_id, system_id, mode, provider_id, declaration_evidence_id) "
                        + "VALUES (?, ?, ?, ?, ?, ?)",
                id, p.profileId(), p.systemId().value(), p.mode().name(), p.providerId(),
                p.expectedIdentity().declarationEvidenceId());
        List<ExpectedIdentifier> exp = p.expectedIdentity().identifiers();
        for (int i = 0; i < exp.size(); i++) {
            ExpectedIdentifier e = exp.get(i);
            exec("INSERT INTO expected_identifier (snapshot_id, ordinal, type, role, value) VALUES (?, ?, ?, ?, ?)",
                    id, i, e.type().name(), e.role().name(), e.value());
        }
        List<ObservedIdentifier> obs = d.observedIdentity().identifiers();
        for (int i = 0; i < obs.size(); i++) {
            ObservedIdentifier o = obs.get(i);
            exec("INSERT INTO observed_identifier (snapshot_id, ordinal, type, availability, value, channel, source, evidence_id) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                    id, i, o.type().name(), o.availability().name(), o.value(), o.channel(), o.source(), o.evidenceId());
            for (String a : o.assumptionIds()) {
                exec("INSERT INTO observed_identifier_assumption (snapshot_id, identifier_ordinal, assumption_id) "
                        + "VALUES (?, ?, ?)", id, i, a);
            }
        }
        List<IdentityFinding> findings = d.identityCheck().findings();
        for (int i = 0; i < findings.size(); i++) {
            IdentityFinding f = findings.get(i);
            exec("INSERT INTO identity_finding (snapshot_id, ordinal, code, type, detail) VALUES (?, ?, ?, ?, ?)",
                    id, i, f.code().name(), f.type().name(), f.detail());
        }
        if (sp != null) {
            for (PtfGroupObservation g : sp.ptfGroups()) {
                exec("INSERT INTO ptf_group (snapshot_id, group_id, level_raw, status_raw) VALUES (?, ?, ?, ?)",
                        id, g.groupId(), g.levelRaw(), g.statusRaw());
            }
            for (String ev : sp.evidenceIds()) {
                exec("INSERT INTO system_profile_evidence (snapshot_id, evidence_id) VALUES (?, ?)", id, ev);
            }
        }
        for (Capability cap : d.capabilities()) {
            exec("INSERT INTO capability (snapshot_id, name, state, policy_rule, detail) VALUES (?, ?, ?, NULL, ?)",
                    id, cap.name(), cap.state().name(), cap.detail());
            for (String ev : cap.evidenceIds()) {
                exec("INSERT INTO capability_evidence (snapshot_id, name, evidence_id) VALUES (?, ?, ?)", id, cap.name(), ev);
            }
            for (String a : cap.assumptionIds()) {
                exec("INSERT INTO capability_assumption (snapshot_id, name, assumption_id) VALUES (?, ?, ?)", id, cap.name(), a);
            }
        }
        List<CoverageRecord> cov = d.coverage();
        for (int i = 0; i < cov.size(); i++) {
            CoverageRecord cr = cov.get(i);
            exec("INSERT INTO coverage_record (snapshot_id, ordinal, scope_kind, scope_library, capability, state, basis, "
                            + "step_ordinal, row_count, reason, object_type_selection) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    id, i, cr.scope().kind().name(), cr.scope().library(), cr.capability().name(), cr.state().name(),
                    cr.basis().name(), cr.stepOrdinal(), cr.rowCount(), cr.reason(), selection(cr.objectTypes()));
            if (cr.objectTypes() != null) {
                for (String t : cr.objectTypes().types()) {
                    exec("INSERT INTO coverage_object_type (snapshot_id, coverage_ordinal, object_type) VALUES (?, ?, ?)",
                            id, i, t);
                }
            }
            for (CoverageScope child : cr.childScopes()) {
                exec("INSERT INTO coverage_child (snapshot_id, coverage_ordinal, child_scope_kind, child_library) VALUES (?, ?, ?, ?)",
                        id, i, child.kind().name(), child.library() == null ? "" : child.library());
            }
        }
        for (ObjectObservation o : d.observations()) {
            ObjectKey k = o.key();
            String created = o.incarnation() instanceof ObjectIncarnation.Known kn ? kn.observedCreationRaw() : null;
            exec("INSERT INTO object_observation (snapshot_id, step_ordinal, row_index, system_id, namespace, library, name, "
                            + "object_type, incarnation_kind, created_raw, incarnation_id, evidence_id, creation_attribute) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    id, o.stepOrdinal(), o.rowIndex(), k.systemId().value(), k.namespace(), k.library(), k.name(), k.type(),
                    created == null ? "UNKNOWN" : "KNOWN", created, o.incarnation().incarnationId(), o.evidenceId(),
                    o.creationAttribute());
            for (Map.Entry<String, ObservedValue> a : o.attributes().entrySet()) {
                exec("INSERT INTO object_attribute (snapshot_id, step_ordinal, row_index, column_name, value_kind, raw_value) "
                                + "VALUES (?, ?, ?, ?, ?, ?)",
                        id, o.stepOrdinal(), o.rowIndex(), a.getKey(), a.getValue().kind().name(), a.getValue().raw());
            }
        }
        for (Diagnostic dg : d.diagnostics()) {
            exec("INSERT INTO diagnostic (snapshot_id, diagnostic_id, severity, code_kind, code, message, step_ordinal, "
                            + "evidence_id, rule) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    id, dg.id(), dg.severity().name(), dg.codeKind() == null ? null : dg.codeKind().name(), dg.code(),
                    dg.messageLiteral(), dg.stepOrdinal(), dg.evidenceId(), dg.rule());
        }
        if (d.interruption() != null) {
            insertInterruption(id, d.interruption());
        }
        exec("UPDATE snapshot SET state = 'FINALIZED' WHERE snapshot_id = ?", id);
    }

    /**
     * Interrupción da execución (só I1-B3). Insírese despois dos artefactos e dos supostos, que referencia; os bytes
     * van en {@code raw_artifact} como os de calquera paso (C5C-13). {@code artifact_hash} nulo significa que non hai
     * artefacto, distinto dun artefacto de 0 bytes.
     */
    private void insertInterruption(String id, RunInterruption i) throws SQLException {
        exec("INSERT INTO run_interruption (snapshot_id, after_ordinal, operation, capability, scope_kind, scope_library, "
                        + "object_type_selection, cause, abstention_reason, classification_rule, delivery_report, sent_text, "
                        + "attempted_text, detail, artifact_hash) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                id, i.afterOrdinal(), i.operation(), i.capability().name(), i.scope().kind().name(), i.scope().library(),
                selection(i.objectTypes()), i.cause().name(), i.abstentionReason(), i.classificationRule(),
                i.deliveryReport().name(), i.sentText(), i.attemptedText(), i.detail(),
                i.artifactHash() == null ? null : i.artifactHash().toString());
        for (Map.Entry<String, String> e : i.parameters().entrySet()) {
            exec("INSERT INTO interruption_parameter (snapshot_id, key, value) VALUES (?, ?, ?)", id, e.getKey(), e.getValue());
        }
        for (String a : i.assumptionIds()) {
            exec("INSERT INTO interruption_assumption (snapshot_id, assumption_id) VALUES (?, ?)", id, a);
        }
        if (i.objectTypes() != null) {
            for (String t : i.objectTypes().types()) {
                exec("INSERT INTO interruption_object_type (snapshot_id, object_type) VALUES (?, ?)", id, t);
            }
        }
    }

    private static String selection(ObjectTypeSelection t) {
        return t == null ? null : t.all() ? "ALL" : "LIST";
    }

    /**
     * @param b3 o snapshot é I1-B3: os pasos executados levan a entrega declarada. Nun I1-B2 a entrega queda nula
     *        (todos os seus pasos son SENT e o modelo non a garda), igual que nas filas históricas.
     */
    private void insertStep(String id, ExtractionStep st, boolean b3) throws SQLException {
        String reason = null;
        String policy = null;
        String detail = null;
        String channel = null;
        String sent = null;
        String delivery = null;
        String attempted = null;
        String outcome = null;
        String rule = null;
        String sqlState = null;
        Long sqlCode = null;
        Long rows = null;
        String started = null;
        Long duration = null;
        String artifact = null;
        String kind;
        if (st.execution() instanceof StepExecution.NotAttempted na) {
            kind = "NOT_ATTEMPTED";
            reason = na.reason().name();
            policy = na.policyRule() == null ? null : na.policyRule().id();
            detail = na.detail();
        } else {
            StepExecution.Executed ex = st.executedOrThrow();
            kind = "EXECUTED";
            channel = ex.channel();
            sent = ex.sentText();
            if (b3) {
                delivery = ex.deliveryReport().name();
                attempted = ex.attemptedText();
            }
            outcome = ex.outcome().name();
            rule = ex.classificationRule();
            sqlState = ex.sqlState();
            sqlCode = ex.sqlCode();
            rows = ex.rowCount();
            started = ex.startedAt().toString();
            duration = ex.durationMillis();
            artifact = ex.artifactHash().toString();
        }
        exec("INSERT INTO extraction_step (snapshot_id, ordinal, operation, capability, scope_kind, scope_library, "
                        + "execution_kind, not_attempted_reason, policy_rule, detail, channel, sent_text, outcome, "
                        + "classification_rule, sql_state, sql_code, row_count, started_at, duration_ms, artifact_hash, "
                        + "object_type_selection, delivery_report, attempted_text) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                id, st.ordinal(), st.operation(), st.capability().name(), st.scope().kind().name(), st.scope().library(),
                kind, reason, policy, detail, channel, sent, outcome, rule, sqlState, sqlCode, rows, started, duration,
                artifact, selection(st.objectTypes()), delivery, attempted);
        if (st.objectTypes() != null) {
            for (String t : st.objectTypes().types()) {
                exec("INSERT INTO step_object_type (snapshot_id, step_ordinal, object_type) VALUES (?, ?, ?)",
                        id, st.ordinal(), t);
            }
        }
        for (Map.Entry<String, String> e : st.parameters().entrySet()) {
            exec("INSERT INTO step_parameter (snapshot_id, step_ordinal, key, value) VALUES (?, ?, ?, ?)",
                    id, st.ordinal(), e.getKey(), e.getValue());
        }
        for (String a : st.assumptionIds()) {
            exec("INSERT INTO step_assumption (snapshot_id, step_ordinal, assumption_id) VALUES (?, ?, ?)", id, st.ordinal(), a);
        }
        if (st.execution() instanceof StepExecution.Executed ex) {
            for (int i = 0; i < ex.warnings().size(); i++) {
                StepWarning w = ex.warnings().get(i);
                exec("INSERT INTO step_warning (snapshot_id, step_ordinal, ordinal, code_kind, code, message, "
                                + "authorization_related, classification_rule) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                        id, st.ordinal(), i, w.codeKind().name(), w.code(), w.messageLiteral(),
                        w.authorizationRelated() ? 1 : 0, w.classificationRule());
            }
        }
    }

    // ---------------------------------------------------------------- consulta

    public boolean exists(String snapshotId) {
        return !rows("SELECT snapshot_id FROM snapshot WHERE snapshot_id = ?", snapshotId).isEmpty();
    }

    /** Snapshots finalizados, de calquera modelo de contido (o resumo indica o modelo). */
    public List<SnapshotSummary> list() {
        List<SnapshotSummary> out = new ArrayList<>();
        for (Map<String, Object> m : rows("SELECT s.snapshot_id, r.run_id, r.system_id, r.profile_id, s.data_origin, "
                + "s.content_model, r.state AS run_state, s.identity_status, r.started_at, s.content_hash, s.manifest_hash "
                + "FROM snapshot s JOIN extraction_run r ON r.snapshot_id = s.snapshot_id "
                + "WHERE s.state = 'FINALIZED' ORDER BY r.started_at, s.snapshot_id")) {
            out.add(new SnapshotSummary(str(m, "snapshot_id"), str(m, "run_id"), str(m, "system_id"),
                    str(m, "profile_id"), DataOrigin.valueOf(str(m, "data_origin")), str(m, "content_model"),
                    str(m, "run_state"), str(m, "identity_status"), str(m, "started_at"), str(m, "content_hash"),
                    str(m, "manifest_hash")));
        }
        return out;
    }

    /**
     * Carga e verifica un snapshot finalizado. O estado compróbase <b>antes</b> de reconstruír o contido (C1-D2):
     * un snapshot non finalizado rexéitase co motivo B5.4, non cun erro secundario da reconstrución.
     * Despois, para os finalizados, aplícanse todas as comprobacións de sempre (modelo, invariantes e hashes).
     */
    public Snapshot load(String snapshotId) {
        List<Map<String, Object>> head = rows("SELECT state FROM snapshot WHERE snapshot_id = ?", snapshotId);
        if (head.isEmpty()) {
            throw new PersistenceException("NOT_FOUND", "snapshot inexistente: " + snapshotId);
        }
        String state = str(head.get(0), "state");
        if (!"FINALIZED".equals(state)) {
            throw new PersistenceException("B5.4", "o snapshot " + snapshotId + " non está finalizado (estado " + state
                    + "): non se carga como snapshot válido");
        }
        StoredSnapshot s = loadStored(snapshotId);
        return new Snapshot(s.data(), s.storedContentHash(), s.storedManifestJson(), s.storedManifestHash());
    }

    /** Modelo de contido co que se gardou un snapshot, ou baleiro se non existe. */
    public java.util.Optional<String> contentModel(String snapshotId) {
        List<Map<String, Object>> r = rows("SELECT content_model FROM snapshot WHERE snapshot_id = ?", snapshotId);
        return r.isEmpty() ? java.util.Optional.empty() : java.util.Optional.of(str(r.get(0), "content_model"));
    }

    /** Reconstrúe o contido e devolve os hashes gardados sen comparalos (para o informe de integridade). */
    public StoredSnapshot loadStored(String snapshotId) {
        List<Map<String, Object>> head = rows("SELECT * FROM snapshot WHERE snapshot_id = ?", snapshotId);
        if (head.isEmpty()) {
            throw new PersistenceException("NOT_FOUND", "snapshot inexistente: " + snapshotId);
        }
        Map<String, Object> sn = head.get(0);
        ContentModel model = loadableModel(snapshotId, str(sn, "content_model"));
        List<String> incoherent = modelCoherence(snapshotId, model);
        if (!incoherent.isEmpty()) {
            throw new PersistenceException("B5.4-INTEGRITY", "as filas do snapshot " + snapshotId
                    + " non corresponden ao modelo gardado " + model.id() + "; non se reinterpretan: " + incoherent);
        }
        boolean b3 = model == ContentModel.I1_B3;
        String id = snapshotId;

        Map<String, Object> rr = one("SELECT * FROM extraction_run WHERE snapshot_id = ?", id);
        List<ProviderDescriptor> providers = new ArrayList<>();
        for (Map<String, Object> m : rows("SELECT * FROM run_provider WHERE snapshot_id = ? ORDER BY provider_id", id)) {
            providers.add(new ProviderDescriptor(str(m, "provider_id"), str(m, "version"), str(m, "kind"), str(m, "footprint")));
        }
        SystemId systemId = new SystemId(str(rr, "system_id"));
        ExtractionRun run = new ExtractionRun(str(rr, "run_id"), systemId, str(rr, "profile_id"),
                ProfileMode.valueOf(str(rr, "mode")), DataOrigin.valueOf(str(rr, "data_origin")), str(rr, "tool_version"),
                providers, Instant.parse(str(rr, "started_at")), Instant.parse(str(rr, "ended_at")),
                RunState.valueOf(str(rr, "state")));

        List<RawArtifact> artifacts = new ArrayList<>();
        for (Map<String, Object> m : rows("SELECT * FROM raw_artifact WHERE snapshot_id = ? ORDER BY hash", id)) {
            artifacts.add(new RawArtifact(HashValue.parse(str(m, "hash")), str(m, "media_type"), bytes(m, "bytes")));
        }

        Map<String, List<String>> columns = new HashMap<>();
        for (Map<String, Object> m : rows("SELECT * FROM evidence_column WHERE snapshot_id = ? ORDER BY evidence_id, ordinal", id)) {
            columns.computeIfAbsent(str(m, "evidence_id"), k -> new ArrayList<>()).add(str(m, "column_name"));
        }
        Map<String, List<String>> sources = new HashMap<>();
        for (Map<String, Object> m : rows("SELECT * FROM evidence_source WHERE snapshot_id = ?", id)) {
            sources.computeIfAbsent(str(m, "evidence_id"), k -> new ArrayList<>()).add(str(m, "source_evidence_id"));
        }
        List<Evidence> evidence = new ArrayList<>();
        for (Map<String, Object> m : rows("SELECT * FROM evidence WHERE snapshot_id = ? ORDER BY evidence_id", id)) {
            String eid = str(m, "evidence_id");
            String hash = str(m, "artifact_hash");
            String declaredAt = str(m, "declared_at");
            evidence.add(new Evidence(eid, new SystemId(str(m, "system_id")), EvidenceKind.valueOf(str(m, "kind")),
                    Preservation.valueOf(str(m, "preservation")), hash == null ? null : HashValue.parse(hash),
                    new EvidenceLocator(integer(m, "locator_step"), integer(m, "locator_row"),
                            columns.getOrDefault(eid, List.of())),
                    new ProducedBy(str(m, "produced_by_process"), str(m, "produced_by_rule"), str(m, "produced_by_version")),
                    sources.getOrDefault(eid, List.of()), str(m, "declaration_text"), str(m, "declared_by"),
                    declaredAt == null ? null : Instant.parse(declaredAt)));
        }

        Map<String, Object> pr = one("SELECT * FROM profile WHERE snapshot_id = ?", id);
        List<ExpectedIdentifier> expected = new ArrayList<>();
        for (Map<String, Object> m : rows("SELECT * FROM expected_identifier WHERE snapshot_id = ? ORDER BY ordinal", id)) {
            expected.add(new ExpectedIdentifier(IdentifierType.valueOf(str(m, "type")),
                    IdentifierRole.valueOf(str(m, "role")), str(m, "value")));
        }
        List<String> allowed = rows("SELECT library FROM profile_allowed_library WHERE snapshot_id = ? ORDER BY library", id)
                .stream().map(m -> str(m, "library")).toList();
        ConnectionProfile profile = new ConnectionProfile(str(pr, "profile_id"), new SystemId(str(pr, "system_id")),
                new ExpectedIdentity(new SystemId(str(pr, "system_id")), expected, str(pr, "declaration_evidence_id")),
                ProfileMode.valueOf(str(pr, "mode")), allowed, str(pr, "provider_id"));

        Map<Integer, List<String>> idAssumptions = new HashMap<>();
        for (Map<String, Object> m : rows("SELECT * FROM observed_identifier_assumption WHERE snapshot_id = ?", id)) {
            idAssumptions.computeIfAbsent(integer(m, "identifier_ordinal"), k -> new ArrayList<>()).add(str(m, "assumption_id"));
        }
        List<ObservedIdentifier> observed = new ArrayList<>();
        for (Map<String, Object> m : rows("SELECT * FROM observed_identifier WHERE snapshot_id = ? ORDER BY ordinal", id)) {
            observed.add(new ObservedIdentifier(IdentifierType.valueOf(str(m, "type")),
                    IdentifierAvailability.valueOf(str(m, "availability")), str(m, "value"), str(m, "channel"),
                    str(m, "source"), str(m, "evidence_id"), idAssumptions.getOrDefault(integer(m, "ordinal"), List.of())));
        }
        List<IdentityFinding> findings = new ArrayList<>();
        for (Map<String, Object> m : rows("SELECT * FROM identity_finding WHERE snapshot_id = ? ORDER BY ordinal", id)) {
            findings.add(new IdentityFinding(IdentityFinding.Code.valueOf(str(m, "code")),
                    IdentifierType.valueOf(str(m, "type")), str(m, "detail")));
        }
        IdentityCheckResult check = new IdentityCheckResult(IdentityCheckStatus.valueOf(str(sn, "identity_status")), findings);

        SystemProfile systemProfile = null;
        if (integer(sn, "has_system_profile") == 1) {
            List<PtfGroupObservation> groups = new ArrayList<>();
            for (Map<String, Object> m : rows("SELECT * FROM ptf_group WHERE snapshot_id = ? ORDER BY group_id", id)) {
                groups.add(new PtfGroupObservation(str(m, "group_id"), str(m, "level_raw"), str(m, "status_raw")));
            }
            List<String> spEv = rows("SELECT evidence_id FROM system_profile_evidence WHERE snapshot_id = ? ORDER BY evidence_id", id)
                    .stream().map(m -> str(m, "evidence_id")).toList();
            systemProfile = new SystemProfile(str(sn, "release_raw"), groups, str(sn, "job_ccsid_raw"), spEv);
        }

        Map<String, List<String>> capEv = new HashMap<>();
        for (Map<String, Object> m : rows("SELECT * FROM capability_evidence WHERE snapshot_id = ?", id)) {
            capEv.computeIfAbsent(str(m, "name"), k -> new ArrayList<>()).add(str(m, "evidence_id"));
        }
        Map<String, List<String>> capAs = new HashMap<>();
        for (Map<String, Object> m : rows("SELECT * FROM capability_assumption WHERE snapshot_id = ?", id)) {
            capAs.computeIfAbsent(str(m, "name"), k -> new ArrayList<>()).add(str(m, "assumption_id"));
        }
        List<Capability> capabilities = new ArrayList<>();
        for (Map<String, Object> m : rows("SELECT * FROM capability WHERE snapshot_id = ? ORDER BY name", id)) {
            if (str(m, "policy_rule") != null) {
                throw new PersistenceException("PD-9", "capacidade con regra de política: " + str(m, "name"));
            }
            capabilities.add(new Capability(str(m, "name"), CapabilityState.valueOf(str(m, "state")), str(m, "detail"),
                    capEv.getOrDefault(str(m, "name"), List.of()), capAs.getOrDefault(str(m, "name"), List.of())));
        }

        List<Assumption> assumptions = new ArrayList<>();
        for (Map<String, Object> m : rows("SELECT * FROM assumption WHERE snapshot_id = ? ORDER BY assumption_id", id)) {
            assumptions.add(new Assumption(str(m, "assumption_id"), str(m, "statement")));
        }

        List<ExtractionStep> steps = loadSteps(id, b3);

        Map<Integer, List<CoverageScope>> children = new HashMap<>();
        for (Map<String, Object> m : rows("SELECT * FROM coverage_child WHERE snapshot_id = ?", id)) {
            String lib = str(m, "child_library");
            children.computeIfAbsent(integer(m, "coverage_ordinal"), k -> new ArrayList<>())
                    .add(new CoverageScope(ScopeKind.valueOf(str(m, "child_scope_kind")), lib.isEmpty() ? null : lib));
        }
        Map<Integer, List<String>> covTypes = new HashMap<>();
        for (Map<String, Object> m : rows("SELECT * FROM coverage_object_type WHERE snapshot_id = ?", id)) {
            covTypes.computeIfAbsent(integer(m, "coverage_ordinal"), k -> new ArrayList<>()).add(str(m, "object_type"));
        }
        List<CoverageRecord> coverage = new ArrayList<>();
        for (Map<String, Object> m : rows("SELECT * FROM coverage_record WHERE snapshot_id = ? ORDER BY ordinal", id)) {
            int ordinal = integer(m, "ordinal");
            coverage.add(new CoverageRecord(
                    new CoverageScope(ScopeKind.valueOf(str(m, "scope_kind")), str(m, "scope_library")),
                    ExtractionCapability.valueOf(str(m, "capability")),
                    selection(str(m, "object_type_selection"), covTypes.getOrDefault(ordinal, List.of())),
                    CoverageState.valueOf(str(m, "state")), CoverageBasis.valueOf(str(m, "basis")),
                    integer(m, "step_ordinal"), lng(m, "row_count"), children.getOrDefault(ordinal, List.of()),
                    str(m, "reason")));
        }

        Map<String, TreeMap<String, ObservedValue>> attrs = new HashMap<>();
        for (Map<String, Object> m : rows("SELECT * FROM object_attribute WHERE snapshot_id = ?", id)) {
            attrs.computeIfAbsent(integer(m, "step_ordinal") + ":" + integer(m, "row_index"), k -> new TreeMap<>())
                    .put(str(m, "column_name"),
                            new ObservedValue(ObservedValue.Kind.valueOf(str(m, "value_kind")), str(m, "raw_value")));
        }
        List<ObjectObservation> observations = new ArrayList<>();
        for (Map<String, Object> m : rows("SELECT * FROM object_observation WHERE snapshot_id = ? ORDER BY step_ordinal, row_index", id)) {
            int step = integer(m, "step_ordinal");
            int row = integer(m, "row_index");
            ObjectKey key = new ObjectKey(new SystemId(str(m, "system_id")), str(m, "namespace"), str(m, "library"),
                    str(m, "name"), str(m, "object_type"));
            ObjectIncarnation inc = "KNOWN".equals(str(m, "incarnation_kind"))
                    ? new ObjectIncarnation.Known(key, str(m, "created_raw"))
                    : new ObjectIncarnation.Unknown(key, step, row);
            if (!inc.incarnationId().equals(str(m, "incarnation_id"))) {
                throw new PersistenceException("B5.4-INTEGRITY", "o identificador de encarnación gardado non corresponde: "
                        + step + ":" + row);
            }
            observations.add(new ObjectObservation(step, row, key, inc,
                    attrs.getOrDefault(step + ":" + row, new TreeMap<>()), str(m, "creation_attribute"),
                    str(m, "evidence_id")));
        }

        List<Diagnostic> diagnostics = new ArrayList<>();
        for (Map<String, Object> m : rows("SELECT * FROM diagnostic WHERE snapshot_id = ? ORDER BY diagnostic_id", id)) {
            String ck = str(m, "code_kind");
            diagnostics.add(new Diagnostic(str(m, "diagnostic_id"), DiagnosticSeverity.valueOf(str(m, "severity")),
                    ck == null ? null : CodeKind.valueOf(ck), str(m, "code"), str(m, "message"), integer(m, "step_ordinal"),
                    str(m, "evidence_id"), str(m, "rule")));
        }

        // Cada modelo co seu propio construtor: un I1-B2 nunca se reconstrúe como I1-B3 nin ao revés.
        SnapshotData data = b3
                ? new SnapshotData(id, run, profile, new ObservedSystemIdentity(observed), check, systemProfile,
                        capabilities, steps, artifacts, evidence, coverage, observations, diagnostics, assumptions,
                        ContentModel.I1_B3, loadInterruption(id))
                : new SnapshotData(id, run, profile, new ObservedSystemIdentity(observed), check, systemProfile,
                        capabilities, steps, artifacts, evidence, coverage, observations, diagnostics, assumptions);
        return new StoredSnapshot(data, HashValue.parse(str(sn, "content_hash")), str(sn, "manifest_json"),
                HashValue.parse(str(sn, "manifest_hash")), str(sn, "state"));
    }

    /** O modelo gardado, se este código o carga; se non, {@code MODEL} sen reinterpretar os datos. */
    private static ContentModel loadableModel(String snapshotId, String stored) {
        ContentModel model = ContentModel.fromId(stored).filter(LOADABLE_MODELS::contains).orElse(null);
        if (model == null) {
            throw new PersistenceException("MODEL", "o snapshot " + snapshotId + " gardouse co modelo de contido "
                    + stored + "; este código só carga " + loadableIds()
                    + ". Os datos consérvanse intactos, pero non se reinterpretan.");
        }
        return model;
    }

    static java.util.SortedSet<String> loadableIds() {
        java.util.TreeSet<String> ids = new java.util.TreeSet<>();
        LOADABLE_MODELS.forEach(m -> ids.add(m.id()));
        return ids;
    }

    /**
     * Coherencia estrutural entre o modelo gardado e as filas do snapshot (C5c), antes de reconstruír nada:
     * <ul>
     *   <li>I1-B2: ningún paso con {@code delivery_report} ou {@code attempted_text} e ningunha fila de interrupción;</li>
     *   <li>I1-B3: todo paso executado ten {@code delivery_report}.</li>
     *   <li>C5d-0: ningún paso I1-B2 co motivo {@code PREREQUISITE_NOT_ESTABLISHED}; en calquera modelo, ese motivo só
     *       nun paso {@code OBJECT_INVENTORY} de ámbito {@code LIBRARY} (R-3).</li>
     * </ul>
     * Devolve as diferenzas atopadas (baleiro se é coherente). Úsano {@link #load} e {@code IntegrityChecker}.
     */
    List<String> modelCoherence(String snapshotId, ContentModel model) {
        List<String> problems = new ArrayList<>();
        String prerequisite = "'" + NotAttemptedReason.PREREQUISITE_NOT_ESTABLISHED.name() + "'";
        long outOfScope = count("SELECT count(*) AS n FROM extraction_step WHERE snapshot_id = ? "
                + "AND not_attempted_reason = " + prerequisite
                + " AND (capability IS NOT 'OBJECT_INVENTORY' OR scope_kind IS NOT 'LIBRARY')", snapshotId);
        if (outOfScope > 0) {
            problems.add(outOfScope + " paso(s) PREREQUISITE_NOT_ESTABLISHED fóra dun inventario de obxectos de ámbito"
                    + " biblioteca");
        }
        if (model == ContentModel.I1_B2) {
            long withDelivery = count("SELECT count(*) AS n FROM extraction_step WHERE snapshot_id = ? "
                    + "AND (delivery_report IS NOT NULL OR attempted_text IS NOT NULL)", snapshotId);
            if (withDelivery > 0) {
                problems.add(withDelivery + " paso(s) con entrega declarada nun snapshot I1-B2");
            }
            long prerequisiteSteps = count("SELECT count(*) AS n FROM extraction_step WHERE snapshot_id = ? "
                    + "AND not_attempted_reason = " + prerequisite, snapshotId);
            if (prerequisiteSteps > 0) {
                problems.add(prerequisiteSteps + " paso(s) PREREQUISITE_NOT_ESTABLISHED nun snapshot I1-B2");
            }
            for (String table : List.of("run_interruption", "interruption_parameter", "interruption_assumption",
                    "interruption_object_type")) {
                long n = count("SELECT count(*) AS n FROM " + table + " WHERE snapshot_id = ?", snapshotId);
                if (n > 0) {
                    problems.add(n + " fila(s) de " + table + " nun snapshot I1-B2");
                }
            }
        } else {
            long withoutDelivery = count("SELECT count(*) AS n FROM extraction_step WHERE snapshot_id = ? "
                    + "AND execution_kind = 'EXECUTED' AND delivery_report IS NULL", snapshotId);
            if (withoutDelivery > 0) {
                problems.add(withoutDelivery + " paso(s) executado(s) sen entrega declarada nun snapshot I1-B3");
            }
        }
        return problems;
    }

    private long count(String sql, Object... args) {
        return lng(one(sql, args), "n");
    }

    /** Interrupción dun snapshot I1-B3, ou nula se non a houbo. */
    private RunInterruption loadInterruption(String id) {
        List<Map<String, Object>> r = rows("SELECT * FROM run_interruption WHERE snapshot_id = ?", id);
        if (r.isEmpty()) {
            return null;
        }
        Map<String, Object> m = r.get(0);
        TreeMap<String, String> params = new TreeMap<>();
        for (Map<String, Object> p : rows("SELECT key, value FROM interruption_parameter WHERE snapshot_id = ?", id)) {
            params.put(str(p, "key"), str(p, "value"));
        }
        List<String> assumptions = rows("SELECT assumption_id FROM interruption_assumption WHERE snapshot_id = ? "
                + "ORDER BY assumption_id", id).stream().map(a -> str(a, "assumption_id")).toList();
        List<String> types = rows("SELECT object_type FROM interruption_object_type WHERE snapshot_id = ? "
                + "ORDER BY object_type", id).stream().map(t -> str(t, "object_type")).toList();
        String artifact = str(m, "artifact_hash");
        return new RunInterruption(integer(m, "after_ordinal"), str(m, "operation"),
                ExtractionCapability.valueOf(str(m, "capability")),
                new CoverageScope(ScopeKind.valueOf(str(m, "scope_kind")), str(m, "scope_library")),
                selection(str(m, "object_type_selection"), types), params, assumptions,
                InterruptionCause.valueOf(str(m, "cause")), str(m, "abstention_reason"), str(m, "classification_rule"),
                DeliveryReport.valueOf(str(m, "delivery_report")), str(m, "sent_text"), str(m, "attempted_text"),
                str(m, "detail"), artifact == null ? null : HashValue.parse(artifact));
    }

    private static ObjectTypeSelection selection(String kind, List<String> types) {
        if (kind == null) {
            return null;
        }
        return "ALL".equals(kind) ? ObjectTypeSelection.allTypes() : new ObjectTypeSelection(false, types);
    }

    /** @param b3 snapshot I1-B3: os pasos executados reconstrúense coa entrega declarada gardada. */
    private List<ExtractionStep> loadSteps(String id, boolean b3) {
        Map<Integer, TreeMap<String, String>> params = new HashMap<>();
        for (Map<String, Object> m : rows("SELECT * FROM step_parameter WHERE snapshot_id = ?", id)) {
            params.computeIfAbsent(integer(m, "step_ordinal"), k -> new TreeMap<>()).put(str(m, "key"), str(m, "value"));
        }
        Map<Integer, List<String>> assumptions = new HashMap<>();
        for (Map<String, Object> m : rows("SELECT * FROM step_assumption WHERE snapshot_id = ?", id)) {
            assumptions.computeIfAbsent(integer(m, "step_ordinal"), k -> new ArrayList<>()).add(str(m, "assumption_id"));
        }
        Map<Integer, List<String>> types = new HashMap<>();
        for (Map<String, Object> m : rows("SELECT * FROM step_object_type WHERE snapshot_id = ?", id)) {
            types.computeIfAbsent(integer(m, "step_ordinal"), k -> new ArrayList<>()).add(str(m, "object_type"));
        }
        Map<Integer, List<StepWarning>> warnings = new HashMap<>();
        for (Map<String, Object> m : rows("SELECT * FROM step_warning WHERE snapshot_id = ? ORDER BY step_ordinal, ordinal", id)) {
            warnings.computeIfAbsent(integer(m, "step_ordinal"), k -> new ArrayList<>()).add(new StepWarning(
                    CodeKind.valueOf(str(m, "code_kind")), str(m, "code"), str(m, "message"),
                    integer(m, "authorization_related") == 1, str(m, "classification_rule")));
        }
        List<ExtractionStep> steps = new ArrayList<>();
        for (Map<String, Object> m : rows("SELECT * FROM extraction_step WHERE snapshot_id = ? ORDER BY ordinal", id)) {
            int ordinal = integer(m, "ordinal");
            StepExecution execution;
            if ("NOT_ATTEMPTED".equals(str(m, "execution_kind"))) {
                String policy = str(m, "policy_rule");
                execution = new StepExecution.NotAttempted(NotAttemptedReason.valueOf(str(m, "not_attempted_reason")),
                        policy == null ? null : PolicyRule.fromId(policy), str(m, "detail"));
            } else if (b3) {
                execution = new StepExecution.Executed(str(m, "channel"),
                        DeliveryReport.valueOf(str(m, "delivery_report")), str(m, "sent_text"), str(m, "attempted_text"),
                        StepOutcome.valueOf(str(m, "outcome")), str(m, "classification_rule"), str(m, "sql_state"),
                        lng(m, "sql_code"), lng(m, "row_count"), warnings.getOrDefault(ordinal, List.of()),
                        Instant.parse(str(m, "started_at")), lng(m, "duration_ms"),
                        HashValue.parse(str(m, "artifact_hash")));
            } else {
                // I1-B2: construtor do modelo conxelado (paso SENT).
                execution = new StepExecution.Executed(str(m, "channel"), str(m, "sent_text"),
                        StepOutcome.valueOf(str(m, "outcome")), str(m, "classification_rule"), str(m, "sql_state"),
                        lng(m, "sql_code"), lng(m, "row_count"), warnings.getOrDefault(ordinal, List.of()),
                        Instant.parse(str(m, "started_at")), lng(m, "duration_ms"),
                        HashValue.parse(str(m, "artifact_hash")));
            }
            steps.add(new ExtractionStep(ordinal, str(m, "operation"), ExtractionCapability.valueOf(str(m, "capability")),
                    new CoverageScope(ScopeKind.valueOf(str(m, "scope_kind")), str(m, "scope_library")),
                    selection(str(m, "object_type_selection"), types.getOrDefault(ordinal, List.of())),
                    params.getOrDefault(ordinal, new TreeMap<>()), assumptions.getOrDefault(ordinal, List.of()), execution));
        }
        return steps;
    }

    // ---------------------------------------------------------------- utilidades JDBC

    private void exec(String sql, Object... args) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, args);
            ps.executeUpdate();
        }
    }

    List<Map<String, Object>> rows(String sql, Object... args) {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, args);
            try (ResultSet rs = ps.executeQuery()) {
                List<Map<String, Object>> out = new ArrayList<>();
                int n = rs.getMetaData().getColumnCount();
                while (rs.next()) {
                    Map<String, Object> m = new HashMap<>();
                    for (int i = 1; i <= n; i++) {
                        m.put(rs.getMetaData().getColumnLabel(i), rs.getObject(i));
                    }
                    out.add(m);
                }
                return out;
            }
        } catch (SQLException e) {
            throw new PersistenceException("SQLITE", "erro na consulta: " + e.getMessage(), e);
        }
    }

    private Map<String, Object> one(String sql, Object... args) {
        List<Map<String, Object>> r = rows(sql, args);
        if (r.size() != 1) {
            throw new PersistenceException("B5.4-INTEGRITY", "esperábase exactamente unha fila: " + sql);
        }
        return r.get(0);
    }

    private static void bind(PreparedStatement ps, Object... args) throws SQLException {
        for (int i = 0; i < args.length; i++) {
            Object a = args[i];
            if (a == null) {
                ps.setNull(i + 1, Types.NULL);
            } else if (a instanceof String s) {
                ps.setString(i + 1, s);
            } else if (a instanceof Integer n) {
                ps.setInt(i + 1, n);
            } else if (a instanceof Long n) {
                ps.setLong(i + 1, n);
            } else if (a instanceof byte[] b) {
                ps.setBytes(i + 1, b);
            } else {
                throw new IllegalArgumentException("tipo non soportado: " + a.getClass());
            }
        }
    }

    /** sqlite-jdbc pode devolver un BLOB baleiro como nulo; un artefacto de 0 bytes é válido (E4). */
    static byte[] bytes(Map<String, Object> m, String col) {
        Object v = m.get(col);
        return v == null ? new byte[0] : (byte[]) v;
    }

    static String str(Map<String, Object> m, String col) {
        Object v = m.get(col);
        return v == null ? null : v.toString();
    }

    static Integer integer(Map<String, Object> m, String col) {
        Object v = m.get(col);
        return v == null ? null : ((Number) v).intValue();
    }

    static Long lng(Map<String, Object> m, String col) {
        Object v = m.get(col);
        return v == null ? null : ((Number) v).longValue();
    }
}
