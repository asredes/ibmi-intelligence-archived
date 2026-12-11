package ibmi.intelligence.persistence.sqlite;

import ibmi.intelligence.domain.common.InvariantViolationException;
import ibmi.intelligence.domain.hash.HashValue;
import ibmi.intelligence.domain.hash.Sha256;
import ibmi.intelligence.domain.snapshot.ContentModel;
import ibmi.intelligence.domain.snapshot.SnapshotCanonicalForm;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Verificación de integridade dun snapshot gardado. Comprobacións, en orde:
 * <ol>
 *   <li>{@code SQLITE_INTEGRITY}: {@code PRAGMA integrity_check} e {@code PRAGMA foreign_key_check}.</li>
 *   <li>{@code MIGRATIONS}: as migracións rexistradas coinciden co código.</li>
 *   <li>{@code STATE}: o snapshot existe e está FINALIZED.</li>
 *   <li>{@code ARTIFACT_HASH}: SHA-256 e tamaño de cada BLOB recalculados directamente sobre os bytes gardados.</li>
 *   <li>{@code ARTIFACT_REFERENCE}: os pasos, as evidencias e a interrupción só referencian artefactos gardados no
 *       mesmo snapshot (C5c).</li>
 *   <li>{@code MODEL_VERSION}: o snapshot pertence a un modelo que este código carga (C5c: I1-B2 ou I1-B3); se non,
 *       infórmase e non se reinterpreta o contido (os bytes xa se verificaron no paso anterior).</li>
 *   <li>{@code MODEL_COHERENCE}: as filas corresponden ao modelo gardado (I1-B2 sen entrega declarada, sen
 *       interrupción e sen o motivo PREREQUISITE_NOT_ESTABLISHED; I1-B3 coa entrega de cada paso executado; ese
 *       motivo só nun inventario de obxectos de ámbito biblioteca). Se non, non se reconstrúe o contido.</li>
 *   <li>{@code CONTENT_INVARIANTS}: o contido reconstruído supera todas as invariantes do dominio.</li>
 *   <li>{@code CONTENT_HASH}, {@code MANIFEST}, {@code MANIFEST_HASH}: os hashes recalculados coinciden cos gardados.</li>
 * </ol>
 */
public final class IntegrityChecker {
    private final SqliteSnapshotRepository repository;

    public IntegrityChecker(SqliteSnapshotRepository repository) {
        this.repository = repository;
    }

    /**
     * Exame da base de datos completa (E15, Etapa C1): informa de todo snapshot persistido que non chegou a
     * FINALIZED co achado {@link DatabaseScanReport#INCOMPLETE_SNAPSHOT}.
     *
     * <ul>
     *   <li>Só le (consultas SELECT): non borra, non repara, non finaliza nin modifica ningún snapshot.</li>
     *   <li>Non carga o contido dos snapshots incompletos nin os trata como finalizados.</li>
     *   <li>O achado só afirma que o snapshot non se finalizou; non afirma que se abandonase.</li>
     *   <li>Os snapshots FINALIZED só se enumeran; a súa verificación detallada é {@link #verify}.</li>
     * </ul>
     */
    public DatabaseScanReport scanDatabase(SqliteDatabase db) {
        List<String> finalized = new ArrayList<>();
        List<String> incomplete = new ArrayList<>();
        List<IntegrityReport.Finding> findings = new ArrayList<>();
        for (Map<String, Object> m : repository.rows(
                "SELECT snapshot_id, state, content_model FROM snapshot ORDER BY snapshot_id")) {
            String id = SqliteSnapshotRepository.str(m, "snapshot_id");
            String state = SqliteSnapshotRepository.str(m, "state");
            if ("FINALIZED".equals(state)) {
                finalized.add(id);
            } else {
                incomplete.add(id);
                findings.add(new IntegrityReport.Finding(DatabaseScanReport.INCOMPLETE_SNAPSHOT,
                        "o snapshot " + id + " está en estado " + state + " (modelo " + SqliteSnapshotRepository.str(m, "content_model")
                                + "): non se finalizou. Non se borra, non se repara nin se trata como finalizado"));
            }
        }
        return new DatabaseScanReport(finalized, incomplete, findings);
    }

    public IntegrityReport verify(SqliteDatabase db, String snapshotId) {
        List<IntegrityReport.Finding> findings = new ArrayList<>();
        List<String> checks = new ArrayList<>();

        checks.add("SQLITE_INTEGRITY");
        List<Map<String, Object>> ic = repository.rows("PRAGMA integrity_check");
        if (ic.size() != 1 || !"ok".equals(String.valueOf(ic.get(0).values().iterator().next()))) {
            findings.add(new IntegrityReport.Finding("SQLITE_INTEGRITY", "PRAGMA integrity_check: " + ic));
        }
        List<Map<String, Object>> fk = repository.rows("PRAGMA foreign_key_check");
        if (!fk.isEmpty()) {
            findings.add(new IntegrityReport.Finding("SQLITE_INTEGRITY", "claves foráneas rotas: " + fk.size()));
        }

        checks.add("MIGRATIONS");
        for (String p : MigrationRunner.verify(db.connection())) {
            findings.add(new IntegrityReport.Finding("MIGRATIONS", p));
        }

        checks.add("STATE");
        List<Map<String, Object>> head = repository.rows("SELECT state FROM snapshot WHERE snapshot_id = ?", snapshotId);
        if (head.isEmpty()) {
            findings.add(new IntegrityReport.Finding("STATE", "snapshot inexistente"));
            return new IntegrityReport(snapshotId, findings, checks);
        }
        if (!"FINALIZED".equals(SqliteSnapshotRepository.str(head.get(0), "state"))) {
            findings.add(new IntegrityReport.Finding("STATE", "o snapshot non está finalizado"));
        }

        checks.add("ARTIFACT_HASH");
        for (Map<String, Object> m : repository.rows(
                "SELECT hash, size, bytes FROM raw_artifact WHERE snapshot_id = ? ORDER BY hash", snapshotId)) {
            byte[] bytes = SqliteSnapshotRepository.bytes(m, "bytes");
            String stored = SqliteSnapshotRepository.str(m, "hash");
            String computed = Sha256.of(bytes).toString();
            if (!computed.equals(stored)) {
                findings.add(new IntegrityReport.Finding("ARTIFACT_HASH",
                        "artefacto " + stored + ": os bytes gardados dan " + computed));
            }
            if (SqliteSnapshotRepository.lng(m, "size") != bytes.length) {
                findings.add(new IntegrityReport.Finding("ARTIFACT_HASH", "artefacto " + stored + ": tamaño distinto"));
            }
        }
        if (!findings.isEmpty() && findings.stream().anyMatch(f -> f.code().equals("ARTIFACT_HASH"))) {
            // Un artefacto alterado non se pode reconstruír como RawArtifact: non se continúa.
            return new IntegrityReport(snapshotId, findings, checks);
        }

        checks.add("ARTIFACT_REFERENCE");
        // Pasos, evidencias e interrupción só referencian artefactos gardados no mesmo snapshot.
        for (Map<String, Object> m : repository.rows(
                "SELECT 'extraction_step' AS source, artifact_hash FROM extraction_step WHERE snapshot_id = ?1 "
                        + "UNION ALL SELECT 'evidence', artifact_hash FROM evidence WHERE snapshot_id = ?1 "
                        + "UNION ALL SELECT 'run_interruption', artifact_hash FROM run_interruption WHERE snapshot_id = ?1",
                snapshotId)) {
            String hash = SqliteSnapshotRepository.str(m, "artifact_hash");
            if (hash != null && repository.rows("SELECT 1 FROM raw_artifact WHERE snapshot_id = ? AND hash = ?",
                    snapshotId, hash).isEmpty()) {
                findings.add(new IntegrityReport.Finding("ARTIFACT_REFERENCE", SqliteSnapshotRepository.str(m, "source")
                        + " referencia un artefacto inexistente: " + hash));
            }
        }

        checks.add("MODEL_VERSION");
        String storedModel = repository.contentModel(snapshotId).orElse(null);
        ContentModel model = ContentModel.fromId(storedModel)
                .filter(SqliteSnapshotRepository.LOADABLE_MODELS::contains).orElse(null);
        if (model == null) {
            // Os bytes dos artefactos xa se verificaron; o contido doutro modelo non se reinterpreta.
            findings.add(new IntegrityReport.Finding("MODEL_VERSION", "o snapshot gardouse co modelo " + storedModel
                    + "; este código verifica " + SqliteSnapshotRepository.loadableIds()));
            return new IntegrityReport(snapshotId, findings, checks);
        }

        checks.add("MODEL_COHERENCE");
        for (String p : repository.modelCoherence(snapshotId, model)) {
            findings.add(new IntegrityReport.Finding("MODEL_COHERENCE", p));
        }
        if (findings.stream().anyMatch(f -> f.code().equals("MODEL_COHERENCE"))) {
            // As filas non corresponden ao modelo gardado: non se reconstrúe o contido.
            return new IntegrityReport(snapshotId, findings, checks);
        }

        checks.add("CONTENT_INVARIANTS");
        StoredSnapshot stored;
        try {
            stored = repository.loadStored(snapshotId);
        } catch (InvariantViolationException | PersistenceException e) {
            findings.add(new IntegrityReport.Finding("CONTENT_INVARIANTS", e.getMessage()));
            return new IntegrityReport(snapshotId, findings, checks);
        }

        checks.add("CONTENT_HASH");
        HashValue content = SnapshotCanonicalForm.contentHash(stored.data());
        if (!content.equals(stored.storedContentHash())) {
            findings.add(new IntegrityReport.Finding("CONTENT_HASH",
                    "gardado " + stored.storedContentHash() + ", recalculado " + content));
        }
        checks.add("MANIFEST");
        String manifest = SnapshotCanonicalForm.manifestJson(stored.data(), content);
        if (!manifest.equals(stored.storedManifestJson())) {
            findings.add(new IntegrityReport.Finding("MANIFEST", "o manifesto gardado non coincide co recalculado"));
        }
        checks.add("MANIFEST_HASH");
        HashValue manifestHash = SnapshotCanonicalForm.manifestHash(manifest);
        if (!manifestHash.equals(stored.storedManifestHash())) {
            findings.add(new IntegrityReport.Finding("MANIFEST_HASH",
                    "gardado " + stored.storedManifestHash() + ", recalculado " + manifestHash));
        }
        return new IntegrityReport(snapshotId, findings, checks);
    }
}
