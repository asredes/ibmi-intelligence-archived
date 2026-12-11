// Xera src/backend/ibmi-persistence-sqlite/src/main/resources/db/migration/V004__i1_b3_persistence.sql
// (C5c: persistencia do modelo de contido I1-B3). DATOS SINTÉTICOS: non hai ningunha conexión a IBM i.
//
// Como en V003, reconstrúense táboas (snapshot e extraction_step) coas claves foráneas desactivadas. SQLite non
// permite renomear unha táboa mentres hai triggers que apuntan a unha táboa borrada, así que primeiro se eliminan
// TODOS os triggers vixentes e ao final vólvense crear. Os triggers vixentes son exactamente os que crea V003 (V003
// eliminou todos os de V002); este xerador lelos do ficheiro V003, que non cambia (o seu checksum está rexistrado),
// e reprodúceos co mesmo texto. Só se substitúe trg_snapshot_insert_writing_same_origin (modelos escribibles).
//
// Unha vez aplicada en calquera base de datos, V004 non se modifica: os cambios van nunha migración nova.
//
// Uso:
//   node scripts/generate-v004-i1b3.js            escribe o SQL na saída estándar
//   node scripts/generate-v004-i1b3.js --write    escribe o ficheiro V004
//   node scripts/generate-v004-i1b3.js --check    comproba que o ficheiro V004 é o que xera este script (non escribe)
'use strict';
const fs = require('fs');
const path = require('path');

const MIGRATIONS = path.join(__dirname, '..', 'src', 'backend', 'ibmi-persistence-sqlite', 'src', 'main', 'resources',
  'db', 'migration');
const V003 = path.join(MIGRATIONS, 'V003__b_prime_hardening.sql');
const V004_NAME = 'V004__i1_b3_persistence.sql';
const V004 = path.join(MIGRATIONS, V004_NAME);
const SEPARATOR = '-- @@';

// Normalízanse os finais de liña igual que MigrationRunner, para non depender do checkout (CRLF/LF).
const readText = (f) => fs.readFileSync(f, 'utf8').replace(/\r\n/g, '\n');

/** Sentenzas dunha migración, sen as liñas de comentario iniciais (mesma separación que MigrationRunner). */
function statements(text) {
  const out = [];
  let current = [];
  const flush = () => {
    const lines = current.filter((l) => !(l.trim().startsWith('--') || l.trim() === ''));
    if (lines.length > 0) {
      // Consérvase o texto desde a primeira liña que non é comentario, tal como está no ficheiro.
      const first = current.findIndex((l) => !(l.trim().startsWith('--') || l.trim() === ''));
      out.push(current.slice(first).join('\n').trim());
    }
    current = [];
  };
  for (const line of text.split('\n')) {
    if (line.trim() === SEPARATOR) flush(); else current.push(line);
  }
  flush();
  return out;
}

// Triggers vixentes despois de V003, na mesma orde e co mesmo texto.
const v003Triggers = statements(readText(V003))
  .filter((s) => s.startsWith('CREATE TRIGGER '))
  .map((s) => ({ name: s.split(/\s+/)[2], sql: s }));
const REPLACED = 'trg_snapshot_insert_writing_same_origin';
if (!v003Triggers.some((t) => t.name === REPLACED)) {
  throw new Error(`V003 non contén ${REPLACED}: o xerador non corresponde a V003`);
}

const out = [];
const stmt = (s) => { out.push(s.trim()); out.push(SEPARATOR); };
const abort = (msg) => `BEGIN SELECT RAISE(ABORT, '${msg}'); END`;

out.push('-- @foreign-keys-off');
out.push('-- V004: persistencia do modelo de contido I1-B3 (C5c). XERADO por scripts/generate-v004-i1b3.js. Non editar a man.');
out.push('-- Require claves foráneas desactivadas (reconstrución de snapshot e extraction_step segundo o procedemento de');
out.push('-- SQLite). MigrationRunner desactívaas, executa PRAGMA foreign_key_check antes do commit e volve activalas.');
out.push('-- Os datos existentes cópianse sen cambios: as filas históricas de extraction_step quedan con delivery_report e');
out.push('-- attempted_text nulos (non se inventa ningunha entrega). Non hai rollback de V004: o código anterior rexeita');
out.push('-- unha base de datos con esta migración (migración descoñecida).');
out.push('');

// 1. Eliminar todos os triggers vixentes (os de V003).
for (const t of v003Triggers) stmt(`DROP TRIGGER ${t.name}`);

// 2. Reconstruír snapshot: o modelo de contido admite I1-B3. O resto da táboa é idéntico ao de V003.
stmt(`CREATE TABLE snapshot_new (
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
)`);
stmt(`INSERT INTO snapshot_new (snapshot_id, state, data_origin, content_model, content_hash, manifest_hash, manifest_json,
    canon_rule, manifest_rule, identity_status, has_system_profile, release_raw, job_ccsid_raw)
SELECT snapshot_id, state, data_origin, content_model, content_hash, manifest_hash, manifest_json,
    canon_rule, manifest_rule, identity_status, has_system_profile, release_raw, job_ccsid_raw FROM snapshot`);
stmt('DROP TABLE snapshot');
stmt('ALTER TABLE snapshot_new RENAME TO snapshot');

// 3. Reconstruír extraction_step: entrega declarada (DeliveryReport) e texto intentado. As columnas e restricións de
//    V001 e V003 mantéñense; o CHECK de execución esténdese:
//    - NOT_ATTEMPTED: sen entrega nin texto intentado;
//    - EXECUTED con entrega nula (filas I1-B1 e I1-B2) ou SENT: texto enviado e sen texto intentado;
//    - EXECUTED con NOT_SENT ou UNDETERMINED: sen texto enviado, con texto intentado, FAILED e sen SQLSTATE, SQLCODE
//      nin filas.
stmt(`CREATE TABLE extraction_step_new (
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
)`);
stmt(`INSERT INTO extraction_step_new (snapshot_id, ordinal, operation, capability, scope_kind, scope_library, execution_kind,
    not_attempted_reason, policy_rule, detail, channel, sent_text, outcome, classification_rule, sql_state, sql_code,
    row_count, started_at, duration_ms, artifact_hash, object_type_selection, delivery_report, attempted_text)
SELECT snapshot_id, ordinal, operation, capability, scope_kind, scope_library, execution_kind,
    not_attempted_reason, policy_rule, detail, channel, sent_text, outcome, classification_rule, sql_state, sql_code,
    row_count, started_at, duration_ms, artifact_hash, object_type_selection, NULL, NULL FROM extraction_step`);
stmt('DROP TABLE extraction_step');
stmt('ALTER TABLE extraction_step_new RENAME TO extraction_step');

// 4. Interrupción da execución (RunInterruption): como moito unha por snapshot (clave primaria snapshot_id).
stmt(`CREATE TABLE run_interruption (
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
)`);
stmt(`CREATE TABLE interruption_parameter (
    snapshot_id TEXT NOT NULL REFERENCES run_interruption (snapshot_id),
    key         TEXT NOT NULL,
    value       TEXT NOT NULL,
    PRIMARY KEY (snapshot_id, key)
)`);
stmt(`CREATE TABLE interruption_assumption (
    snapshot_id   TEXT NOT NULL REFERENCES run_interruption (snapshot_id),
    assumption_id TEXT NOT NULL,
    PRIMARY KEY (snapshot_id, assumption_id),
    FOREIGN KEY (snapshot_id, assumption_id) REFERENCES assumption (snapshot_id, assumption_id)
)`);
stmt(`CREATE TABLE interruption_object_type (
    snapshot_id TEXT NOT NULL REFERENCES run_interruption (snapshot_id),
    object_type TEXT NOT NULL,
    PRIMARY KEY (snapshot_id, object_type)
)`);

// 5. Volver crear os triggers de V003, co mesmo texto. Só cambia o trigger de entrada de snapshots: con V004 son
//    escribibles I1-B2 e I1-B3 (C5C-5), os mesmos que admite SqliteSnapshotRepository.WRITABLE_MODELS.
for (const t of v003Triggers) {
  if (t.name === REPLACED) {
    stmt(`CREATE TRIGGER trg_snapshot_insert_writing_same_origin BEFORE INSERT ON snapshot
WHEN NEW.state <> 'WRITING' OR NEW.content_model NOT IN ('I1-B2', 'I1-B3')
  OR NEW.data_origin IS NOT (SELECT value FROM database_info WHERE key = 'data_origin')
${abort('B5.4/D-5: un snapshot novo entra en WRITING, cun modelo escribible e coa orixe da base de datos')}`);
  } else {
    stmt(t.sql);
  }
}

// 6. Táboas novas: inmutabilidade e protección contra REPLACE, igual que as demais táboas con datos de snapshot.
const keys = {
  run_interruption: [['snapshot_id']],
  interruption_parameter: [['snapshot_id', 'key']],
  interruption_assumption: [['snapshot_id', 'assumption_id']],
  interruption_object_type: [['snapshot_id', 'object_type']],
};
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

// 7. Segunda barreira estrutural de I1-B3 (C5C-8). A orde dos pasos, RUN_ABORTED, a execución ABORTED e o resto das
//    invariantes semánticas compróbaas o dominio ao gardar e ao cargar; non se repiten aquí.
stmt(`CREATE TRIGGER trg_extraction_step_delivery_model BEFORE INSERT ON extraction_step
WHEN NEW.execution_kind = 'EXECUTED'
  AND (NEW.delivery_report IS NULL) = ((SELECT content_model FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS 'I1-B3')
${abort('C5C-MODEL: un paso executado leva a entrega declarada se e só se o snapshot é I1-B3')}`);
stmt(`CREATE TRIGGER trg_extraction_step_not_sent_empty BEFORE INSERT ON extraction_step
WHEN NEW.delivery_report = 'NOT_SENT'
  AND (SELECT size FROM raw_artifact WHERE snapshot_id = NEW.snapshot_id AND hash = NEW.artifact_hash) IS NOT 0
${abort('C2-D14: un paso NOT_SENT non ten bytes recibidos')}`);
stmt(`CREATE TRIGGER trg_step_warning_sent_only BEFORE INSERT ON step_warning
WHEN (SELECT delivery_report FROM extraction_step WHERE snapshot_id = NEW.snapshot_id AND ordinal = NEW.step_ordinal)
  IN ('NOT_SENT', 'UNDETERMINED')
${abort('C5B-DELIVERY: un paso NOT_SENT ou UNDETERMINED non ten avisos')}`);
stmt(`CREATE TRIGGER trg_run_interruption_model BEFORE INSERT ON run_interruption
WHEN (SELECT content_model FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'I1-B3'
${abort('C5C-MODEL: só un snapshot I1-B3 ten interrupción')}`);
stmt(`CREATE TRIGGER trg_run_interruption_types BEFORE INSERT ON run_interruption
WHEN (NEW.capability = 'OBJECT_INVENTORY') <> (NEW.object_type_selection IS NOT NULL)
  OR NEW.object_type_selection NOT IN ('ALL', 'LIST')
${abort('G-4: as listaxes de obxectos, e só elas, declaran os tipos pedidos')}`);
stmt(`CREATE TRIGGER trg_run_interruption_not_sent_empty BEFORE INSERT ON run_interruption
WHEN NEW.delivery_report = 'NOT_SENT' AND NEW.artifact_hash IS NOT NULL
  AND (SELECT size FROM raw_artifact WHERE snapshot_id = NEW.snapshot_id AND hash = NEW.artifact_hash) IS NOT 0
${abort('C2-D14: unha interrupción NOT_SENT non ten bytes recibidos')}`);
stmt(`CREATE TRIGGER trg_interruption_assumption_response BEFORE INSERT ON interruption_assumption
WHEN (SELECT cause FROM run_interruption WHERE snapshot_id = NEW.snapshot_id) IS NOT 'UNREPRESENTABLE_RESPONSE'
${abort('C5B-INTERRUPTION: sen resposta non hai orixe nin supostos citados')}`);
stmt(`CREATE TRIGGER trg_interruption_object_type_list BEFORE INSERT ON interruption_object_type
WHEN (SELECT object_type_selection FROM run_interruption WHERE snapshot_id = NEW.snapshot_id) IS NOT 'LIST'
${abort('G-4: só unha selección LIST enumera tipos')}`);

// Elimina o último separador.
if (out[out.length - 1] === SEPARATOR) out.pop();
const sql = out.join('\n') + '\n';

const mode = process.argv[2];
if (mode === '--check') {
  if (!fs.existsSync(V004)) {
    console.log(`CHECK FALLOU: non existe ${V004_NAME}`);
    process.exit(1);
  }
  if (readText(V004) !== sql) {
    console.log(`CHECK FALLOU: ${V004_NAME} non corresponde ao xerador`);
    process.exit(1);
  }
  console.log(`CHECK OK ${V004_NAME} (${v003Triggers.length} triggers de V003 reproducidos, ${REPLACED} substituído)`);
} else if (mode === '--write') {
  fs.writeFileSync(V004, sql, 'utf8');
  console.log(`escrito ${V004_NAME}`);
} else if (mode === undefined) {
  process.stdout.write(sql);
} else {
  console.error('uso: node scripts/generate-v004-i1b3.js [--write | --check]');
  process.exit(2);
}
