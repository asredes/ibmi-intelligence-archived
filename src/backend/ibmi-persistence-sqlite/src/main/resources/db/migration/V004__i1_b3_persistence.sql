-- @foreign-keys-off
-- V004: persistencia do modelo de contido I1-B3 (C5c). XERADO por scripts/generate-v004-i1b3.js. Non editar a man.
-- Require claves foráneas desactivadas (reconstrución de snapshot e extraction_step segundo o procedemento de
-- SQLite). MigrationRunner desactívaas, executa PRAGMA foreign_key_check antes do commit e volve activalas.
-- Os datos existentes cópianse sen cambios: as filas históricas de extraction_step quedan con delivery_report e
-- attempted_text nulos (non se inventa ningunha entrega). Non hai rollback de V004: o código anterior rexeita
-- unha base de datos con esta migración (migración descoñecida).

DROP TRIGGER trg_database_info_insert_once
-- @@
DROP TRIGGER trg_database_info_no_update
-- @@
DROP TRIGGER trg_database_info_no_delete
-- @@
DROP TRIGGER trg_schema_migration_no_replace
-- @@
DROP TRIGGER trg_schema_migration_no_update
-- @@
DROP TRIGGER trg_schema_migration_no_delete
-- @@
DROP TRIGGER trg_snapshot_no_replace
-- @@
DROP TRIGGER trg_snapshot_insert_writing_same_origin
-- @@
DROP TRIGGER trg_snapshot_only_finalize
-- @@
DROP TRIGGER trg_snapshot_no_delete
-- @@
DROP TRIGGER trg_extraction_run_insert_only_writing
-- @@
DROP TRIGGER trg_extraction_run_no_update
-- @@
DROP TRIGGER trg_extraction_run_no_delete
-- @@
DROP TRIGGER trg_extraction_run_no_replace_1
-- @@
DROP TRIGGER trg_extraction_run_no_replace_2
-- @@
DROP TRIGGER trg_run_provider_insert_only_writing
-- @@
DROP TRIGGER trg_run_provider_no_update
-- @@
DROP TRIGGER trg_run_provider_no_delete
-- @@
DROP TRIGGER trg_run_provider_no_replace_1
-- @@
DROP TRIGGER trg_raw_artifact_insert_only_writing
-- @@
DROP TRIGGER trg_raw_artifact_no_update
-- @@
DROP TRIGGER trg_raw_artifact_no_delete
-- @@
DROP TRIGGER trg_raw_artifact_no_replace_1
-- @@
DROP TRIGGER trg_evidence_insert_only_writing
-- @@
DROP TRIGGER trg_evidence_no_update
-- @@
DROP TRIGGER trg_evidence_no_delete
-- @@
DROP TRIGGER trg_evidence_no_replace_1
-- @@
DROP TRIGGER trg_evidence_column_insert_only_writing
-- @@
DROP TRIGGER trg_evidence_column_no_update
-- @@
DROP TRIGGER trg_evidence_column_no_delete
-- @@
DROP TRIGGER trg_evidence_column_no_replace_1
-- @@
DROP TRIGGER trg_evidence_source_insert_only_writing
-- @@
DROP TRIGGER trg_evidence_source_no_update
-- @@
DROP TRIGGER trg_evidence_source_no_delete
-- @@
DROP TRIGGER trg_evidence_source_no_replace_1
-- @@
DROP TRIGGER trg_profile_insert_only_writing
-- @@
DROP TRIGGER trg_profile_no_update
-- @@
DROP TRIGGER trg_profile_no_delete
-- @@
DROP TRIGGER trg_profile_no_replace_1
-- @@
DROP TRIGGER trg_profile_allowed_library_insert_only_writing
-- @@
DROP TRIGGER trg_profile_allowed_library_no_update
-- @@
DROP TRIGGER trg_profile_allowed_library_no_delete
-- @@
DROP TRIGGER trg_profile_allowed_library_no_replace_1
-- @@
DROP TRIGGER trg_expected_identifier_insert_only_writing
-- @@
DROP TRIGGER trg_expected_identifier_no_update
-- @@
DROP TRIGGER trg_expected_identifier_no_delete
-- @@
DROP TRIGGER trg_expected_identifier_no_replace_1
-- @@
DROP TRIGGER trg_expected_identifier_no_replace_2
-- @@
DROP TRIGGER trg_observed_identifier_insert_only_writing
-- @@
DROP TRIGGER trg_observed_identifier_no_update
-- @@
DROP TRIGGER trg_observed_identifier_no_delete
-- @@
DROP TRIGGER trg_observed_identifier_no_replace_1
-- @@
DROP TRIGGER trg_identity_finding_insert_only_writing
-- @@
DROP TRIGGER trg_identity_finding_no_update
-- @@
DROP TRIGGER trg_identity_finding_no_delete
-- @@
DROP TRIGGER trg_identity_finding_no_replace_1
-- @@
DROP TRIGGER trg_ptf_group_insert_only_writing
-- @@
DROP TRIGGER trg_ptf_group_no_update
-- @@
DROP TRIGGER trg_ptf_group_no_delete
-- @@
DROP TRIGGER trg_ptf_group_no_replace_1
-- @@
DROP TRIGGER trg_system_profile_evidence_insert_only_writing
-- @@
DROP TRIGGER trg_system_profile_evidence_no_update
-- @@
DROP TRIGGER trg_system_profile_evidence_no_delete
-- @@
DROP TRIGGER trg_system_profile_evidence_no_replace_1
-- @@
DROP TRIGGER trg_capability_insert_only_writing
-- @@
DROP TRIGGER trg_capability_no_update
-- @@
DROP TRIGGER trg_capability_no_delete
-- @@
DROP TRIGGER trg_capability_no_replace_1
-- @@
DROP TRIGGER trg_capability_evidence_insert_only_writing
-- @@
DROP TRIGGER trg_capability_evidence_no_update
-- @@
DROP TRIGGER trg_capability_evidence_no_delete
-- @@
DROP TRIGGER trg_capability_evidence_no_replace_1
-- @@
DROP TRIGGER trg_assumption_insert_only_writing
-- @@
DROP TRIGGER trg_assumption_no_update
-- @@
DROP TRIGGER trg_assumption_no_delete
-- @@
DROP TRIGGER trg_assumption_no_replace_1
-- @@
DROP TRIGGER trg_extraction_step_insert_only_writing
-- @@
DROP TRIGGER trg_extraction_step_no_update
-- @@
DROP TRIGGER trg_extraction_step_no_delete
-- @@
DROP TRIGGER trg_extraction_step_no_replace_1
-- @@
DROP TRIGGER trg_step_parameter_insert_only_writing
-- @@
DROP TRIGGER trg_step_parameter_no_update
-- @@
DROP TRIGGER trg_step_parameter_no_delete
-- @@
DROP TRIGGER trg_step_parameter_no_replace_1
-- @@
DROP TRIGGER trg_step_assumption_insert_only_writing
-- @@
DROP TRIGGER trg_step_assumption_no_update
-- @@
DROP TRIGGER trg_step_assumption_no_delete
-- @@
DROP TRIGGER trg_step_assumption_no_replace_1
-- @@
DROP TRIGGER trg_step_warning_insert_only_writing
-- @@
DROP TRIGGER trg_step_warning_no_update
-- @@
DROP TRIGGER trg_step_warning_no_delete
-- @@
DROP TRIGGER trg_step_warning_no_replace_1
-- @@
DROP TRIGGER trg_coverage_record_insert_only_writing
-- @@
DROP TRIGGER trg_coverage_record_no_update
-- @@
DROP TRIGGER trg_coverage_record_no_delete
-- @@
DROP TRIGGER trg_coverage_record_no_replace_1
-- @@
DROP TRIGGER trg_coverage_child_insert_only_writing
-- @@
DROP TRIGGER trg_coverage_child_no_update
-- @@
DROP TRIGGER trg_coverage_child_no_delete
-- @@
DROP TRIGGER trg_coverage_child_no_replace_1
-- @@
DROP TRIGGER trg_object_observation_insert_only_writing
-- @@
DROP TRIGGER trg_object_observation_no_update
-- @@
DROP TRIGGER trg_object_observation_no_delete
-- @@
DROP TRIGGER trg_object_observation_no_replace_1
-- @@
DROP TRIGGER trg_object_attribute_insert_only_writing
-- @@
DROP TRIGGER trg_object_attribute_no_update
-- @@
DROP TRIGGER trg_object_attribute_no_delete
-- @@
DROP TRIGGER trg_object_attribute_no_replace_1
-- @@
DROP TRIGGER trg_diagnostic_insert_only_writing
-- @@
DROP TRIGGER trg_diagnostic_no_update
-- @@
DROP TRIGGER trg_diagnostic_no_delete
-- @@
DROP TRIGGER trg_diagnostic_no_replace_1
-- @@
DROP TRIGGER trg_step_object_type_insert_only_writing
-- @@
DROP TRIGGER trg_step_object_type_no_update
-- @@
DROP TRIGGER trg_step_object_type_no_delete
-- @@
DROP TRIGGER trg_step_object_type_no_replace_1
-- @@
DROP TRIGGER trg_coverage_object_type_insert_only_writing
-- @@
DROP TRIGGER trg_coverage_object_type_no_update
-- @@
DROP TRIGGER trg_coverage_object_type_no_delete
-- @@
DROP TRIGGER trg_coverage_object_type_no_replace_1
-- @@
DROP TRIGGER trg_capability_assumption_insert_only_writing
-- @@
DROP TRIGGER trg_capability_assumption_no_update
-- @@
DROP TRIGGER trg_capability_assumption_no_delete
-- @@
DROP TRIGGER trg_capability_assumption_no_replace_1
-- @@
DROP TRIGGER trg_observed_identifier_assumption_insert_only_writing
-- @@
DROP TRIGGER trg_observed_identifier_assumption_no_update
-- @@
DROP TRIGGER trg_observed_identifier_assumption_no_delete
-- @@
DROP TRIGGER trg_observed_identifier_assumption_no_replace_1
-- @@
DROP TRIGGER trg_coverage_record_no_replace_step
-- @@
DROP TRIGGER trg_coverage_record_no_replace_aggregate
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
DROP TRIGGER trg_coverage_record_types
-- @@
DROP TRIGGER trg_coverage_object_type_list
-- @@
DROP TRIGGER trg_step_warning_not_completed
-- @@
DROP TRIGGER trg_evidence_declaration
-- @@
DROP TRIGGER trg_evidence_locator
-- @@
DROP TRIGGER trg_object_observation_creation
-- @@
DROP TRIGGER trg_object_attribute_creation
-- @@
DROP TRIGGER trg_assumption_prefix
-- @@
DROP TRIGGER trg_capability_no_policy
-- @@
CREATE TABLE snapshot_new (
    snapshot_id     TEXT PRIMARY KEY,
    state           TEXT NOT NULL CHECK (state IN ('WRITING', 'FINALIZED')),
    data_origin     TEXT NOT NULL CHECK (data_origin IN ('SYNTHETIC', 'REAL')),
    content_model   TEXT NOT NULL CHECK (content_model IN ('I1-B1', 'I1-B2', 'I1-B3')),
    content_hash    TEXT NOT NULL,
    manifest_hash   TEXT NOT NULL,
    manifest_json   TEXT NOT NULL,
    canon_rule      TEXT NOT NULL,
    manifest_rule   TEXT NOT NULL,
    identity_status TEXT NOT NULL CHECK (identity_status IN ('MATCH', 'WEAKENED', 'UNCONFIRMED', 'MISMATCH')),
    has_system_profile INTEGER NOT NULL CHECK (has_system_profile IN (0, 1)),
    release_raw     TEXT,
    job_ccsid_raw   TEXT,
    CHECK (has_system_profile = 1 OR (release_raw IS NULL AND job_ccsid_raw IS NULL))
)
-- @@
INSERT INTO snapshot_new (snapshot_id, state, data_origin, content_model, content_hash, manifest_hash, manifest_json,
    canon_rule, manifest_rule, identity_status, has_system_profile, release_raw, job_ccsid_raw)
SELECT snapshot_id, state, data_origin, content_model, content_hash, manifest_hash, manifest_json,
    canon_rule, manifest_rule, identity_status, has_system_profile, release_raw, job_ccsid_raw FROM snapshot
-- @@
DROP TABLE snapshot
-- @@
ALTER TABLE snapshot_new RENAME TO snapshot
-- @@
CREATE TABLE extraction_step_new (
    snapshot_id          TEXT NOT NULL REFERENCES snapshot (snapshot_id),
    ordinal              INTEGER NOT NULL CHECK (ordinal >= 1),
    operation            TEXT NOT NULL,
    capability           TEXT NOT NULL,
    scope_kind           TEXT NOT NULL CHECK (scope_kind IN ('SYSTEM', 'LIBRARY')),
    scope_library        TEXT,
    execution_kind       TEXT NOT NULL CHECK (execution_kind IN ('NOT_ATTEMPTED', 'EXECUTED')),
    not_attempted_reason TEXT CHECK (not_attempted_reason IN ('POLICY', 'PRIOR_FAILURE', 'CAPABILITY_UNAVAILABLE', 'RUN_ABORTED')),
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
INSERT INTO extraction_step_new (snapshot_id, ordinal, operation, capability, scope_kind, scope_library, execution_kind,
    not_attempted_reason, policy_rule, detail, channel, sent_text, outcome, classification_rule, sql_state, sql_code,
    row_count, started_at, duration_ms, artifact_hash, object_type_selection, delivery_report, attempted_text)
SELECT snapshot_id, ordinal, operation, capability, scope_kind, scope_library, execution_kind,
    not_attempted_reason, policy_rule, detail, channel, sent_text, outcome, classification_rule, sql_state, sql_code,
    row_count, started_at, duration_ms, artifact_hash, object_type_selection, NULL, NULL FROM extraction_step
-- @@
DROP TABLE extraction_step
-- @@
ALTER TABLE extraction_step_new RENAME TO extraction_step
-- @@
CREATE TABLE run_interruption (
    snapshot_id           TEXT PRIMARY KEY REFERENCES snapshot (snapshot_id),
    after_ordinal         INTEGER NOT NULL CHECK (after_ordinal >= 0),
    operation             TEXT NOT NULL,
    capability            TEXT NOT NULL,
    scope_kind            TEXT NOT NULL CHECK (scope_kind IN ('SYSTEM', 'LIBRARY')),
    scope_library         TEXT,
    object_type_selection TEXT,
    cause                 TEXT NOT NULL CHECK (cause IN ('PROVIDER_FAILURE', 'PROVIDER_CANNOT_SERVE', 'UNREPRESENTABLE_RESPONSE')),
    abstention_reason     TEXT,
    classification_rule   TEXT,
    delivery_report       TEXT NOT NULL CHECK (delivery_report IN ('SENT', 'NOT_SENT', 'UNDETERMINED')),
    sent_text             TEXT,
    attempted_text        TEXT,
    detail                TEXT NOT NULL,
    artifact_hash         TEXT,
    FOREIGN KEY (snapshot_id, artifact_hash) REFERENCES raw_artifact (snapshot_id, hash),
    CHECK ((scope_kind = 'SYSTEM') = (scope_library IS NULL)),
    CHECK (
        (cause = 'UNREPRESENTABLE_RESPONSE'
            AND abstention_reason IS NOT NULL AND classification_rule IS NOT NULL
            AND ((delivery_report = 'SENT' AND sent_text IS NOT NULL AND attempted_text IS NULL)
                OR (delivery_report <> 'SENT' AND sent_text IS NULL AND attempted_text IS NOT NULL)))
        OR
        (cause <> 'UNREPRESENTABLE_RESPONSE'
            AND abstention_reason IS NULL AND classification_rule IS NULL
            AND sent_text IS NULL AND attempted_text IS NULL
            AND delivery_report = 'UNDETERMINED' AND artifact_hash IS NULL)
    )
)
-- @@
CREATE TABLE interruption_parameter (
    snapshot_id TEXT NOT NULL REFERENCES run_interruption (snapshot_id),
    key         TEXT NOT NULL,
    value       TEXT NOT NULL,
    PRIMARY KEY (snapshot_id, key)
)
-- @@
CREATE TABLE interruption_assumption (
    snapshot_id   TEXT NOT NULL REFERENCES run_interruption (snapshot_id),
    assumption_id TEXT NOT NULL,
    PRIMARY KEY (snapshot_id, assumption_id),
    FOREIGN KEY (snapshot_id, assumption_id) REFERENCES assumption (snapshot_id, assumption_id)
)
-- @@
CREATE TABLE interruption_object_type (
    snapshot_id TEXT NOT NULL REFERENCES run_interruption (snapshot_id),
    object_type TEXT NOT NULL,
    PRIMARY KEY (snapshot_id, object_type)
)
-- @@
CREATE TRIGGER trg_database_info_insert_once BEFORE INSERT ON database_info
WHEN EXISTS (SELECT 1 FROM database_info) OR NEW.key <> 'data_origin'
BEGIN SELECT RAISE(ABORT, 'D-5/G-2: a orixe da base de datos só se escribe unha vez'); END
-- @@
CREATE TRIGGER trg_database_info_no_update BEFORE UPDATE ON database_info
BEGIN SELECT RAISE(ABORT, 'D-5: a orixe da base de datos é inmutable'); END
-- @@
CREATE TRIGGER trg_database_info_no_delete BEFORE DELETE ON database_info
BEGIN SELECT RAISE(ABORT, 'D-5: a orixe da base de datos é inmutable'); END
-- @@
CREATE TRIGGER trg_schema_migration_no_replace BEFORE INSERT ON schema_migration
WHEN EXISTS (SELECT 1 FROM schema_migration WHERE version = NEW.version)
BEGIN SELECT RAISE(ABORT, 'as migracións aplicadas son inmutables'); END
-- @@
CREATE TRIGGER trg_schema_migration_no_update BEFORE UPDATE ON schema_migration
BEGIN SELECT RAISE(ABORT, 'as migracións aplicadas son inmutables'); END
-- @@
CREATE TRIGGER trg_schema_migration_no_delete BEFORE DELETE ON schema_migration
BEGIN SELECT RAISE(ABORT, 'as migracións aplicadas son inmutables'); END
-- @@
CREATE TRIGGER trg_snapshot_no_replace BEFORE INSERT ON snapshot
WHEN EXISTS (SELECT 1 FROM snapshot WHERE snapshot_id = NEW.snapshot_id)
BEGIN SELECT RAISE(ABORT, 'B5.4/G-1: un snapshot existente non se substitúe'); END
-- @@
CREATE TRIGGER trg_snapshot_insert_writing_same_origin BEFORE INSERT ON snapshot
WHEN NEW.state <> 'WRITING' OR NEW.content_model NOT IN ('I1-B2', 'I1-B3')
  OR NEW.data_origin IS NOT (SELECT value FROM database_info WHERE key = 'data_origin')
BEGIN SELECT RAISE(ABORT, 'B5.4/D-5: un snapshot novo entra en WRITING, cun modelo escribible e coa orixe da base de datos'); END
-- @@
CREATE TRIGGER trg_snapshot_only_finalize BEFORE UPDATE ON snapshot
WHEN OLD.state <> 'WRITING' OR NEW.state <> 'FINALIZED'
  OR NEW.snapshot_id IS NOT OLD.snapshot_id OR NEW.data_origin IS NOT OLD.data_origin
  OR NEW.content_model IS NOT OLD.content_model
  OR NEW.content_hash IS NOT OLD.content_hash OR NEW.manifest_hash IS NOT OLD.manifest_hash
  OR NEW.manifest_json IS NOT OLD.manifest_json OR NEW.canon_rule IS NOT OLD.canon_rule
  OR NEW.manifest_rule IS NOT OLD.manifest_rule OR NEW.identity_status IS NOT OLD.identity_status
  OR NEW.has_system_profile IS NOT OLD.has_system_profile OR NEW.release_raw IS NOT OLD.release_raw
  OR NEW.job_ccsid_raw IS NOT OLD.job_ccsid_raw
BEGIN SELECT RAISE(ABORT, 'B5.4: snapshot finalizado e inmutable'); END
-- @@
CREATE TRIGGER trg_snapshot_no_delete BEFORE DELETE ON snapshot
BEGIN SELECT RAISE(ABORT, 'B5.4: un snapshot non se borra'); END
-- @@
CREATE TRIGGER trg_extraction_run_insert_only_writing BEFORE INSERT ON extraction_run
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_extraction_run_no_update BEFORE UPDATE ON extraction_run
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_extraction_run_no_delete BEFORE DELETE ON extraction_run
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_extraction_run_no_replace_1 BEFORE INSERT ON extraction_run
WHEN EXISTS (SELECT 1 FROM extraction_run WHERE snapshot_id = NEW.snapshot_id)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id)'); END
-- @@
CREATE TRIGGER trg_extraction_run_no_replace_2 BEFORE INSERT ON extraction_run
WHEN EXISTS (SELECT 1 FROM extraction_run WHERE run_id = NEW.run_id)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (run_id)'); END
-- @@
CREATE TRIGGER trg_run_provider_insert_only_writing BEFORE INSERT ON run_provider
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_run_provider_no_update BEFORE UPDATE ON run_provider
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_run_provider_no_delete BEFORE DELETE ON run_provider
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_run_provider_no_replace_1 BEFORE INSERT ON run_provider
WHEN EXISTS (SELECT 1 FROM run_provider WHERE snapshot_id = NEW.snapshot_id AND provider_id = NEW.provider_id)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id, provider_id)'); END
-- @@
CREATE TRIGGER trg_raw_artifact_insert_only_writing BEFORE INSERT ON raw_artifact
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_raw_artifact_no_update BEFORE UPDATE ON raw_artifact
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_raw_artifact_no_delete BEFORE DELETE ON raw_artifact
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_raw_artifact_no_replace_1 BEFORE INSERT ON raw_artifact
WHEN EXISTS (SELECT 1 FROM raw_artifact WHERE snapshot_id = NEW.snapshot_id AND hash = NEW.hash)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id, hash)'); END
-- @@
CREATE TRIGGER trg_evidence_insert_only_writing BEFORE INSERT ON evidence
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_evidence_no_update BEFORE UPDATE ON evidence
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_evidence_no_delete BEFORE DELETE ON evidence
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_evidence_no_replace_1 BEFORE INSERT ON evidence
WHEN EXISTS (SELECT 1 FROM evidence WHERE snapshot_id = NEW.snapshot_id AND evidence_id = NEW.evidence_id)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id, evidence_id)'); END
-- @@
CREATE TRIGGER trg_evidence_column_insert_only_writing BEFORE INSERT ON evidence_column
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_evidence_column_no_update BEFORE UPDATE ON evidence_column
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_evidence_column_no_delete BEFORE DELETE ON evidence_column
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_evidence_column_no_replace_1 BEFORE INSERT ON evidence_column
WHEN EXISTS (SELECT 1 FROM evidence_column WHERE snapshot_id = NEW.snapshot_id AND evidence_id = NEW.evidence_id AND ordinal = NEW.ordinal)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id, evidence_id, ordinal)'); END
-- @@
CREATE TRIGGER trg_evidence_source_insert_only_writing BEFORE INSERT ON evidence_source
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_evidence_source_no_update BEFORE UPDATE ON evidence_source
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_evidence_source_no_delete BEFORE DELETE ON evidence_source
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_evidence_source_no_replace_1 BEFORE INSERT ON evidence_source
WHEN EXISTS (SELECT 1 FROM evidence_source WHERE snapshot_id = NEW.snapshot_id AND evidence_id = NEW.evidence_id AND source_evidence_id = NEW.source_evidence_id)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id, evidence_id, source_evidence_id)'); END
-- @@
CREATE TRIGGER trg_profile_insert_only_writing BEFORE INSERT ON profile
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_profile_no_update BEFORE UPDATE ON profile
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_profile_no_delete BEFORE DELETE ON profile
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_profile_no_replace_1 BEFORE INSERT ON profile
WHEN EXISTS (SELECT 1 FROM profile WHERE snapshot_id = NEW.snapshot_id)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id)'); END
-- @@
CREATE TRIGGER trg_profile_allowed_library_insert_only_writing BEFORE INSERT ON profile_allowed_library
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_profile_allowed_library_no_update BEFORE UPDATE ON profile_allowed_library
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_profile_allowed_library_no_delete BEFORE DELETE ON profile_allowed_library
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_profile_allowed_library_no_replace_1 BEFORE INSERT ON profile_allowed_library
WHEN EXISTS (SELECT 1 FROM profile_allowed_library WHERE snapshot_id = NEW.snapshot_id AND library = NEW.library)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id, library)'); END
-- @@
CREATE TRIGGER trg_expected_identifier_insert_only_writing BEFORE INSERT ON expected_identifier
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_expected_identifier_no_update BEFORE UPDATE ON expected_identifier
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_expected_identifier_no_delete BEFORE DELETE ON expected_identifier
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_expected_identifier_no_replace_1 BEFORE INSERT ON expected_identifier
WHEN EXISTS (SELECT 1 FROM expected_identifier WHERE snapshot_id = NEW.snapshot_id AND ordinal = NEW.ordinal)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id, ordinal)'); END
-- @@
CREATE TRIGGER trg_expected_identifier_no_replace_2 BEFORE INSERT ON expected_identifier
WHEN EXISTS (SELECT 1 FROM expected_identifier WHERE snapshot_id = NEW.snapshot_id AND type = NEW.type)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id, type)'); END
-- @@
CREATE TRIGGER trg_observed_identifier_insert_only_writing BEFORE INSERT ON observed_identifier
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_observed_identifier_no_update BEFORE UPDATE ON observed_identifier
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_observed_identifier_no_delete BEFORE DELETE ON observed_identifier
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_observed_identifier_no_replace_1 BEFORE INSERT ON observed_identifier
WHEN EXISTS (SELECT 1 FROM observed_identifier WHERE snapshot_id = NEW.snapshot_id AND ordinal = NEW.ordinal)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id, ordinal)'); END
-- @@
CREATE TRIGGER trg_identity_finding_insert_only_writing BEFORE INSERT ON identity_finding
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_identity_finding_no_update BEFORE UPDATE ON identity_finding
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_identity_finding_no_delete BEFORE DELETE ON identity_finding
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_identity_finding_no_replace_1 BEFORE INSERT ON identity_finding
WHEN EXISTS (SELECT 1 FROM identity_finding WHERE snapshot_id = NEW.snapshot_id AND ordinal = NEW.ordinal)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id, ordinal)'); END
-- @@
CREATE TRIGGER trg_ptf_group_insert_only_writing BEFORE INSERT ON ptf_group
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_ptf_group_no_update BEFORE UPDATE ON ptf_group
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_ptf_group_no_delete BEFORE DELETE ON ptf_group
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_ptf_group_no_replace_1 BEFORE INSERT ON ptf_group
WHEN EXISTS (SELECT 1 FROM ptf_group WHERE snapshot_id = NEW.snapshot_id AND group_id = NEW.group_id)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id, group_id)'); END
-- @@
CREATE TRIGGER trg_system_profile_evidence_insert_only_writing BEFORE INSERT ON system_profile_evidence
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_system_profile_evidence_no_update BEFORE UPDATE ON system_profile_evidence
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_system_profile_evidence_no_delete BEFORE DELETE ON system_profile_evidence
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_system_profile_evidence_no_replace_1 BEFORE INSERT ON system_profile_evidence
WHEN EXISTS (SELECT 1 FROM system_profile_evidence WHERE snapshot_id = NEW.snapshot_id AND evidence_id = NEW.evidence_id)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id, evidence_id)'); END
-- @@
CREATE TRIGGER trg_capability_insert_only_writing BEFORE INSERT ON capability
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_capability_no_update BEFORE UPDATE ON capability
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_capability_no_delete BEFORE DELETE ON capability
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_capability_no_replace_1 BEFORE INSERT ON capability
WHEN EXISTS (SELECT 1 FROM capability WHERE snapshot_id = NEW.snapshot_id AND name = NEW.name)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id, name)'); END
-- @@
CREATE TRIGGER trg_capability_evidence_insert_only_writing BEFORE INSERT ON capability_evidence
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_capability_evidence_no_update BEFORE UPDATE ON capability_evidence
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_capability_evidence_no_delete BEFORE DELETE ON capability_evidence
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_capability_evidence_no_replace_1 BEFORE INSERT ON capability_evidence
WHEN EXISTS (SELECT 1 FROM capability_evidence WHERE snapshot_id = NEW.snapshot_id AND name = NEW.name AND evidence_id = NEW.evidence_id)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id, name, evidence_id)'); END
-- @@
CREATE TRIGGER trg_assumption_insert_only_writing BEFORE INSERT ON assumption
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_assumption_no_update BEFORE UPDATE ON assumption
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_assumption_no_delete BEFORE DELETE ON assumption
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_assumption_no_replace_1 BEFORE INSERT ON assumption
WHEN EXISTS (SELECT 1 FROM assumption WHERE snapshot_id = NEW.snapshot_id AND assumption_id = NEW.assumption_id)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id, assumption_id)'); END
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
CREATE TRIGGER trg_step_parameter_insert_only_writing BEFORE INSERT ON step_parameter
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_step_parameter_no_update BEFORE UPDATE ON step_parameter
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_step_parameter_no_delete BEFORE DELETE ON step_parameter
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_step_parameter_no_replace_1 BEFORE INSERT ON step_parameter
WHEN EXISTS (SELECT 1 FROM step_parameter WHERE snapshot_id = NEW.snapshot_id AND step_ordinal = NEW.step_ordinal AND key = NEW.key)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id, step_ordinal, key)'); END
-- @@
CREATE TRIGGER trg_step_assumption_insert_only_writing BEFORE INSERT ON step_assumption
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_step_assumption_no_update BEFORE UPDATE ON step_assumption
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_step_assumption_no_delete BEFORE DELETE ON step_assumption
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_step_assumption_no_replace_1 BEFORE INSERT ON step_assumption
WHEN EXISTS (SELECT 1 FROM step_assumption WHERE snapshot_id = NEW.snapshot_id AND step_ordinal = NEW.step_ordinal AND assumption_id = NEW.assumption_id)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id, step_ordinal, assumption_id)'); END
-- @@
CREATE TRIGGER trg_step_warning_insert_only_writing BEFORE INSERT ON step_warning
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_step_warning_no_update BEFORE UPDATE ON step_warning
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_step_warning_no_delete BEFORE DELETE ON step_warning
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_step_warning_no_replace_1 BEFORE INSERT ON step_warning
WHEN EXISTS (SELECT 1 FROM step_warning WHERE snapshot_id = NEW.snapshot_id AND step_ordinal = NEW.step_ordinal AND ordinal = NEW.ordinal)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id, step_ordinal, ordinal)'); END
-- @@
CREATE TRIGGER trg_coverage_record_insert_only_writing BEFORE INSERT ON coverage_record
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_coverage_record_no_update BEFORE UPDATE ON coverage_record
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_coverage_record_no_delete BEFORE DELETE ON coverage_record
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_coverage_record_no_replace_1 BEFORE INSERT ON coverage_record
WHEN EXISTS (SELECT 1 FROM coverage_record WHERE snapshot_id = NEW.snapshot_id AND ordinal = NEW.ordinal)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id, ordinal)'); END
-- @@
CREATE TRIGGER trg_coverage_child_insert_only_writing BEFORE INSERT ON coverage_child
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_coverage_child_no_update BEFORE UPDATE ON coverage_child
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_coverage_child_no_delete BEFORE DELETE ON coverage_child
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_coverage_child_no_replace_1 BEFORE INSERT ON coverage_child
WHEN EXISTS (SELECT 1 FROM coverage_child WHERE snapshot_id = NEW.snapshot_id AND coverage_ordinal = NEW.coverage_ordinal AND child_scope_kind = NEW.child_scope_kind AND child_library = NEW.child_library)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id, coverage_ordinal, child_scope_kind, child_library)'); END
-- @@
CREATE TRIGGER trg_object_observation_insert_only_writing BEFORE INSERT ON object_observation
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_object_observation_no_update BEFORE UPDATE ON object_observation
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_object_observation_no_delete BEFORE DELETE ON object_observation
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_object_observation_no_replace_1 BEFORE INSERT ON object_observation
WHEN EXISTS (SELECT 1 FROM object_observation WHERE snapshot_id = NEW.snapshot_id AND step_ordinal = NEW.step_ordinal AND row_index = NEW.row_index)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id, step_ordinal, row_index)'); END
-- @@
CREATE TRIGGER trg_object_attribute_insert_only_writing BEFORE INSERT ON object_attribute
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_object_attribute_no_update BEFORE UPDATE ON object_attribute
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_object_attribute_no_delete BEFORE DELETE ON object_attribute
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_object_attribute_no_replace_1 BEFORE INSERT ON object_attribute
WHEN EXISTS (SELECT 1 FROM object_attribute WHERE snapshot_id = NEW.snapshot_id AND step_ordinal = NEW.step_ordinal AND row_index = NEW.row_index AND column_name = NEW.column_name)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id, step_ordinal, row_index, column_name)'); END
-- @@
CREATE TRIGGER trg_diagnostic_insert_only_writing BEFORE INSERT ON diagnostic
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_diagnostic_no_update BEFORE UPDATE ON diagnostic
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_diagnostic_no_delete BEFORE DELETE ON diagnostic
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_diagnostic_no_replace_1 BEFORE INSERT ON diagnostic
WHEN EXISTS (SELECT 1 FROM diagnostic WHERE snapshot_id = NEW.snapshot_id AND diagnostic_id = NEW.diagnostic_id)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id, diagnostic_id)'); END
-- @@
CREATE TRIGGER trg_step_object_type_insert_only_writing BEFORE INSERT ON step_object_type
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_step_object_type_no_update BEFORE UPDATE ON step_object_type
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_step_object_type_no_delete BEFORE DELETE ON step_object_type
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_step_object_type_no_replace_1 BEFORE INSERT ON step_object_type
WHEN EXISTS (SELECT 1 FROM step_object_type WHERE snapshot_id = NEW.snapshot_id AND step_ordinal = NEW.step_ordinal AND object_type = NEW.object_type)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id, step_ordinal, object_type)'); END
-- @@
CREATE TRIGGER trg_coverage_object_type_insert_only_writing BEFORE INSERT ON coverage_object_type
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_coverage_object_type_no_update BEFORE UPDATE ON coverage_object_type
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_coverage_object_type_no_delete BEFORE DELETE ON coverage_object_type
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_coverage_object_type_no_replace_1 BEFORE INSERT ON coverage_object_type
WHEN EXISTS (SELECT 1 FROM coverage_object_type WHERE snapshot_id = NEW.snapshot_id AND coverage_ordinal = NEW.coverage_ordinal AND object_type = NEW.object_type)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id, coverage_ordinal, object_type)'); END
-- @@
CREATE TRIGGER trg_capability_assumption_insert_only_writing BEFORE INSERT ON capability_assumption
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_capability_assumption_no_update BEFORE UPDATE ON capability_assumption
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_capability_assumption_no_delete BEFORE DELETE ON capability_assumption
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_capability_assumption_no_replace_1 BEFORE INSERT ON capability_assumption
WHEN EXISTS (SELECT 1 FROM capability_assumption WHERE snapshot_id = NEW.snapshot_id AND name = NEW.name AND assumption_id = NEW.assumption_id)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id, name, assumption_id)'); END
-- @@
CREATE TRIGGER trg_observed_identifier_assumption_insert_only_writing BEFORE INSERT ON observed_identifier_assumption
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_observed_identifier_assumption_no_update BEFORE UPDATE ON observed_identifier_assumption
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_observed_identifier_assumption_no_delete BEFORE DELETE ON observed_identifier_assumption
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_observed_identifier_assumption_no_replace_1 BEFORE INSERT ON observed_identifier_assumption
WHEN EXISTS (SELECT 1 FROM observed_identifier_assumption WHERE snapshot_id = NEW.snapshot_id AND identifier_ordinal = NEW.identifier_ordinal AND assumption_id = NEW.assumption_id)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id, identifier_ordinal, assumption_id)'); END
-- @@
CREATE TRIGGER trg_coverage_record_no_replace_step BEFORE INSERT ON coverage_record
WHEN NEW.basis = 'STEP' AND EXISTS (SELECT 1 FROM coverage_record
    WHERE snapshot_id = NEW.snapshot_id AND basis = 'STEP' AND step_ordinal = NEW.step_ordinal)
BEGIN SELECT RAISE(ABORT, 'INV-COV-1: un paso só ten un rexistro de cobertura'); END
-- @@
CREATE TRIGGER trg_coverage_record_no_replace_aggregate BEFORE INSERT ON coverage_record
WHEN NEW.basis = 'AGGREGATE' AND EXISTS (SELECT 1 FROM coverage_record
    WHERE snapshot_id = NEW.snapshot_id AND basis = 'AGGREGATE' AND scope_kind = NEW.scope_kind
      AND COALESCE(scope_library, '') = COALESCE(NEW.scope_library, '') AND capability = NEW.capability)
BEGIN SELECT RAISE(ABORT, 'INV-COV-2: un único agregado por ámbito e capacidade'); END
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
CREATE TRIGGER trg_coverage_record_types BEFORE INSERT ON coverage_record
WHEN (NEW.capability = 'OBJECT_INVENTORY') <> (NEW.object_type_selection IS NOT NULL)
  OR NEW.object_type_selection NOT IN ('ALL', 'LIST')
BEGIN SELECT RAISE(ABORT, 'G-4: a cobertura dun inventario de obxectos indica os tipos cubertos'); END
-- @@
CREATE TRIGGER trg_coverage_object_type_list BEFORE INSERT ON coverage_object_type
WHEN (SELECT object_type_selection FROM coverage_record WHERE snapshot_id = NEW.snapshot_id AND ordinal = NEW.coverage_ordinal) IS NOT 'LIST'
BEGIN SELECT RAISE(ABORT, 'G-4: só unha selección LIST enumera tipos'); END
-- @@
CREATE TRIGGER trg_step_warning_not_completed BEFORE INSERT ON step_warning
WHEN (SELECT outcome FROM extraction_step WHERE snapshot_id = NEW.snapshot_id AND ordinal = NEW.step_ordinal) = 'COMPLETED'
BEGIN SELECT RAISE(ABORT, 'INV-COV-3: un paso COMPLETED non ten avisos'); END
-- @@
CREATE TRIGGER trg_evidence_declaration BEFORE INSERT ON evidence
WHEN (NEW.preservation = 'DECLARED' AND NEW.kind <> 'HUMAN_DECLARATION')
  OR (NEW.kind = 'HUMAN_DECLARATION' AND (NEW.declared_by IS NULL OR NEW.declared_at IS NULL OR NEW.declaration_text IS NULL))
  OR (NEW.kind <> 'HUMAN_DECLARATION' AND (NEW.declared_by IS NOT NULL OR NEW.declared_at IS NOT NULL OR NEW.declaration_text IS NOT NULL))
BEGIN SELECT RAISE(ABORT, 'INV-EV-1/PD-7: só unha HUMAN_DECLARATION é DECLARED e leva texto, declarante e data'); END
-- @@
CREATE TRIGGER trg_evidence_locator BEFORE INSERT ON evidence
WHEN (NEW.kind IN ('CATALOG_ROW', 'COMMAND_OUTPUT') AND NOT EXISTS (SELECT 1 FROM extraction_step
        WHERE snapshot_id = NEW.snapshot_id AND ordinal = NEW.locator_step AND execution_kind = 'EXECUTED'
          AND artifact_hash = NEW.artifact_hash))
  OR (NEW.kind IN ('HUMAN_DECLARATION', 'DERIVED') AND NEW.locator_step IS NOT NULL)
BEGIN SELECT RAISE(ABORT, 'INV-EV-6: a evidencia localízase nun paso executado co mesmo artefacto'); END
-- @@
CREATE TRIGGER trg_object_observation_creation BEFORE INSERT ON object_observation
WHEN NEW.incarnation_kind = 'KNOWN' AND NEW.creation_attribute IS NULL
BEGIN SELECT RAISE(ABORT, 'INV-OI-4: unha encarnación coñecida indica a columna da súa data'); END
-- @@
CREATE TRIGGER trg_object_attribute_creation BEFORE INSERT ON object_attribute
WHEN NEW.column_name IS (SELECT creation_attribute FROM object_observation
        WHERE snapshot_id = NEW.snapshot_id AND step_ordinal = NEW.step_ordinal AND row_index = NEW.row_index)
  AND (((SELECT incarnation_kind FROM object_observation
          WHERE snapshot_id = NEW.snapshot_id AND step_ordinal = NEW.step_ordinal AND row_index = NEW.row_index) = 'KNOWN'
        AND NOT (NEW.value_kind = 'PRESENT' AND NEW.raw_value IS (SELECT created_raw FROM object_observation
          WHERE snapshot_id = NEW.snapshot_id AND step_ordinal = NEW.step_ordinal AND row_index = NEW.row_index)))
    OR ((SELECT incarnation_kind FROM object_observation
          WHERE snapshot_id = NEW.snapshot_id AND step_ordinal = NEW.step_ordinal AND row_index = NEW.row_index) = 'UNKNOWN'
        AND NEW.value_kind = 'PRESENT'))
BEGIN SELECT RAISE(ABORT, 'INV-OI-4: o estado da encarnación non corresponde ao valor da columna de data'); END
-- @@
CREATE TRIGGER trg_assumption_prefix BEFORE INSERT ON assumption
WHEN NEW.assumption_id NOT GLOB 'PV-*'
BEGIN SELECT RAISE(ABORT, 'B4.12: os supostos levan o prefixo PV- (sensible a maiúsculas)'); END
-- @@
CREATE TRIGGER trg_capability_no_policy BEFORE INSERT ON capability
WHEN NEW.state = 'UNAVAILABLE_BY_POLICY' OR NEW.policy_rule IS NOT NULL
BEGIN SELECT RAISE(ABORT, 'PD-9: non hai política formal de capacidades en I-1'); END
-- @@
CREATE TRIGGER trg_run_interruption_insert_only_writing BEFORE INSERT ON run_interruption
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_run_interruption_no_update BEFORE UPDATE ON run_interruption
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_run_interruption_no_delete BEFORE DELETE ON run_interruption
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_run_interruption_no_replace_1 BEFORE INSERT ON run_interruption
WHEN EXISTS (SELECT 1 FROM run_interruption WHERE snapshot_id = NEW.snapshot_id)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id)'); END
-- @@
CREATE TRIGGER trg_interruption_parameter_insert_only_writing BEFORE INSERT ON interruption_parameter
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_interruption_parameter_no_update BEFORE UPDATE ON interruption_parameter
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_interruption_parameter_no_delete BEFORE DELETE ON interruption_parameter
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_interruption_parameter_no_replace_1 BEFORE INSERT ON interruption_parameter
WHEN EXISTS (SELECT 1 FROM interruption_parameter WHERE snapshot_id = NEW.snapshot_id AND key = NEW.key)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id, key)'); END
-- @@
CREATE TRIGGER trg_interruption_assumption_insert_only_writing BEFORE INSERT ON interruption_assumption
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_interruption_assumption_no_update BEFORE UPDATE ON interruption_assumption
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_interruption_assumption_no_delete BEFORE DELETE ON interruption_assumption
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_interruption_assumption_no_replace_1 BEFORE INSERT ON interruption_assumption
WHEN EXISTS (SELECT 1 FROM interruption_assumption WHERE snapshot_id = NEW.snapshot_id AND assumption_id = NEW.assumption_id)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id, assumption_id)'); END
-- @@
CREATE TRIGGER trg_interruption_object_type_insert_only_writing BEFORE INSERT ON interruption_object_type
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_interruption_object_type_no_update BEFORE UPDATE ON interruption_object_type
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_interruption_object_type_no_delete BEFORE DELETE ON interruption_object_type
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
-- @@
CREATE TRIGGER trg_interruption_object_type_no_replace_1 BEFORE INSERT ON interruption_object_type
WHEN EXISTS (SELECT 1 FROM interruption_object_type WHERE snapshot_id = NEW.snapshot_id AND object_type = NEW.object_type)
BEGIN SELECT RAISE(ABORT, 'G-1: unha fila existente non se substitúe (snapshot_id, object_type)'); END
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
CREATE TRIGGER trg_run_interruption_model BEFORE INSERT ON run_interruption
WHEN (SELECT content_model FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'I1-B3'
BEGIN SELECT RAISE(ABORT, 'C5C-MODEL: só un snapshot I1-B3 ten interrupción'); END
-- @@
CREATE TRIGGER trg_run_interruption_types BEFORE INSERT ON run_interruption
WHEN (NEW.capability = 'OBJECT_INVENTORY') <> (NEW.object_type_selection IS NOT NULL)
  OR NEW.object_type_selection NOT IN ('ALL', 'LIST')
BEGIN SELECT RAISE(ABORT, 'G-4: as listaxes de obxectos, e só elas, declaran os tipos pedidos'); END
-- @@
CREATE TRIGGER trg_run_interruption_not_sent_empty BEFORE INSERT ON run_interruption
WHEN NEW.delivery_report = 'NOT_SENT' AND NEW.artifact_hash IS NOT NULL
  AND (SELECT size FROM raw_artifact WHERE snapshot_id = NEW.snapshot_id AND hash = NEW.artifact_hash) IS NOT 0
BEGIN SELECT RAISE(ABORT, 'C2-D14: unha interrupción NOT_SENT non ten bytes recibidos'); END
-- @@
CREATE TRIGGER trg_interruption_assumption_response BEFORE INSERT ON interruption_assumption
WHEN (SELECT cause FROM run_interruption WHERE snapshot_id = NEW.snapshot_id) IS NOT 'UNREPRESENTABLE_RESPONSE'
BEGIN SELECT RAISE(ABORT, 'C5B-INTERRUPTION: sen resposta non hai orixe nin supostos citados'); END
-- @@
CREATE TRIGGER trg_interruption_object_type_list BEFORE INSERT ON interruption_object_type
WHEN (SELECT object_type_selection FROM run_interruption WHERE snapshot_id = NEW.snapshot_id) IS NOT 'LIST'
BEGIN SELECT RAISE(ABORT, 'G-4: só unha selección LIST enumera tipos'); END
