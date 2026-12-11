// Xera src/backend/ibmi-persistence-sqlite/src/main/resources/db/migration/V002__immutability_triggers.sql
// (B5.4: un snapshot finalizado non se modifica; D-5: non se mesturan orixes).
//
// Só se executa ao crear a migración. Unha vez aplicada en calquera base de datos, V002 non se modifica:
// os cambios van nunha migración nova. O test ImmutabilityTriggerCoverageTest comproba que toda táboa con
// snapshot_id ten os seus triggers, para que unha táboa futura non quede sen protección.
//
// Uso: node scripts/generate-immutability-triggers.js > <ruta de V002>
'use strict';
const childTables = [
  'extraction_run', 'run_provider', 'raw_artifact', 'evidence', 'evidence_column', 'evidence_source',
  'profile', 'profile_allowed_library', 'expected_identifier', 'observed_identifier', 'identity_finding',
  'ptf_group', 'system_profile_evidence', 'capability', 'capability_evidence', 'assumption',
  'extraction_step', 'step_parameter', 'step_assumption', 'step_warning', 'coverage_record', 'coverage_child',
  'object_observation', 'object_attribute', 'diagnostic',
];
const out = [];
const push = (s) => out.push(s.trim());
out.push('-- V002: triggers de inmutabilidade (B5.4) e de orixe única (D-5).');
out.push('-- XERADO por scripts/generate-immutability-triggers.js. Non editar a man.');
out.push('-- Regras: as filas dun snapshot só se insiren mentres está en WRITING; nunca se actualizan nin se borran.');
out.push('-- O snapshot só pasa de WRITING a FINALIZED, sen cambiar outros campos, e nunca se borra.');
out.push('');
push(`CREATE TRIGGER trg_database_info_no_update BEFORE UPDATE ON database_info
BEGIN SELECT RAISE(ABORT, 'D-5: a orixe da base de datos é inmutable'); END`);
out.push('-- @@');
push(`CREATE TRIGGER trg_database_info_no_delete BEFORE DELETE ON database_info
BEGIN SELECT RAISE(ABORT, 'D-5: a orixe da base de datos é inmutable'); END`);
out.push('-- @@');
push(`CREATE TRIGGER trg_snapshot_insert_writing_same_origin BEFORE INSERT ON snapshot
WHEN NEW.state <> 'WRITING'
  OR NEW.data_origin IS NOT (SELECT value FROM database_info WHERE key = 'data_origin')
BEGIN SELECT RAISE(ABORT, 'B5.4/D-5: un snapshot entra en WRITING e coa orixe da base de datos'); END`);
out.push('-- @@');
push(`CREATE TRIGGER trg_snapshot_only_finalize BEFORE UPDATE ON snapshot
WHEN OLD.state <> 'WRITING' OR NEW.state <> 'FINALIZED'
  OR NEW.snapshot_id IS NOT OLD.snapshot_id OR NEW.data_origin IS NOT OLD.data_origin
  OR NEW.content_hash IS NOT OLD.content_hash OR NEW.manifest_hash IS NOT OLD.manifest_hash
  OR NEW.manifest_json IS NOT OLD.manifest_json OR NEW.canon_rule IS NOT OLD.canon_rule
  OR NEW.manifest_rule IS NOT OLD.manifest_rule OR NEW.identity_status IS NOT OLD.identity_status
  OR NEW.has_system_profile IS NOT OLD.has_system_profile OR NEW.release_raw IS NOT OLD.release_raw
  OR NEW.job_ccsid_raw IS NOT OLD.job_ccsid_raw
BEGIN SELECT RAISE(ABORT, 'B5.4: snapshot finalizado e inmutable'); END`);
out.push('-- @@');
push(`CREATE TRIGGER trg_snapshot_no_delete BEFORE DELETE ON snapshot
BEGIN SELECT RAISE(ABORT, 'B5.4: un snapshot non se borra'); END`);
out.push('-- @@');
push(`CREATE TRIGGER trg_schema_migration_no_update BEFORE UPDATE ON schema_migration
BEGIN SELECT RAISE(ABORT, 'as migracións aplicadas son inmutables'); END`);
out.push('-- @@');
push(`CREATE TRIGGER trg_schema_migration_no_delete BEFORE DELETE ON schema_migration
BEGIN SELECT RAISE(ABORT, 'as migracións aplicadas son inmutables'); END`);
for (const t of childTables) {
  out.push('-- @@');
  push(`CREATE TRIGGER trg_${t}_insert_only_writing BEFORE INSERT ON ${t}
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
BEGIN SELECT RAISE(ABORT, 'B5.4: só se engaden filas a un snapshot en WRITING'); END`);
  out.push('-- @@');
  push(`CREATE TRIGGER trg_${t}_no_update BEFORE UPDATE ON ${t}
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se modifican'); END`);
  out.push('-- @@');
  push(`CREATE TRIGGER trg_${t}_no_delete BEFORE DELETE ON ${t}
BEGIN SELECT RAISE(ABORT, 'B5.4: as filas dun snapshot non se borran'); END`);
}
process.stdout.write(out.join('\n') + '\n');
