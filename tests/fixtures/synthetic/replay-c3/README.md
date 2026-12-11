# Gravacións SINTÉTICAS de C3 (`replay-c3`)

Conxunto mínimo para os tests de `ibmi-replay` (I-1, Etapa C3). **Todos os datos son inventados** (`SYNSYS01`,
`SYNLIB*`, `SYNPGM*`…) e non teñen ningunha relación con ningún sistema, biblioteca ou cliente real. Proban a nosa
lóxica, non o comportamento de IBM i (B4.12).

- Formato do sobre: `REPLAY-REC-V1` (`<recordingId>.rec.json`). Contido das respostas: `SYN-RESULT-V1`, un formato
  propio que **non** representa ningún transporte de IBM i.
- Supostos: `PV-SYN-C3-01` (valores inventados) e `PV-SYN-C3-02` (fallo de transporte simulado).
- Os ficheiros JSON teñen unha soa liña e **ningún salto de liña**, para que `core.autocrlf` non altere os bytes nin
  os hashes. Calquera alteración detéctaa o cargador (`PAYLOAD_HASH`).
- `SHA256SUMS`: sumas calculadas con `sha256sum` (ferramenta externa) para a comprobación independente dos bytes.
- O cargador valida este ficheiro e `SHA256SUMS`, pero nunca os le. Calquera outro ficheiro debe ser un sobre ou un
  contido citado por un sobre.

| Gravación | Operación | Resultado |
|---|---|---|
| `sysid` | `CATALOG.SYSTEM_IDENTITY/1` | Resposta |
| `sysprofile` | `CATALOG.SYSTEM_PROFILE/1` | Resposta cunha cela NULL |
| `libraries` | `CATALOG.LIST_LIBRARIES/1` | Resposta (inclúe `SYNLIBX` e un nome en minúsculas) |
| `objects-synliba-all` | `CATALOG.LIST_OBJECTS/1` SYNLIBA ALL | Resposta: baleiro ≠ NULL, columna repetida, espazos literais |
| `objects-synliba-pgm` | `CATALOG.LIST_OBJECTS/1` SYNLIBA `LIST:*PGM` | Resposta con erro literal (SQLSTATE 42704, sqlCode -204) |
| `objects-synlibx-all` | `CATALOG.LIST_OBJECTS/1` SYNLIBX ALL | Resposta con aviso literal 01548 |
| `fail-not-sent` | SYNLIBB | Fallo `NOT_SENT`, sen contido |
| `fail-no-response` | SYNLIBC | Fallo `SENT_NO_RESPONSE`, sen contido |
| `fail-interrupted` | SYNLIBD | Fallo `INTERRUPTED_DURING_RESPONSE`, bytes parciais |
| `fail-undetermined` | SYNLIBE | Fallo `UNDETERMINED`; os bytes son un documento completo que **non** se descodifica |

Xeración: script de shell coa mesma estrutura (non incluído); para cambiar unha gravación hai que recalcular o
`sha256` do seu contido e rexenerar `SHA256SUMS`.
