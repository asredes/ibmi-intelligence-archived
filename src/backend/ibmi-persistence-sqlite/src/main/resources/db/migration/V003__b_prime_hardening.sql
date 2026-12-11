-- @foreign-keys-off
-- V003: endurecemento da Etapa B′. XERADO por scripts/generate-v003-hardening.js. Non editar a man.
-- Require claves foráneas desactivadas durante a migración (reconstrución da táboa snapshot segundo o
-- procedemento documentado de SQLite). MigrationRunner desactívaas, executa PRAGMA foreign_key_check antes
-- do commit e volve activalas. Os datos existentes consérvanse: os snapshots previos quedan co modelo I1-B1.

DROP TRIGGER trg_database_info_no_update
-- @@
DROP TRIGGER trg_database_info_no_delete
-- @@
DROP TRIGGER trg_snapshot_insert_writing_same_origin
-- @@
DROP TRIGGER trg_snapshot_only_finalize
-- @@
DROP TRIGGER trg_snapshot_no_delete
-- @@
DROP TRIGGER trg_schema_migration_no_update
-- @@
DROP TRIGGER trg_schema_migration_no_delete
-- @@
DROP TRIGGER trg_extraction_run_insert_only_writing
-- @@
DROP TRIGGER trg_extraction_run_no_update
-- @@
DROP TRIGGER trg_extraction_run_no_delete
-- @@
DROP TRIGGER trg_run_provider_insert_only_writing
-- @@
DROP TRIGGER trg_run_provider_no_update
-- @@
DROP TRIGGER trg_run_provider_no_delete
-- @@
DROP TRIGGER trg_raw_artifact_insert_only_writing
-- @@
DROP TRIGGER trg_raw_artifact_no_update
-- @@
DROP TRIGGER trg_raw_artifact_no_delete
-- @@
DROP TRIGGER trg_evidence_insert_only_writing
-- @@
DROP TRIGGER trg_evidence_no_update
-- @@
DROP TRIGGER trg_evidence_no_delete
-- @@
DROP TRIGGER trg_evidence_column_insert_only_writing
-- @@
DROP TRIGGER trg_evidence_column_no_update
-- @@
DROP TRIGGER trg_evidence_column_no_delete
-- @@
DROP TRIGGER trg_evidence_source_insert_only_writing
-- @@
DROP TRIGGER trg_evidence_source_no_update
-- @@
DROP TRIGGER trg_evidence_source_no_delete
-- @@
DROP TRIGGER trg_profile_insert_only_writing
-- @@
DROP TRIGGER trg_profile_no_update
-- @@
DROP TRIGGER trg_profile_no_delete
-- @@
DROP TRIGGER trg_profile_allowed_library_insert_only_writing
-- @@
DROP TRIGGER trg_profile_allowed_library_no_update
-- @@
DROP TRIGGER trg_profile_allowed_library_no_delete
-- @@
DROP TRIGGER trg_expected_identifier_insert_only_writing
-- @@
DROP TRIGGER trg_expected_identifier_no_update
-- @@
DROP TRIGGER trg_expected_identifier_no_delete
-- @@
DROP TRIGGER trg_observed_identifier_insert_only_writing
-- @@
DROP TRIGGER trg_observed_identifier_no_update
-- @@
DROP TRIGGER trg_observed_identifier_no_delete
-- @@
DROP TRIGGER trg_identity_finding_insert_only_writing
-- @@
DROP TRIGGER trg_identity_finding_no_update
-- @@
DROP TRIGGER trg_identity_finding_no_delete
-- @@
DROP TRIGGER trg_ptf_group_insert_only_writing
-- @@
DROP TRIGGER trg_ptf_group_no_update
-- @@
DROP TRIGGER trg_ptf_group_no_delete
-- @@
DROP TRIGGER trg_system_profile_evidence_insert_only_writing
-- @@
DROP TRIGGER trg_system_profile_evidence_no_update
-- @@
DROP TRIGGER trg_system_profile_evidence_no_delete
-- @@
DROP TRIGGER trg_capability_insert_only_writing
-- @@
DROP TRIGGER trg_capability_no_update
-- @@
DROP TRIGGER trg_capability_no_delete
-- @@
DROP TRIGGER trg_capability_evidence_insert_only_writing
-- @@
DROP TRIGGER trg_capability_evidence_no_update
-- @@
DROP TRIGGER trg_capability_evidence_no_delete
-- @@
DROP TRIGGER trg_assumption_insert_only_writing
-- @@
DROP TRIGGER trg_assumption_no_update
-- @@
DROP TRIGGER trg_assumption_no_delete
-- @@
DROP TRIGGER trg_extraction_step_insert_only_writing
-- @@
DROP TRIGGER trg_extraction_step_no_update
-- @@
DROP TRIGGER trg_extraction_step_no_delete
-- @@
DROP TRIGGER trg_step_parameter_insert_only_writing
-- @@
DROP TRIGGER trg_step_parameter_no_update
-- @@
DROP TRIGGER trg_step_parameter_no_delete
-- @@
DROP TRIGGER trg_step_assumption_insert_only_writing
-- @@
DROP TRIGGER trg_step_assumption_no_update
-- @@
DROP TRIGGER trg_step_assumption_no_delete
-- @@
DROP TRIGGER trg_step_warning_insert_only_writing
-- @@
DROP TRIGGER trg_step_warning_no_update
-- @@
DROP TRIGGER trg_step_warning_no_delete
-- @@
DROP TRIGGER trg_coverage_record_insert_only_writing
-- @@
DROP TRIGGER trg_coverage_record_no_update
-- @@
DROP TRIGGER trg_coverage_record_no_delete
-- @@
DROP TRIGGER trg_coverage_child_insert_only_writing
-- @@
DROP TRIGGER trg_coverage_child_no_update
-- @@
DROP TRIGGER trg_coverage_child_no_delete
-- @@
DROP TRIGGER trg_object_observation_insert_only_writing
-- @@
DROP TRIGGER trg_object_observation_no_update
-- @@
DROP TRIGGER trg_object_observation_no_delete
-- @@
DROP TRIGGER trg_object_attribute_insert_only_writing
-- @@
DROP TRIGGER trg_object_attribute_no_update
-- @@
DROP TRIGGER trg_object_attribute_no_delete
-- @@
DROP TRIGGER trg_diagnostic_insert_only_writing
-- @@
DROP TRIGGER trg_diagnostic_no_update
-- @@
DROP TRIGGER trg_diagnostic_no_delete
-- @@
CREATE TABLE snapshot_new (
    snapshot_id     TEXT PRIMARY KEY,
    state           TEXT NOT NULL CHECK (state IN ('WRITING', 'FINALIZED')),
    data_origin     TEXT NOT NULL CHECK (data_origin IN ('SYNTHETIC', 'REAL')),
    content_model   TEXT NOT NULL CHECK (content_model IN ('I1-B1', 'I1-B2')),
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
SELECT snapshot_id, state, data_origin, 'I1-B1', content_hash, manifest_hash, manifest_json,
    canon_rule, manifest_rule, identity_status, has_system_profile, release_raw, job_ccsid_raw FROM snapshot
-- @@
DROP TABLE snapshot
-- @@
ALTER TABLE snapshot_new RENAME TO snapshot
-- @@
ALTER TABLE extraction_step ADD COLUMN object_type_selection TEXT
-- @@
ALTER TABLE coverage_record ADD COLUMN object_type_selection TEXT
-- @@
ALTER TABLE evidence ADD COLUMN declared_by TEXT
-- @@
ALTER TABLE evidence ADD COLUMN declared_at TEXT
-- @@
ALTER TABLE object_observation ADD COLUMN creation_attribute TEXT
-- @@
CREATE TABLE step_object_type (
    snapshot_id  TEXT NOT NULL,
    step_ordinal INTEGER NOT NULL,
    object_type  TEXT NOT NULL,
    PRIMARY KEY (snapshot_id, step_ordinal, object_type),
    FOREIGN KEY (snapshot_id, step_ordinal) REFERENCES extraction_step (snapshot_id, ordinal)
)
-- @@
CREATE TABLE coverage_object_type (
    snapshot_id      TEXT NOT NULL,
    coverage_ordinal INTEGER NOT NULL,
    object_type      TEXT NOT NULL,
    PRIMARY KEY (snapshot_id, coverage_ordinal, object_type),
    FOREIGN KEY (snapshot_id, coverage_ordinal) REFERENCES coverage_record (snapshot_id, ordinal)
)
-- @@
CREATE TABLE capability_assumption (
    snapshot_id   TEXT NOT NULL,
    name          TEXT NOT NULL,
    assumption_id TEXT NOT NULL,
    PRIMARY KEY (snapshot_id, name, assumption_id),
    FOREIGN KEY (snapshot_id, name) REFERENCES capability (snapshot_id, name),
    FOREIGN KEY (snapshot_id, assumption_id) REFERENCES assumption (snapshot_id, assumption_id)
)
-- @@
CREATE TABLE observed_identifier_assumption (
    snapshot_id        TEXT NOT NULL,
    identifier_ordinal INTEGER NOT NULL,
    assumption_id      TEXT NOT NULL,
    PRIMARY KEY (snapshot_id, identifier_ordinal, assumption_id),
    FOREIGN KEY (snapshot_id, identifier_ordinal) REFERENCES observed_identifier (snapshot_id, ordinal),
    FOREIGN KEY (snapshot_id, assumption_id) REFERENCES assumption (snapshot_id, assumption_id)
)
-- @@
CREATE UNIQUE INDEX ux_coverage_record_step ON coverage_record (snapshot_id, step_ordinal) WHERE basis = 'STEP'
-- @@
CREATE UNIQUE INDEX ux_coverage_record_aggregate ON coverage_record
    (snapshot_id, scope_kind, COALESCE(scope_library, ''), capability) WHERE basis = 'AGGREGATE'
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
WHEN NEW.state <> 'WRITING' OR NEW.content_model <> 'I1-B2'
  OR NEW.data_origin IS NOT (SELECT value FROM database_info WHERE key = 'data_origin')
BEGIN SELECT RAISE(ABORT, 'B5.4/D-5: un snapshot novo entra en WRITING, co modelo actual e coa orixe da base de datos'); END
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
