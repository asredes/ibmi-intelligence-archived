// Xera src/backend/ibmi-persistence-sqlite/src/main/resources/db/migration/V005__i1_b3_prerequisite_scope.sql
// (C5d-0: motivo NotAttemptedReason.PREREQUISITE_NOT_ESTABLISHED). DATOS SINTÉTICOS: non hai ningunha conexión a IBM i.
//
// O CHECK de extraction_step.not_attempted_reason non se pode alterar en SQLite: reconstrúese a táboa coas claves
// foráneas desactivadas. Antes retíranse os 14 triggers que mencionan extraction_step (10 sobre a táboa e 4 doutras
// táboas que a consultan no seu corpo): un ALTER TABLE ... RENAME falla se hai triggers que apuntan a unha táboa xa
// borrada. Ao final recréanse co mesmo texto e engádense os dous triggers novos (I1-B3 e OBJECT_INVENTORY/LIBRARY).
//
// Fonte: o ficheiro V004, que non cambia (o seu checksum está rexistrado). V004 retirou todos os triggers de V003 e
// creou todos os vixentes, así que os triggers efectivos despois de V004 son exactamente os CREATE TRIGGER de V004.
// Deste ficheiro cópianse literalmente os 14 triggers e a definición de extraction_step_new; só cambia o CHECK do
// motivo. Calquera diferenza co esperado detén o xerador (fallo pechado).
//
// Unha vez aplicada en calquera base de datos, V005 non se modifica: os cambios van nunha migración nova.
//
// Uso:
//   node scripts/generate-v005-i1b3-prerequisite-scope.js            escribe o SQL na saída estándar
//   node scripts/generate-v005-i1b3-prerequisite-scope.js --write    escribe o ficheiro V005
//   node scripts/generate-v005-i1b3-prerequisite-scope.js --check    comproba que o ficheiro V005 é o que xera este
//                                                                    script (non escribe)
'use strict';
const fs = require('fs');
const path = require('path');

const MIGRATIONS = path.join(__dirname, '..', 'src', 'backend', 'ibmi-persistence-sqlite', 'src', 'main', 'resources',
  'db', 'migration');
const V004 = path.join(MIGRATIONS, 'V004__i1_b3_persistence.sql');
const V005_NAME = 'V005__i1_b3_prerequisite_scope.sql';
const V005 = path.join(MIGRATIONS, V005_NAME);
const SEPARATOR = '-- @@';

// Normalízanse os finais de liña igual que MigrationRunner, para non depender do checkout (CRLF/LF).
const readText = (f) => fs.readFileSync(f, 'utf8').replace(/\r\n/g, '\n');

/** Sentenzas dunha migración, sen as liñas de comentario iniciais (mesma separación que MigrationRunner). */
function statements(text) {
  const out = [];
  let current = [];
  const flush = () => {
    const first = current.findIndex((l) => !(l.trim().startsWith('--') || l.trim() === ''));
    if (first >= 0) out.push(current.slice(first).join('\n').trim());
    current = [];
  };
  for (const line of text.split('\n')) {
    if (line.trim() === SEPARATOR) flush(); else current.push(line);
  }
  flush();
  return out;
}

const fail = (msg) => { throw new Error(`V004 non corresponde ao esperado por este xerador: ${msg}`); };

const v004 = statements(readText(V004));

// Triggers efectivos despois de V004 (todos os CREATE TRIGGER de V004, na súa orde).
const v004Triggers = v004.filter((s) => s.startsWith('CREATE TRIGGER '))
  .map((s) => ({ name: s.split(/\s+/)[2], sql: s }));
if (v004Triggers.length !== 168) fail(`${v004Triggers.length} triggers en lugar de 168`);

// Os que mencionan a táboa extraction_step (como palabra completa: non conta trg_extraction_step_* nin
// extraction_step_new). Son os que hai que retirar antes da reconstrución.
const MENTIONS = /(^|[^A-Za-z0-9_])extraction_step([^A-Za-z0-9_]|$)/;
const affected = v004Triggers.filter((t) => MENTIONS.test(t.sql.slice(t.sql.indexOf(t.name) + t.name.length)));
const EXPECTED = [
  // Sobre extraction_step (10).
  'trg_extraction_step_insert_only_writing', 'trg_extraction_step_no_update', 'trg_extraction_step_no_delete',
  'trg_extraction_step_no_replace_1', 'trg_extraction_step_e9', 'trg_extraction_step_types',
  'trg_extraction_step_library_allowed', 'trg_extraction_step_policy_real', 'trg_extraction_step_delivery_model',
  'trg_extraction_step_not_sent_empty',
  // Doutras táboas que consultan extraction_step (4).
  'trg_step_object_type_list', 'trg_step_warning_not_completed', 'trg_step_warning_sent_only', 'trg_evidence_locator',
];
const affectedNames = affected.map((t) => t.name);
if (affectedNames.length !== EXPECTED.length || [...affectedNames].sort().join() !== [...EXPECTED].sort().join()) {
  fail(`triggers que mencionan extraction_step: ${affectedNames.join(', ')}`);
}
const onTable = affected.filter((t) => /\sON\s+extraction_step\s/.test(t.sql));
if (onTable.length !== 10) fail(`${onTable.length} triggers sobre extraction_step en lugar de 10`);

// Definición de extraction_step en V004: só cambia o CHECK do motivo.
const tables = v004.filter((s) => s.startsWith('CREATE TABLE extraction_step_new ('));
if (tables.length !== 1) fail(`${tables.length} definicións de extraction_step_new`);
const OLD_CHECK = "not_attempted_reason TEXT CHECK (not_attempted_reason IN ('POLICY', 'PRIOR_FAILURE', "
  + "'CAPABILITY_UNAVAILABLE', 'RUN_ABORTED')),";
const NEW_CHECK = "not_attempted_reason TEXT CHECK (not_attempted_reason IN ('POLICY', 'PRIOR_FAILURE', "
  + "'CAPABILITY_UNAVAILABLE', 'RUN_ABORTED', 'PREREQUISITE_NOT_ESTABLISHED')),";
if (tables[0].split(OLD_CHECK).length !== 2) fail('o CHECK de not_attempted_reason non aparece exactamente unha vez');
const newTable = tables[0].replace(OLD_CHECK, NEW_CHECK);

// Columnas de extraction_step, na orde da definición (para copiar todas literalmente).
const COLUMNS = ['snapshot_id', 'ordinal', 'operation', 'capability', 'scope_kind', 'scope_library', 'execution_kind',
  'not_attempted_reason', 'policy_rule', 'detail', 'channel', 'sent_text', 'outcome', 'classification_rule',
  'sql_state', 'sql_code', 'row_count', 'started_at', 'duration_ms', 'artifact_hash', 'object_type_selection',
  'delivery_report', 'attempted_text'];
const declared = newTable.split('\n').slice(1)
  .map((l) => l.trim().split(/\s+/)[0])
  .filter((w) => /^[a-z_]+$/.test(w) && !['CHECK', 'PRIMARY', 'FOREIGN'].includes(w.toUpperCase()));
if (declared.join() !== COLUMNS.join()) fail(`columnas de extraction_step: ${declared.join(', ')}`);

const out = [];
const stmt = (s) => { out.push(s.trim()); out.push(SEPARATOR); };
const abort = (msg) => `BEGIN SELECT RAISE(ABORT, '${msg}'); END`;
const columns = (indent) => {
  const lines = [];
  let line = '';
  for (const c of COLUMNS) {
    const next = line === '' ? c : `${line}, ${c}`;
    if (next.length > 110) { lines.push(line + ','); line = c; } else line = next;
  }
  lines.push(line);
  return lines.join('\n' + indent);
};

out.push('-- @foreign-keys-off');
out.push('-- V005: motivo PREREQUISITE_NOT_ESTABLISHED (C5d-0). XERADO por scripts/generate-v005-i1b3-prerequisite-scope.js.');
out.push('-- Non editar a man. Require claves foráneas desactivadas (reconstrución de extraction_step segundo o procedemento');
out.push('-- de SQLite). MigrationRunner desactívaas, executa PRAGMA foreign_key_check antes do commit e volve activalas.');
out.push('-- As filas existentes cópianse literalmente. Os 14 triggers retirados recréanse co texto de V004. Non hai rollback');
out.push('-- de V005: o código anterior rexeita unha base de datos con esta migración (migración descoñecida).');
out.push('');

// 1. Retirar os triggers que mencionan extraction_step.
for (const t of affected) stmt(`DROP TRIGGER ${t.name}`);

// 2. Reconstruír extraction_step co CHECK ampliado. O resto da definición é o texto de V004.
stmt(newTable);
stmt(`INSERT INTO extraction_step_new (${columns('    ')})
SELECT ${columns('    ')} FROM extraction_step`);
stmt('DROP TABLE extraction_step');
stmt('ALTER TABLE extraction_step_new RENAME TO extraction_step');

// 3. Recrear os 14 triggers co mesmo texto que en V004 e na mesma orde.
for (const t of affected) stmt(t.sql);

// 4. Triggers novos. Segunda barreira estrutural: o dominio comproba o mesmo ao gardar e ao cargar.
stmt(`CREATE TRIGGER trg_extraction_step_prerequisite_model BEFORE INSERT ON extraction_step
WHEN NEW.not_attempted_reason = 'PREREQUISITE_NOT_ESTABLISHED'
  AND (SELECT content_model FROM snapshot WHERE snapshot_id = NEW.snapshot_id) IS NOT 'I1-B3'
${abort('C5D-MODEL: o motivo PREREQUISITE_NOT_ESTABLISHED só existe nun snapshot I1-B3')}`);
stmt(`CREATE TRIGGER trg_extraction_step_prerequisite_scope BEFORE INSERT ON extraction_step
WHEN NEW.not_attempted_reason = 'PREREQUISITE_NOT_ESTABLISHED'
  AND (NEW.capability IS NOT 'OBJECT_INVENTORY' OR NEW.scope_kind IS NOT 'LIBRARY')
${abort('C5D-SCOPE: o motivo PREREQUISITE_NOT_ESTABLISHED só se admite en OBJECT_INVENTORY de ámbito LIBRARY')}`);

// Elimina o último separador.
if (out[out.length - 1] === SEPARATOR) out.pop();
const sql = out.join('\n') + '\n';

const mode = process.argv[2];
if (mode === '--check') {
  if (!fs.existsSync(V005)) {
    console.log(`CHECK FALLOU: non existe ${V005_NAME}`);
    process.exit(1);
  }
  if (readText(V005) !== sql) {
    console.log(`CHECK FALLOU: ${V005_NAME} non corresponde ao xerador`);
    process.exit(1);
  }
  console.log(`CHECK OK ${V005_NAME} (${affected.length} triggers de V004 reproducidos, ${onTable.length} sobre `
    + 'extraction_step, 2 novos)');
} else if (mode === '--write') {
  fs.writeFileSync(V005, sql, 'utf8');
  console.log(`escrito ${V005_NAME}`);
} else if (mode === undefined) {
  process.stdout.write(sql);
} else {
  console.error('uso: node scripts/generate-v005-i1b3-prerequisite-scope.js [--write | --check]');
  process.exit(2);
}
