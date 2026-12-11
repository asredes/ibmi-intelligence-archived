-- V002: triggers de inmutabilidade (B5.4) e de orixe única (D-5).
-- XERADO por scripts/generate-immutability-triggers.js. Non editar a man.
-- Regras: as filas dun snapshot só se insiren mentres está en WRITING; nunca se actualizan nin se borran.
-- O snapshot só pasa de WRITING a FINALIZED, sen cambiar outros campos, e nunca se borra.

CREATE TRIGGER trg_database_info_no_update BEFORE UPDATE ON database_info
BEGIN SELECT RAISE(ABORT, 'D-5: a orixe da base de datos é inmutable'); END
-- @@
CREATE TRIGGER trg_database_info_no_delete BEFORE DELETE ON database_info
BEGIN SELECT RAISE(ABORT, 'D-5: a orixe da base de datos é inmutable'); END
-- @@
CREATE TRIGGER trg_snapshot_insert_writing_same_origin BEFORE INSERT ON snapshot
WHEN NEW.state <> 'WRITING'
  OR NEW.data_origin IS NOT (SELECT value FROM database_info WHERE key = 'data_origin')
BEGIN SELECT RAISE(ABORT, 'B5.4/D-5: un snapshot entra en WRITING e coa orixe da base de datos'); END
-- @@
CREATE TRIGGER trg_snapshot_only_finalize BEFORE UPDATE ON snapshot
WHEN OLD.state <> 'WRITING' OR NEW.state <> 'FINALIZED'
  OR NEW.snapshot_id IS NOT OLD.snapshot_id OR NEW.data_origin IS NOT OLD.data_origin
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
CREATE TRIGGER trg_schema_migration_no_update BEFORE UPDATE ON schema_migration
BEGIN SELECT RAISE(ABORT, 'as migracións aplicadas son inmutables'); END
-- @@
CREATE TRIGGER trg_schema_migration_no_delete BEFORE DELETE ON schema_migration
BEGIN SELECT RAISE(ABORT, 'as migracións aplicadas son inmutables'); END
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
CREATE TRIGGER trg_diagnostic_insert_only_writing BEFORE INSERT ON diagnostic
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END
-- @@
CREATE TRIGGER trg_diagnostic_no_update BEFORE UPDATE ON diagnostic
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END
-- @@
CREATE TRIGGER trg_diagnostic_no_delete BEFORE DELETE ON diagnostic
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END
