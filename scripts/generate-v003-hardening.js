// Xera src/backend/ibmi-persistence-sqlite/src/main/resources/db/migration/V003__b_prime_hardening.sql
// (Etapa B′: G-1, G-2, G-4, PD-7, PD-9, PD-12, E9, E10, INV-COV-1, INV-EV-6, INV-OI-4).
//
// Só se executa ao crear a migración. Unha vez aplicada en calquera base de datos, V003 non se modifica:
// os cambios van nunha migración nova. V002 e o seu xerador (generate-immutability-triggers.js) non se tocan.
//
// Uso: node scripts/generate-v003-hardening.js > <ruta de V003>
'use strict';

// Triggers creados por V002, que se eliminan para reconstruír a táboa snapshot e se substitúen polo conxunto novo.
const v002Children = [
  'extraction_run', 'run_provider', 'raw_artifact', 'evidence', 'evidence_column', 'evidence_source',
  'profile', 'profile_allowed_library', 'expected_identifier', 'observed_identifier', 'identity_finding',
  'ptf_group', 'system_profile_evidence', 'capability', 'capability_evidence', 'assumption',
  'extraction_step', 'step_parameter', 'step_assumption', 'step_warning', 'coverage_record', 'coverage_child',
  'object_observation', 'object_attribute', 'diagnostic',
];
const v002Triggers = [
  'trg_database_info_no_update', 'trg_database_info_no_delete', 'trg_snapshot_insert_writing_same_origin',
  'trg_snapshot_only_finalize', 'trg_snapshot_no_delete', 'trg_schema_migration_no_update',
  'trg_schema_migration_no_delete',
];
for (const t of v002Children) {
  v002Triggers.push(`trg_${t}_insert_only_writing`, `trg_${t}_no_update`, `trg_${t}_no_delete`);
}

// Claves únicas (primarias e UNIQUE) de cada táboa con datos de snapshot. Para cada unha xérase un trigger que
// impide que INSERT OR REPLACE (ou REPLACE INTO) borre unha fila existente para facer sitio á nova.
const keys = {
  extraction_run: [['snapshot_id'], ['run_id']],
  run_provider: [['snapshot_id', 'provider_id']],
  raw_artifact: [['snapshot_id', 'hash']],
  evidence: [['snapshot_id', 'evidence_id']],
  evidence_column: [['snapshot_id', 'evidence_id', 'ordinal']],
  evidence_source: [['snapshot_id', 'evidence_id', 'source_evidence_id']],
  profile: [['snapshot_id']],
  profile_allowed_library: [['snapshot_id', 'library']],
  expected_identifier: [['snapshot_id', 'ordinal'], ['snapshot_id', 'type']],
  observed_identifier: [['snapshot_id', 'ordinal']],
  identity_finding: [['snapshot_id', 'ordinal']],
  ptf_group: [['snapshot_id', 'group_id']],
  system_profile_evidence: [['snapshot_id', 'evidence_id']],
  capability: [['snapshot_id', 'name']],
  capability_evidence: [['snapshot_id', 'name', 'evidence_id']],
  assumption: [['snapshot_id', 'assumption_id']],
  extraction_step: [['snapshot_id', 'ordinal']],
  step_parameter: [['snapshot_id', 'step_ordinal', 'key']],
  step_assumption: [['snapshot_id', 'step_ordinal', 'assumption_id']],
  step_warning: [['snapshot_id', 'step_ordinal', 'ordinal']],
  coverage_record: [['snapshot_id', 'ordinal']],
  coverage_child: [['snapshot_id', 'coverage_ordinal', 'child_scope_kind', 'child_library']],
  object_observation: [['snapshot_id', 'step_ordinal', 'row_index']],
  object_attribute: [['snapshot_id', 'step_ordinal', 'row_index', 'column_name']],
  diagnostic: [['snapshot_id', 'diagnostic_id']],
  step_object_type: [['snapshot_id', 'step_ordinal', 'object_type']],
  coverage_object_type: [['snapshot_id', 'coverage_ordinal', 'object_type']],
  capability_assumption: [['snapshot_id', 'name', 'assumption_id']],
  observed_identifier_assumption: [['snapshot_id', 'identifier_ordinal', 'assumption_id']],
};

const out = [];
const stmt = (s) => { out.push(s.trim()); out.push('-- @@'); };
const abort = (msg) => `BEGIN SELECT RAISE(ABORT, '${msg}'); END`;

out.push('-- @foreign-keys-off');
out.push('-- V003: endurecemento da Etapa B′. XERADO por scripts/generate-v003-hardening.js. Non editar a man.');
out.push('-- Require claves foráneas desactivadas durante a migración (reconstrución da táboa snapshot segundo o');
out.push('-- procedemento documentado de SQLite). MigrationRunner desactívaas, executa PRAGMA foreign_key_check antes');
out.push('-- do commit e volve activalas. Os datos existentes consérvanse: os snapshots previos quedan co modelo I1-B1.');
out.push('');

// 1. Eliminar os triggers de V002.
for (const t of v002Triggers) stmt(`DROP TRIGGER ${t}`);

// 2. Reconstruír snapshot: estado de identidade UNCONFIRMED (G-3) e versión do modelo de contido.
stmt(`CREATE TABLE snapshot_new (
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
)`);
stmt(`INSERT INTO snapshot_new (snapshot_id, state, data_origin, content_model, content_hash, manifest_hash, manifest_json,
    canon_rule, manifest_rule, identity_status, has_system_profile, release_raw, job_ccsid_raw)
SELECT snapshot_id, state, data_origin, 'I1-B1', content_hash, manifest_hash, manifest_json,
    canon_rule, manifest_rule, identity_status, has_system_profile, release_raw, job_ccsid_raw FROM snapshot`);
stmt('DROP TABLE snapshot');
stmt('ALTER TABLE snapshot_new RENAME TO snapshot');

// 3. Columnas novas (nulas nos datos previos).
stmt('ALTER TABLE extraction_step ADD COLUMN object_type_selection TEXT');
stmt('ALTER TABLE coverage_record ADD COLUMN object_type_selection TEXT');
stmt('ALTER TABLE evidence ADD COLUMN declared_by TEXT');
stmt('ALTER TABLE evidence ADD COLUMN declared_at TEXT');
stmt('ALTER TABLE object_observation ADD COLUMN creation_attribute TEXT');

// 4. Táboas novas.
stmt(`CREATE TABLE step_object_type (
    snapshot_id  TEXT NOT NULL,
    step_ordinal INTEGER NOT NULL,
    object_type  TEXT NOT NULL,
    PRIMARY KEY (snapshot_id, step_ordinal, object_type),
    FOREIGN KEY (snapshot_id, step_ordinal) REFERENCES extraction_step (snapshot_id, ordinal)
)`);
stmt(`CREATE TABLE coverage_object_type (
    snapshot_id      TEXT NOT NULL,
    coverage_ordinal INTEGER NOT NULL,
    object_type      TEXT NOT NULL,
    PRIMARY KEY (snapshot_id, coverage_ordinal, object_type),
    FOREIGN KEY (snapshot_id, coverage_ordinal) REFERENCES coverage_record (snapshot_id, ordinal)
)`);
stmt(`CREATE TABLE capability_assumption (
    snapshot_id   TEXT NOT NULL,
    name          TEXT NOT NULL,
    assumption_id TEXT NOT NULL,
    PRIMARY KEY (snapshot_id, name, assumption_id),
    FOREIGN KEY (snapshot_id, name) REFERENCES capability (snapshot_id, name),
    FOREIGN KEY (snapshot_id, assumption_id) REFERENCES assumption (snapshot_id, assumption_id)
)`);
stmt(`CREATE TABLE observed_identifier_assumption (
    snapshot_id        TEXT NOT NULL,
    identifier_ordinal INTEGER NOT NULL,
    assumption_id      TEXT NOT NULL,
    PRIMARY KEY (snapshot_id, identifier_ordinal, assumption_id),
    FOREIGN KEY (snapshot_id, identifier_ordinal) REFERENCES observed_identifier (snapshot_id, ordinal),
    FOREIGN KEY (snapshot_id, assumption_id) REFERENCES assumption (snapshot_id, assumption_id)
)`);

// 5. INV-COV-1 e INV-COV-2 na base de datos: un único rexistro STEP por paso e un único agregado por ámbito.
stmt(`CREATE UNIQUE INDEX ux_coverage_record_step ON coverage_record (snapshot_id, step_ordinal) WHERE basis = 'STEP'`);
stmt(`CREATE UNIQUE INDEX ux_coverage_record_aggregate ON coverage_record
    (snapshot_id, scope_kind, COALESCE(scope_library, ''), capability) WHERE basis = 'AGGREGATE'`);

// 6. G-2 e orixe: database_info é unha única fila escrita ao crear a base de datos.
stmt(`CREATE TRIGGER trg_database_info_insert_once BEFORE INSERT ON database_info
WHEN EXISTS (SELECT 1 FROM database_info) OR NEW.key <> 'data_origin'
${abort('D-5/G-2: a orixe da base de datos só se escribe unha vez')}`);
stmt(`CREATE TRIGGER trg_database_info_no_update BEFORE UPDATE ON database_info
${abort('D-5: a orixe da base de datos é inmutable')}`);
stmt(`CREATE TRIGGER trg_database_info_no_delete BEFORE DELETE ON database_info
${abort('D-5: a orixe da base de datos é inmutable')}`);

// Migracións aplicadas.
stmt(`CREATE TRIGGER trg_schema_migration_no_replace BEFORE INSERT ON schema_migration
WHEN EXISTS (SELECT 1 FROM schema_migration WHERE version = NEW.version)
${abort('as migracións aplicadas son inmutables')}`);
stmt(`CREATE TRIGGER trg_schema_migration_no_update BEFORE UPDATE ON schema_migration
${abort('as migracións aplicadas son inmutables')}`);
stmt(`CREATE TRIGGER trg_schema_migration_no_delete BEFORE DELETE ON schema_migration
${abort('as migracións aplicadas son inmutables')}`);

// 7. G-1 e B5.4: snapshot.
stmt(`CREATE TRIGGER trg_snapshot_no_replace BEFORE INSERT ON snapshot
WHEN EXISTS (SELECT 1 FROM snapshot WHERE snapshot_id = NEW.snapshot_id)
${abort('B5.4/G-1: un snapshot existente non se substitúe')}`);
stmt(`CREATE TRIGGER trg_snapshot_insert_writing_same_origin BEFORE INSERT ON snapshot
WHEN NEW.state <> 'WRITING' OR NEW.content_model <> 'I1-B2'
  OR NEW.data_origin IS NOT (SELECT value FROM database_info WHERE key = 'data_origin')
${abort('B5.4/D-5: un snapshot novo entra en WRITING, co modelo actual e coa orixe da base de datos')}`);
stmt(`CREATE TRIGGER trg_snapshot_only_finalize BEFORE UPDATE ON snapshot
WHEN OLD.state <> 'WRITING' OR NEW.state <> 'FINALIZED'
  OR NEW.snapshot_id IS NOT OLD.snapshot_id OR NEW.data_origin IS NOT OLD.data_origin
  OR NEW.content_model IS NOT OLD.content_model
  OR NEW.content_hash IS NOT OLD.content_hash OR NEW.manifest_hash IS NOT OLD.manifest_hash
  OR NEW.manifest_json IS NOT OLD.manifest_json OR NEW.canon_rule IS NOT OLD.canon_rule
  OR NEW.manifest_rule IS NOT OLD.manifest_rule OR NEW.identity_status IS NOT OLD.identity_status
  OR NEW.has_system_profile IS NOT OLD.has_system_profile OR NEW.release_raw IS NOT OLD.release_raw
  OR NEW.job_ccsid_raw IS NOT OLD.job_ccsid_raw
${abort('B5.4: snapshot finalizado e inmutable')}`);
stmt(`CREATE TRIGGER trg_snapshot_no_delete BEFORE DELETE ON snapshot
${abort('B5.4: un snapshot non se borra')}`);

// 8. Táboas fillas: inmutabilidade e protección contra REPLACE.
for (const t of Object.keys(keys)) {
  stmt(`CREATE TRIGGER trg_${t}_insert_only_writing BEFORE INSERT ON ${t}
WHEN (SELECT state FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'WRITING'
${abort('B5.4: só se engaden filas a un snapshot en WRITING')}`);
  stmt(`CREATE TRIGGER trg_${t}_no_update BEFORE UPDATE ON ${t}
${abort('B5.4: as filas dun snapshot non se modifican')}`);
  stmt(`CREATE TRIGGER trg_${t}_no_delete BEFORE DELETE ON ${t}
${abort('B5.4: as filas dun snapshot non se borran')}`);
  keys[t].forEach((cols, i) => {
    const cond = cols.map((c) => `${c} = NEW.${c}`).join(' AND ');
    stmt(`CREATE TRIGGER trg_${t}_no_replace_${i + 1} BEFORE INSERT ON ${t}
WHEN EXISTS (SELECT 1 FROM ${t} WHERE ${cond})
${abort('G-1: unha fila existente non se substitúe (' + cols.join(', ') + ')')}`);
  });
}
stmt(`CREATE TRIGGER trg_coverage_record_no_replace_step BEFORE INSERT ON coverage_record
WHEN NEW.basis = 'STEP' AND EXISTS (SELECT 1 FROM coverage_record
    WHERE snapshot_id = NEW.snapshot_id AND basis = 'STEP' AND step_ordinal = NEW.step_ordinal)
${abort('INV-COV-1: un paso só ten un rexistro de cobertura')}`);
stmt(`CREATE TRIGGER trg_coverage_record_no_replace_aggregate BEFORE INSERT ON coverage_record
WHEN NEW.basis = 'AGGREGATE' AND EXISTS (SELECT 1 FROM coverage_record
    WHERE snapshot_id = NEW.snapshot_id AND basis = 'AGGREGATE' AND scope_kind = NEW.scope_kind
      AND COALESCE(scope_library, '') = COALESCE(NEW.scope_library, '') AND capability = NEW.capability)
${abort('INV-COV-2: un único agregado por ámbito e capacidade')}`);

// 9. Invariantes de dominio tamén en SQLite (aplícanse ás filas novas; as previas son FINALIZED e non admiten cambios).
stmt(`CREATE TRIGGER trg_extraction_step_e9 BEFORE INSERT ON extraction_step
WHEN NEW.sql_state GLOB '01*' AND NEW.outcome = 'COMPLETED'
${abort('E9: un SQLSTATE de clase 01 non pode clasificarse como COMPLETED')}`);
stmt(`CREATE TRIGGER trg_extraction_step_types BEFORE INSERT ON extraction_step
WHEN (NEW.capability = 'OBJECT_INVENTORY') <> (NEW.object_type_selection IS NOT NULL)
  OR NEW.object_type_selection NOT IN ('ALL', 'LIST')
${abort('G-4: as listaxes de obxectos, e só elas, declaran os tipos pedidos')}`);
stmt(`CREATE TRIGGER trg_extraction_step_library_allowed BEFORE INSERT ON extraction_step
WHEN NEW.scope_kind = 'LIBRARY'
  AND NOT EXISTS (SELECT 1 FROM profile_allowed_library WHERE snapshot_id = NEW.snapshot_id AND library = NEW.scope_library)
  AND NOT (NEW.execution_kind = 'NOT_ATTEMPTED' AND NEW.not_attempted_reason = 'POLICY')
${abort('E10/B2.2-5: unha biblioteca non permitida só pode quedar sen intentar por POLICY')}`);
stmt(`CREATE TRIGGER trg_extraction_step_policy_real BEFORE INSERT ON extraction_step
WHEN NEW.not_attempted_reason = 'POLICY' AND (NEW.scope_kind <> 'LIBRARY'
  OR EXISTS (SELECT 1 FROM profile_allowed_library WHERE snapshot_id = NEW.snapshot_id AND library = NEW.scope_library))
${abort('INV-COV-4: POLICY só se a configuración do perfil exclúe a biblioteca')}`);
stmt(`CREATE TRIGGER trg_step_object_type_list BEFORE INSERT ON step_object_type
WHEN (SELECT object_type_selection FROM extraction_step WHERE snapshot_id = NEW.snapshot_id AND ordinal = NEW.step_ordinal) IS NOT 'LIST'
${abort('G-4: só unha selección LIST enumera tipos')}`);
stmt(`CREATE TRIGGER trg_coverage_record_types BEFORE INSERT ON coverage_record
WHEN (NEW.capability = 'OBJECT_INVENTORY') <> (NEW.object_type_selection IS NOT NULL)
  OR NEW.object_type_selection NOT IN ('ALL', 'LIST')
${abort('G-4: a cobertura dun inventario de obxectos indica os tipos cubertos')}`);
stmt(`CREATE TRIGGER trg_coverage_object_type_list BEFORE INSERT ON coverage_object_type
WHEN (SELECT object_type_selection FROM coverage_record WHERE snapshot_id = NEW.snapshot_id AND ordinal = NEW.coverage_ordinal) IS NOT 'LIST'
${abort('G-4: só unha selección LIST enumera tipos')}`);
stmt(`CREATE TRIGGER trg_step_warning_not_completed BEFORE INSERT ON step_warning
WHEN (SELECT outcome FROM extraction_step WHERE snapshot_id = NEW.snapshot_id AND ordinal = NEW.step_ordinal) = 'COMPLETED'
${abort('INV-COV-3: un paso COMPLETED non ten avisos')}`);
stmt(`CREATE TRIGGER trg_evidence_declaration BEFORE INSERT ON evidence
WHEN (NEW.preservation = 'DECLARED' AND NEW.kind <> 'HUMAN_DECLARATION')
  OR (NEW.kind = 'HUMAN_DECLARATION' AND (NEW.declared_by IS NULL OR NEW.declared_at IS NULL OR NEW.declaration_text IS NULL))
  OR (NEW.kind <> 'HUMAN_DECLARATION' AND (NEW.declared_by IS NOT NULL OR NEW.declared_at IS NOT NULL OR NEW.declaration_text IS NOT NULL))
${abort('INV-EV-1/PD-7: só unha HUMAN_DECLARATION é DECLARED e leva texto, declarante e data')}`);
stmt(`CREATE TRIGGER trg_evidence_locator BEFORE INSERT ON evidence
WHEN (NEW.kind IN ('CATALOG_ROW', 'COMMAND_OUTPUT') AND NOT EXISTS (SELECT 1 FROM extraction_step
        WHERE snapshot_id = NEW.snapshot_id AND ordinal = NEW.locator_step AND execution_kind = 'EXECUTED'
          AND artifact_hash = NEW.artifact_hash))
  OR (NEW.kind IN ('HUMAN_DECLARATION', 'DERIVED') AND NEW.locator_step IS NOT NULL)
${abort('INV-EV-6: a evidencia localízase nun paso executado co mesmo artefacto')}`);
stmt(`CREATE TRIGGER trg_object_observation_creation BEFORE INSERT ON object_observation
WHEN NEW.incarnation_kind = 'KNOWN' AND NEW.creation_attribute IS NULL
${abort('INV-OI-4: unha encarnación coñecida indica a columna da súa data')}`);
stmt(`CREATE TRIGGER trg_object_attribute_creation BEFORE INSERT ON object_attribute
WHEN NEW.column_name IS (SELECT creation_attribute FROM object_observation
        WHERE snapshot_id = NEW.snapshot_id AND step_ordinal = NEW.step_ordinal AND row_index = NEW.row_index)
  AND (((SELECT incarnation_kind FROM object_observation
          WHERE snapshot_id = NEW.snapshot_id AND step_ordinal = NEW.step_ordinal AND row_index = NEW.row_index) = 'KNOWN'
        AND NOT (NEW.value_kind = 'PRESENT' AND NEW.raw_value IS (SELECT created_raw FROM object_observation
          WHERE snapshot_id = NEW.snapshot_id AND step_ordinal = NEW.step_ordinal AND row_index = NEW.row_index)))
    OR ((SELECT incarnation_kind FROM object_observation
          WHERE snapshot_id = NEW.snapshot_id AND step_ordinal = NEW.step_ordinal AND row_index = NEW.row_index) = 'UNKNOWN'
        AND NEW.value_kind = 'PRESENT'))
${abort('INV-OI-4: o estado da encarnación non corresponde ao valor da columna de data')}`);
stmt(`CREATE TRIGGER trg_assumption_prefix BEFORE INSERT ON assumption
WHEN NEW.assumption_id NOT GLOB 'PV-*'
${abort('B4.12: os supostos levan o prefixo PV- (sensible a maiúsculas)')}`);
stmt(`CREATE TRIGGER trg_capability_no_policy BEFORE INSERT ON capability
WHEN NEW.state = 'UNAVAILABLE_BY_POLICY' OR NEW.policy_rule IS NOT NULL
${abort('PD-9: non hai política formal de capacidades en I-1')}`);

// Elimina o último separador.
if (out[out.length - 1] === '-- @@') out.pop();
process.stdout.write(out.join('\n') + '\n');
