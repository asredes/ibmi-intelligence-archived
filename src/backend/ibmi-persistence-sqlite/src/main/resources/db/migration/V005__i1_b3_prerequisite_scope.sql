-- @foreign-keys-off
-- V005: motivo PREREQUISITE_NOT_ESTABLISHED (C5d-0). XERADO por scripts/generate-v005-i1b3-prerequisite-scope.js.
-- Non editar a man. Require claves foráneas desactivadas (reconstrución de extraction_step segundo o procedemento
-- de SQLite). MigrationRunner desactívaas, executa PRAGMA foreign_key_check antes do commit e volve activalas.
-- As filas existentes cópianse literalmente. Os 14 triggers retirados recréanse co texto de V004. Non hai rollback
-- de V005: o código anterior rexeita unha base de datos con esta migración (migración descoñecida).

DROP TRIGGER trg_extraction_step_insert_only_writing
-- @@
DROP TRIGGER trg_extraction_step_no_update
-- @@
DROP TRIGGER trg_extraction_step_no_delete
-- @@
DROP TRIGGER trg_extraction_step_no_replace_1
-- @@
DROP TRIGGER trg_extraction_step_e9
-- @@
DROP TRIGGER trg_extraction_step_types
-- @@
DROP TRIGGER trg_extraction_step_library_allowed
-- @@
DROP TRIGGER trg_extraction_step_policy_real
-- @@
DROP TRIGGER trg_step_object_type_list
-- @@
DROP TRIGGER trg_step_warning_not_completed
-- @@
DROP TRIGGER trg_evidence_locator
-- @@
DROP TRIGGER trg_extraction_step_delivery_model
-- @@
DROP TRIGGER trg_extraction_step_not_sent_empty
-- @@
DROP TRIGGER trg_step_warning_sent_only
-- @@
CREATE TABLE extraction_step_new (
    snapshot_id          TEXT NOT NULL REFERENCES snapshot (snapshot_id),
    ordinal              INTEGER NOT NULL CHECK (ordinal >= 1),
    operation            TEXT NOT NULL,
    capability           TEXT NOT NULL,
    scope_kind           TEXT NOT NULL CHECK (scope_kind IN ('SYSTEM', 'LIBRARY')),
    scope_library        TEXT,
    execution_kind       TEXT NOT NULL CHECK (execution_kind IN ('NOT_ATTEMPTED', 'EXECUTED')),
    not_attempted_reason TEXT CHECK (not_attempted_reason IN ('POLICY', 'PRIOR_FAILURE', 'CAPABILITY_UNAVAILABLE', 'RUN_ABORTED', 'PREREQUISITE_NOT_ESTABLISHED')),
    policy_rule          TEXT,
    detail               TEXT,
    channel              TEXT,
    sent_text            TEXT,
    outcome              TEXT CHECK (outcome IN ('COMPLETED', 'COMPLETED_WITH_WARNINGS', 'UNAUTHORIZED', 'UNAVAILABLE', 'FAILED')),
    classification_rule  TEXT,
    sql_state            TEXT,
    sql_code             INTEGER,
    row_count            INTEGER CHECK (row_count IS NULL OR row_count >= 0),
    started_at           TEXT,
    duration_ms          INTEGER CHECK (duration_ms IS NULL OR duration_ms >= 0),
    artifact_hash        TEXT,
    object_type_selection TEXT,
    delivery_report      TEXT CHECK (delivery_report IN ('SENT', 'NOT_SENT', 'UNDETERMINED')),
    attempted_text       TEXT,
    PRIMARY KEY (snapshot_id, ordinal),
    FOREIGN KEY (snapshot_id, artifact_hash) REFERENCES raw_artifact (snapshot_id, hash),
    CHECK ((scope_kind = 'SYSTEM') = (scope_library IS NULL)),
    CHECK (
        (execution_kind = 'NOT_ATTEMPTED'
            AND not_attempted_reason IS NOT NULL AND detail IS NOT NULL
            AND channel IS NULL AND sent_text IS NULL AND outcome IS NULL AND classification_rule IS NULL
            AND sql_state IS NULL AND sql_code IS NULL AND row_count IS NULL
            AND started_at IS NULL AND duration_ms IS NULL AND artifact_hash IS NULL
            AND delivery_report IS NULL AND attempted_text IS NULL)
        OR
        (execution_kind = 'EXECUTED'
            AND not_attempted_reason IS NULL AND policy_rule IS NULL AND detail IS NULL
            AND channel IS NOT NULL AND outcome IS NOT NULL
            AND classification_rule IS NOT NULL AND started_at IS NOT NULL AND duration_ms IS NOT NULL
            AND artifact_hash IS NOT NULL
            AND ((COALESCE(delivery_report, 'SENT') = 'SENT' AND sent_text IS NOT NULL AND attempted_text IS NULL)
                OR (delivery_report IN ('NOT_SENT', 'UNDETERMINED') AND sent_text IS NULL AND attempted_text IS NOT NULL
                    AND outcome = 'FAILED' AND sql_state IS NULL AND sql_code IS NULL AND row_count IS NULL)))
    ),
    -- INV-COV-4
    CHECK ((COALESCE(not_attempted_reason, '') = 'POLICY') = (policy_rule IS NOT NULL))
)
-- @@
INSERT INTO extraction_step_new (snapshot_id, ordinal, operation, capability, scope_kind, scope_library, execution_kind, not_attempted_reason,
    policy_rule, detail, channel, sent_text, outcome, classification_rule, sql_state, sql_code, row_count,
    started_at, duration_ms, artifact_hash, object_type_selection, delivery_report, attempted_text)
SELECT snapshot_id, ordinal, operation, capability, scope_kind, scope_library, execution_kind, not_attempted_reason,
    policy_rule, detail, channel, sent_text, outcome, classification_rule, sql_state, sql_code, row_count,
    started_at, duration_ms, artifact_hash, object_type_selection, delivery_report, attempted_text FROM extraction_step
-- @@
DROP TABLE extraction_step
-- @@
ALTER TABLE extraction_step_new RENAME TO extraction_step
-- @@
CREATE TRIGGER trg_extraction_step_insert_only_writing BEFORE INSERT ON extraction_step
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_extraction_step_no_update BEFORE UPDATE ON extraction_step
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_extraction_step_no_delete BEFORE DELETE ON extraction_step
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_extraction_step_no_replace_1 BEFORE INSERT ON extraction_step
WHEN EXISTS (SELECT 1 FROM extraction_step WHERE snapshot_id = NEW.snapshot_id AND ordinal = NEW.ordinal)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id, ordinal)'); END
-- @@
CREATE TRIGGER trg_extraction_step_e9 BEFORE INSERT ON extraction_step
WHEN NEW.sql_state GLOB '01*' AND NEW.outcome = 'COMPLETED'
BEGIN SELECT RAISE(ABORT, 'E9: un SQLSTATE de clase 01 non pode clasificarse como COMPLETED'); END
-- @@
CREATE TRIGGER trg_extraction_step_types BEFORE INSERT ON extraction_step
WHEN (NEW.capability = 'OBJECT_INVENTORY') <> (NEW.object_type_selection IS NOT NULL)
  OR NEW.object_type_selection NOT IN ('ALL', 'LIST')
BEGIN SELECT RAISE(ABORT, 'G-4: as listaxes de obxectos, e só elas, declaran os tipos pedidos'); END
-- @@
CREATE TRIGGER trg_extraction_step_library_allowed BEFORE INSERT ON extraction_step
WHEN NEW.scope_kind = 'LIBRARY'
  AND NOT EXISTS (SELECT 1 FROM profile_allowed_library WHERE snapshot_id = NEW.snapshot_id AND library = NEW.scope_library)
  AND NOT (NEW.execution_kind = 'NOT_ATTEMPTED' AND NEW.not_attempted_reason = 'POLICY')
BEGIN SELECT RAISE(ABORT, 'E10/B2.2-5: unha biblioteca non permitida só pode quedar sen intentar por POLICY'); END
-- @@
CREATE TRIGGER trg_extraction_step_policy_real BEFORE INSERT ON extraction_step
WHEN NEW.not_attempted_reason = 'POLICY' AND (NEW.scope_kind <> 'LIBRARY'
  OR EXISTS (SELECT 1 FROM profile_allowed_library WHERE snapshot_id = NEW.snapshot_id AND library = NEW.scope_library))
BEGIN SELECT RAISE(ABORT, 'INV-COV-4: POLICY só se a configuración do perfil exclúe a biblioteca'); END
-- @@
CREATE TRIGGER trg_step_object_type_list BEFORE INSERT ON step_object_type
WHEN (SELECT object_type_selection FROM extraction_step WHERE snapshot_id = NEW.snapshot_id AND ordinal = NEW.step_ordinal) IS NOT 'LIST'
BEGIN SELECT RAISE(ABORT, 'G-4: só unha selección LIST enumera tipos'); END
-- @@
CREATE TRIGGER trg_step_warning_not_completed BEFORE INSERT ON step_warning
WHEN (SELECT outcome FROM extraction_step WHERE snapshot_id = NEW.snapshot_id AND ordinal = NEW.step_ordinal) = 'COMPLETED'
BEGIN SELECT RAISE(ABORT, 'INV-COV-3: un paso COMPLETED non ten avisos'); END
-- @@
CREATE TRIGGER trg_evidence_locator BEFORE INSERT ON evidence
WHEN (NEW.kind IN ('CATALOG_ROW', 'COMMAND_OUTPUT') AND NOT EXISTS (SELECT 1 FROM extraction_step
        WHERE snapshot_id = NEW.snapshot_id AND ordinal = NEW.locator_step AND execution_kind = 'EXECUTED'
          AND artifact_hash = NEW.artifact_hash))
  OR (NEW.kind IN ('HUMAN_DECLARATION', 'DERIVED') AND NEW.locator_step IS NOT NULL)
BEGIN SELECT RAISE(ABORT, 'INV-EV-6: a evidencia localízase nun paso executado co mesmo artefacto'); END
-- @@
CREATE TRIGGER trg_extraction_step_delivery_model BEFORE INSERT ON extraction_step
WHEN NEW.execution_kind = 'EXECUTED'
  AND (NEW.delivery_report IS NULL) = ((SELECT content_model FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS 'I1-B3')
BEGIN SELECT RAISE(ABORT, 'C5C-MODEL: un paso executado leva a entrega declarada se e só se o snapshot é I1-B3'); END
-- @@
CREATE TRIGGER trg_extraction_step_not_sent_empty BEFORE INSERT ON extraction_step
WHEN NEW.delivery_report = 'NOT_SENT'
  AND (SELECT size FROM raw_artifact WHERE snapshot_id = NEW.snapshot_id AND hash = NEW.artifact_hash) IS NOT 0
BEGIN SELECT RAISE(ABORT, 'C2-D14: un paso NOT_SENT non ten bytes recibidos'); END
-- @@
CREATE TRIGGER trg_step_warning_sent_only BEFORE INSERT ON step_warning
WHEN (SELECT delivery_report FROM extraction_step WHERE snapshot_id = NEW.snapshot_id AND ordinal = NEW.step_ordinal)
  IN ('NOT_SENT', 'UNDETERMINED')
BEGIN SELECT RAISE(ABORT, 'C5B-DELIVERY: un paso NOT_SENT ou UNDETERMINED non ten avisos'); END
-- @@
CREATE TRIGGER trg_extraction_step_prerequisite_model BEFORE INSERT ON extraction_step
WHEN NEW.not_attempted_reason = 'PREREQUISITE_NOT_ESTABLISHED'
  AND (SELECT content_model FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'I1-B3'
BEGIN SELECT RAISE(ABORT, 'C5D-MODEL: o motivo PREREQUISITE_NOT_ESTABLISHED só existe nun snapshot I1-B3'); END
-- @@
CREATE TRIGGER trg_extraction_step_prerequisite_scope BEFORE INSERT ON extraction_step
WHEN NEW.not_attempted_reason = 'PREREQUISITE_NOT_ESTABLISHED'
  AND (NEW.capability IS NOT 'OBJECT_INVENTORY' OR NEW.scope_kind IS NOT 'LIBRARY')
BEGIN SELECT RAISE(ABORT, 'C5D-SCOPE: o motivo PREREQUISITE_NOT_ESTABLISHED só se admite en OBJECT_INVENTORY de ámbito LIBRARY'); END
