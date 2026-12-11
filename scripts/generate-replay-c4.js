// Xerador delimitado das gravacións SINTÉTICAS de C4 (tests/fixtures/synthetic/replay-c4/). D-C4-8.
//
// Uso:
//   node scripts/generate-replay-c4.js          -> escribe as gravacións da lista fixa deste script
//   node scripts/generate-replay-c4.js --check  -> rexenera en memoria e compara byte a byte co disco (non escribe)
//
// Contrato:
// - Só crea ou sobrescribe os ficheiros da lista fixa (sobres *.rec.json, contidos e SHA256SUMS) dentro de
//   tests/fixtures/synthetic/replay-c4/. O README.md escríbese a man e este script nunca o toca.
// - Nunca borra nada nin toca ningún outro directorio. Se replay-c4/ contén algún ficheiro que non está na lista
//   (salvo README.md), detense sen escribir nada.
// - Sen rede: só usa fs, path e crypto.
// - Determinista: contido literal neste script, orde fixa, JSON dunha soa liña e sen saltos de liña (core.autocrlf non
//   o altera), sen datas nin valores aleatorios. --check compara as gravacións byte a byte; en SHA256SUMS (texto)
//   tolera CRLF.
// - Formatos: REPLAY-REC-V1 (sobre) e SYN-RESULT-V1 (contido), definidos en ibmi-replay (C3). Columnas SYN_* de
//   MAP-SYN-V1 e ASP-SYN-V1 (C4). Todos os nomes e valores son inventados; non describen ningún sistema real.
'use strict';
const crypto = require('crypto');
const fs = require('fs');
const path = require('path');

const DIR = path.resolve(__dirname, '..', 'tests', 'fixtures', 'synthetic', 'replay-c4');
const README = 'README.md';
const CHECKSUMS = 'SHA256SUMS';
const PV = { id: 'PV-SYN-C4-01', statement: 'SINTÉTICO: gravación de C4 con columnas SYN_* inventadas; non describe ningún sistema IBM i' };

const sha = (buf) => 'sha256:' + crypto.createHash('sha256').update(buf).digest('hex');

function result(columns, rows, sqlState, warnings = [], errors = []) {
  // Orde fixa das claves (SYN-RESULT-V1). Valores de cela: cadea ou null.
  return JSON.stringify({ format: 'SYN-RESULT-V1', columns: columns.map((n) => ({ name: n, type: null })), rows,
    sqlState, sqlCode: null, warnings, errors });
}

const LIST_OBJECTS = 'CATALOG.LIST_OBJECTS/1';
const OBJ_COLS = ['SYN_OBJNAME', 'SYN_OBJTYPE', 'SYN_CREATED', 'SYN_OBJLIB'];

// Lista fixa de gravacións: [id, operación, parámetros, resultado]. Resultado: {payload, mediaType} ou {transport}.
const RECORDINGS = [
  ['c4-sysid', 'CATALOG.SYSTEM_IDENTITY/1', {},
    { payload: result(['SYN_SYSNAME', 'SYN_SERIAL', 'SYN_RDB'], [['SYNSYS01', 'SYN0001', 'SYNSYS01']], '00000') }],
  ['c4-sysprofile', 'CATALOG.SYSTEM_PROFILE/1', {},
    { payload: result(['SYN_RELEASE', 'SYN_PTF_GROUP', 'SYN_PTF_LEVEL', 'SYN_PTF_STATUS', 'SYN_JOB_CCSID'],
      [['SYNREL1', 'SYNGRP1', '7', 'INSTALLED', '284'], ['SYNREL1', 'SYNGRP2', '3', null, '284']], '00000') }],
  ['c4-libraries', 'CATALOG.LIST_LIBRARIES/1', {},
    { payload: result(['SYN_LIBNAME', 'SYN_CREATED', 'SYN_ASP_KIND', 'SYN_IASP_NAME', 'SYN_TEXT'],
      [['SYNLIBA', '2026-01-01-10.00.00', 'SYSBAS', null, 'Biblioteca sintética A'],
        ['SYNLIBB', null, 'SYSBAS', null, ''],
        ['SYNLIBI', '2026-01-03-10.00.00', 'IASP', 'SYNIASP1', 'En IASP (sintético)'],
        ['SYNLIBU', null, null, null, 'ASP indeterminado (sintético)']], '00000') }],
  ['c4-objects-synliba-all', LIST_OBJECTS, { library: 'SYNLIBA', types: 'ALL' },
    { payload: result(OBJ_COLS, [['SYNPGM01', '*PGM', '2026-02-01-09.00.00', 'SYNLIBA'],
      ['SYNFILE1', '*FILE', null, 'SYNLIBA']], '00000') }],
  ['c4-objects-synliba-pgm', LIST_OBJECTS, { library: 'SYNLIBA', types: 'LIST:*PGM' },
    { payload: result(OBJ_COLS, [], 'SYNER', [], [{ codeKind: 'MESSAGE_ID', code: 'SYN-AUTH-01', message: 'SINTÉTICO: sen autorización' }]) }],
  ['c4-objects-synlibb-all', LIST_OBJECTS, { library: 'SYNLIBB', types: 'ALL' },
    { payload: result(OBJ_COLS, [['SYNPGM02', '*PGM', null, 'SYNLIBB']], '01548',
      [{ codeKind: 'SQLSTATE', code: '01548', message: 'SINTÉTICO: aviso de autorización' }]) }],
  ['c4-objects-synlibc-all', LIST_OBJECTS, { library: 'SYNLIBC', types: 'ALL' },
    { transport: { delivery: 'SENT_NO_RESPONSE', code: 'SYN-READ-TIMEOUT', message: 'SINTÉTICO: sen resposta' } }],
  ['c4-objects-synlibd-all', LIST_OBJECTS, { library: 'SYNLIBD', types: 'ALL' },
    { transport: { delivery: 'NOT_SENT', code: 'SYN-CONNECT-REFUSED', message: 'SINTÉTICO: non se puido conectar' } }],
  ['c4-objects-synlibe-all', LIST_OBJECTS, { library: 'SYNLIBE', types: 'ALL' },
    { payload: result(OBJ_COLS, [['SYNPGM05', '*PGM', null, 'SYNLIBX']], '00000') }],
];

/** Ficheiros que produce o script: nome -> Buffer. */
function build() {
  const files = new Map();
  for (const [id, operation, parameters, outcome] of RECORDINGS) {
    const env = { format: 'REPLAY-REC-V1', recordingId: id, origin: 'SYNTHETIC', assumptions: [PV], operation,
      parameters, channel: 'REPLAY', sentText: 'SINTÉTICO: ' + operation + ' ' + JSON.stringify(parameters) };
    if (outcome.payload !== undefined) {
      const bytes = Buffer.from(outcome.payload, 'utf8');
      const file = id + '.json';
      files.set(file, bytes);
      env.outcome = 'RESPONDED';
      env.payload = { file, mediaType: 'application/json', sha256: sha(bytes) };
    } else {
      env.outcome = 'TRANSPORT_FAILED';
      env.transport = { delivery: outcome.transport.delivery,
        localReport: { code: outcome.transport.code, message: outcome.transport.message } };
    }
    files.set(id + '.rec.json', Buffer.from(JSON.stringify(env), 'utf8'));
  }
  const names = [...files.keys()].sort();
  const sums = names.map((n) => crypto.createHash('sha256').update(files.get(n)).digest('hex') + '  ' + n + '\n').join('');
  files.set(CHECKSUMS, Buffer.from(sums, 'utf8'));
  return files;
}

function foreignFiles(files) {
  if (!fs.existsSync(DIR)) return [];
  return fs.readdirSync(DIR).filter((n) => n !== README && !files.has(n)).sort();
}

function main() {
  const check = process.argv.includes('--check');
  const files = build();
  const foreign = foreignFiles(files);
  if (foreign.length > 0) {
    console.error('replay-c4 contén ficheiros que non son deste xerador: ' + foreign.join(', '));
    process.exit(2);
  }
  if (check) {
    const problems = [];
    for (const [name, bytes] of files) {
      const p = path.join(DIR, name);
      if (!fs.existsSync(p)) {
        problems.push('falta ' + name);
        continue;
      }
      const disk = fs.readFileSync(p);
      // As gravacións compáranse byte a byte. SHA256SUMS é texto con saltos de liña: un checkout con
      // core.autocrlf pode convertelos a CRLF, así que só nese ficheiro se toleran os CRLF.
      const same = name === CHECKSUMS
        ? disk.toString('utf8').replace(/\r\n/g, '\n') === bytes.toString('utf8')
        : disk.equals(bytes);
      if (!same) problems.push('distinto ' + name);
    }
    if (problems.length > 0) {
      console.error('CHECK FALLOU: ' + problems.join(', '));
      process.exit(1);
    }
    console.log('CHECK OK ' + files.size + ' ficheiros');
    return;
  }
  if (!fs.existsSync(path.dirname(DIR))) {
    console.error('non existe ' + path.dirname(DIR));
    process.exit(2);
  }
  if (!fs.existsSync(DIR)) {
    fs.mkdirSync(DIR);
  }
  for (const [name, bytes] of files) {
    fs.writeFileSync(path.join(DIR, name), bytes);
  }
  console.log('escritos ' + files.size + ' ficheiros en ' + DIR);
}

if (require.main === module) {
  main();
}
