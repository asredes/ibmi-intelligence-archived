// Implementación independente (Node.js) de CANON-V1 e dos hashes etiquetados, para calcular
// valores esperados dos tests sen usar o código Java do proxecto (decisión D-4).
//
// CANON-V1 é unha regra nova (Proposta), non unha regra validada pola investigación.
//
// Uso:
//   node scripts/canon-v1-independent.js vectors          -> imprime os vectores de HashAndCanonicalVectorsTest
//   node scripts/canon-v1-independent.js file <json> <label>
//        -> le un JSON, recanonicalízao, comproba que é idéntico byte a byte e imprime SHA-256(label + "\n" + bytes)
//   node scripts/canon-v1-independent.js verify-content <json>
//        -> como "file" con CANON-V1, e ademais recalcula os identificadores de evidencias, diagnósticos e encarnacións
//
// Usado automaticamente por NodeIndependentCanonTest (ibmi-domain). O que comparte coa implementación Java é a
// especificación das regras (escrita polo mesmo autor), non o código: o escapado e o hash veñen de Node.
//
// Limitacións: igual que CANON-V1, só para enteiros seguros en JavaScript (|n| <= 2^53 - 1) e claves ASCII.
'use strict';
const crypto = require('crypto');
const fs = require('fs');

function canon(v) {
  if (v === null) return 'null';
  if (Array.isArray(v)) return '[' + v.map(canon).join(',') + ']';
  if (typeof v === 'object') {
    return '{' + Object.keys(v).sort().map((k) => JSON.stringify(k) + ':' + canon(v[k])).join(',') + '}';
  }
  if (typeof v === 'number' && !Number.isSafeInteger(v)) throw new Error('número non enteiro seguro: ' + v);
  return JSON.stringify(v);
}

function labelled(label, bytes) {
  return crypto.createHash('sha256').update(Buffer.concat([Buffer.from(label + '\n', 'ascii'), bytes])).digest('hex');
}

const mode = process.argv[2];
if (mode === 'vectors') {
  const bs = String.fromCharCode(92);
  const q = String.fromCharCode(34);
  const cases = [
    { b: 1, a: [true, false, null], A: 'x' },
    { s: 'q' + q + 'b' + bs + String.fromCharCode(8, 12, 10, 13, 9, 1, 31) + 'ñ€😀/' },
    { z: { y: { x: -5 } }, n: 9007199254740991 },
  ];
  for (const c of cases) {
    const out = Buffer.from(canon(c), 'utf8');
    console.log(out.toString('utf8'));
    console.log('  hex   ' + out.toString('hex'));
    console.log('  sha256(CANON-V1\\n + json) ' + labelled('CANON-V1', out));
  }
} else if (mode === 'file') {
  const raw = fs.readFileSync(process.argv[3]);
  const again = Buffer.from(canon(JSON.parse(raw.toString('utf8'))), 'utf8');
  if (!again.equals(raw)) {
    console.error('NON canónico: a recanonicalización difire do ficheiro');
    process.exit(1);
  }
  console.log(labelled(process.argv[4], raw));
} else if (mode === 'verify-content') {
  // Comprobación completa dun contido CANON-V1 dun snapshot (modelo I1-B2):
  //  1. o ficheiro está en forma canónica (byte a byte);
  //  2. imprime SHA-256("CANON-V1\n" + bytes) = content_hash;
  //  3. recalcula os identificadores derivados do contido, sen usar o código Java:
  //     evidencias (EVIDENCE-ID-V1: o obxecto sen "id"), diagnósticos (DIAGNOSTIC-ID-V1: o obxecto sen "id")
  //     e encarnacións coñecidas (INCARNATION-ID-V1: clave do obxecto + "created").
  const raw = fs.readFileSync(process.argv[3]);
  const doc = JSON.parse(raw.toString('utf8'));
  if (!Buffer.from(canon(doc), 'utf8').equals(raw)) {
    console.error('NON canónico: a recanonicalización difire do ficheiro');
    process.exit(1);
  }
  const idOf = (prefix, label, obj) => {
    const copy = Object.assign({}, obj);
    delete copy.id;
    return prefix + labelled(label, Buffer.from(canon(copy), 'utf8'));
  };
  let errors = 0;
  for (const e of doc.evidence) {
    if (idOf('ev:', 'EVIDENCE-ID-V1', e) !== e.id) { console.error('id de evidencia incorrecto: ' + e.id); errors++; }
  }
  for (const d of doc.diagnostics) {
    if (idOf('dg:', 'DIAGNOSTIC-ID-V1', d) !== d.id) { console.error('id de diagnóstico incorrecto: ' + d.id); errors++; }
  }
  for (const o of doc.observations) {
    if (o.incarnation.known) {
      const k = Object.assign({}, o.key, { created: o.incarnation.created });
      const expected = 'inc:' + labelled('INCARNATION-ID-V1', Buffer.from(canon(k), 'utf8'));
      if (expected !== o.incarnation.id) { console.error('id de encarnación incorrecto: ' + o.incarnation.id); errors++; }
    } else if (o.incarnation.id !== 'inc-unknown:' + o.step + ':' + o.row) {
      console.error('id de encarnación descoñecida incorrecto: ' + o.incarnation.id); errors++;
    }
  }
  if (errors > 0) process.exit(1);
  console.log(labelled('CANON-V1', raw));
} else {
  console.error('uso: node scripts/canon-v1-independent.js vectors | file <json> <label> | verify-content <json>');
  process.exit(2);
}
