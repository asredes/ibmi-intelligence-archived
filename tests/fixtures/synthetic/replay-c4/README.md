# Gravacións SINTÉTICAS de C4 (`replay-c4`)

Conxunto para os tests de integración de C4 (clasificación e correspondencia), separado de `replay-c3`. **Todos os
datos son inventados** (`SYNSYS01`, `SYNLIB*`, `SYNIASP1`…) e non teñen relación con ningún sistema, biblioteca ou
cliente real. Proban a nosa lóxica, non o comportamento de IBM i (B4.12).

- Formatos: `REPLAY-REC-V1` e `SYN-RESULT-V1` (C3). Columnas `SYN_*` de `MAP-SYN-V1` e `ASP-SYN-V1` (C4): un
  dicionario sintético propio, non validado contra IBM i (P0).
- Suposto das gravacións: `PV-SYN-C4-01`.
- **Xeradas** por `scripts/generate-replay-c4.js` (contido literal no script). Non se editan a man:
  cámbiase o script e execútase de novo. `node scripts/generate-replay-c4.js --check` comproba que o disco coincide
  co script (as gravacións byte a byte). Este README é o único ficheiro escrito a man e o xerador non o toca.
- JSON dunha soa liña e sen saltos de liña, para que `core.autocrlf` non altere os bytes.
- `SHA256SUMS`: SHA-256 de cada ficheiro, calculado polo xerador (Node). Os tests compáranos cos hashes que
  calcula Java e co cargador de `ibmi-replay`.

| Gravación | Operación | Resultado esperado en C4 |
|---|---|---|
| `c4-sysid` | `SYSTEM_IDENTITY` | COMPLETED; ID-SYS, ID-SER e ID-RDB observados; ID-VSER e ID-PART non dispoñibles |
| `c4-sysprofile` | `SYSTEM_PROFILE` | COMPLETED; dous grupos de PTF |
| `c4-libraries` | `LIST_LIBRARIES` | COMPLETED; SYNLIBA e SYNLIBB en `*SYSBAS`; SYNLIBI en IASP `SYNIASP1`; SYNLIBU con ASP indeterminado |
| `c4-objects-synliba-all` | `LIST_OBJECTS` SYNLIBA ALL | COMPLETED; dous obxectos |
| `c4-objects-synliba-pgm` | `LIST_OBJECTS` SYNLIBA `LIST:*PGM` | UNAUTHORIZED (erro sintético `SYN-AUTH-01`) |
| `c4-objects-synlibb-all` | `LIST_OBJECTS` SYNLIBB ALL | COMPLETED_WITH_WARNINGS (01548) |
| `c4-objects-synlibc-all` | `LIST_OBJECTS` SYNLIBC ALL | FAILED (transporte `SENT_NO_RESPONSE`) |
| `c4-objects-synlibd-all` | `LIST_OBJECTS` SYNLIBD ALL | Abstención (transporte `NOT_SENT`) |
| `c4-objects-synlibe-all` | `LIST_OBJECTS` SYNLIBE ALL | FAILED (`SYN_OBJLIB` fóra do ámbito) |
