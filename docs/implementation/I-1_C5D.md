# I-1, subfase C5d: planificador, orquestrador e composición (deseño)

Estado: **deseño consolidado, pendente de autorización de implementación.** Non hai código de C5d nin V005.
Base: `stage-b-closed`, `6ee7004` (C5c). Datos sintéticos; ningunha conexión a IBM i.

Fóra de C5d:
- **C5e:** integración específica do provedor de reprodución co orquestrador e a persistencia, fixtures `replay-c5` e
  pegada do conxunto.
- **C6:** corpus e validación experimental.
- Conexión real a IBM i, extracción incremental, UI ou API externa, IA, data lineage e métricas como produto.

Non se reabren C2, C4 nin os golden históricos. V001–V004 non se modifican. `I-1_STATUS.md` e `I-1_C5B.md` non se
modifican neste deseño.

## 1. Decisións incorporadas

| ID | Decisión | Sección |
|---|---|---|
| DC-1 | Paso das abstencións T1 construído no orquestrador pola regra `C5D-T1-STEP-V1`, sen tocar C4 | §5.3 |
| DC-2 | Motivo novo `NotAttemptedReason.PREREQUISITE_NOT_ESTABLISHED`, só en I1-B3; I1-B3 mantense e engádese V005 | §3, §5.4 |
| R-3 | PREREQUISITE_NOT_ESTABLISHED só para OBJECT_INVENTORY de ámbito LIBRARY, no dominio e na persistencia | §3.1, §3.2, §5.4 |
| R-2 | Aborto por identidade: `Diagnostic` TOOL sen ordinal, sen paso ficticio nin `RunInterruption` | §5.5 |
| DR-1 | Opción (a): un paso de identidade sen identificadores con `IdentityGuard` UNCONFIRMED (caso C) tamén leva o diagnóstico TOOL de aborto; unha interrupción da identidade (caso A) nunca o leva | §5.2, §5.5 |
| PS-1 | `PlanCorrespondence.verify(originalPlan, snapshot)`: o plan orixinal é unha entrada obrigatoria | §2.1 |
| DC-3 | Módulo novo `ibmi-extraction` (composición e única chamada a `save()`) | §4 |
| DC-4 | Conflito de supostos entre pasos → excepción tipada `StepAssumptionConflict`, sen candidato | §6.2 |
| F-6 | A versión da allowlist (C2-D13) non se persiste: limitación de I1-B3 | §11 |
| F-7 | `Clock` inxectado na lóxica determinista; garda nova cos seus límites | §4.4 |

### 1.1 Extensión de I1-B3 introducida en C5d (fronte a `I-1_C5B.md` §8)

`I-1_C5B.md` §8 afirma que `NotAttemptedReason` non cambia. Iso era certo ao pechar C5b. **C5d amplía o vocabulario
de I1-B3** con `PREREQUISITE_NOT_ESTABLISHED` (decisión DC-2) e introduce V005 para persistilo. Non se crea I1-B4:

- non se engade ningún campo ao snapshot; o motivo persístese como texto en `extraction_step.not_attempted_reason`;
- a forma canónica xa serializa `reason.name()` (`SnapshotCanonicalForm`), así que o contido existente produce os
  mesmos bytes e hashes, e os golden I1-B2 e I1-B3 non cambian;
- un programa anterior a V005 rexeita a base de datos (migración descoñecida, `MigrationRunner.migrate`): falla pechado
  e nunca reinterpreta un snapshot co valor novo;
- o valor só se admite en snapshots I1-B3 e só en pasos OBJECT_INVENTORY de ámbito LIBRARY, no dominio e na
  persistencia (§3.2).

`I-1_C5B.md` non se edita porque pertence a unha etapa pechada; esta sección é a referencia da extensión.

## 2. PS-1 e PS-2

### 2.1 PS-1: correspondencia plan–snapshot

> Cada elemento do plan corresponde a exactamente unha representación no snapshot: un `ExtractionStep` ou a
> `RunInterruption` que representa o elemento que provocou o aborto.

Sexa N o número de elementos do plan.

- **Sen interrupción:** hai N pasos e o paso de ordinal j é o elemento j.
- **Con interrupción e `afterOrdinal = k`** (0 ≤ k ≤ N−1): hai N−1 pasos;
  - o paso de ordinal j ≤ k é o elemento j;
  - o elemento k+1 é a interrupción;
  - o paso de ordinal j > k é o elemento j+1;
  - os pasos j > k son `NotAttempted` por RUN_ABORTED ou POLICY.
- Non se crea ningún `ExtractionStep` ficticio para a interrupción.

**Contraste co código.** O dominio impón a parte local: ordinais consecutivos desde 1, `afterOrdinal` ≤ número de
pasos, ningún paso j ≤ k por RUN_ABORTED e todo paso j > k por RUN_ABORTED ou POLICY (`SnapshotValidator`, regra
`C5B-INTERRUPTION`; bordos en `C5bInterruptionContractTest`). O desprazamento j → j+1 non é unha regra do dominio: é a
consecuencia de que a interrupción non ocupa ordinal (D-3) e queda formalizado aquí. O snapshot non garda N nin o plan.

**Comprobación: `PlanCorrespondence.verify(originalPlan, snapshot)`.** As dúas entradas son obrigatorias: o plan
orixinal (`List<CatalogOperation>`) e o snapshot, en memoria ou cargado. A partir do snapshot reconstrúese a secuencia
representada: pasos 1..k, a interrupción (que leva `operation`, `capability`, `scope`, `objectTypes` e `parameters`) e
os pasos k+1... Despois compárase, **posición a posición**, co plan orixinal: lonxitude (N), identificador da
operación, capacidade, ámbito, tipos e parámetros literais. Non usa ningún estado do orquestrador.

**Alcance e límite da comprobación:**
- **Co plan orixinal e o snapshot** pódese comprobar a correspondencia posición a posición.
- **Só co snapshot** pódense comprobar unicamente as invariantes internas do snapshot: ordinais consecutivos,
  `afterOrdinal` dentro de rango, as regras `C5B-INTERRUPTION` e B2.2-2 e o resto do `SnapshotValidator`. Iso non
  é correspondencia co plan.
- **Sen o plan orixinal non se pode afirmar** que un snapshot corresponde ao plan histórico. `PlanCorrespondence` non
  ofrece ningunha variante sen plan, e ningún resultado nin documento debe presentar esa correspondencia como
  comprobada sen el.
- **Esta limitación non se resolve neste deseño:** non se persiste o plan e non se modifica o modelo I1-B3.

En C5d, o orquestrador chama a `verify` co plan que acaba de executar antes de devolver o candidato (§5.2). Os tests
con snapshots cargados (C-1) pasan explicitamente o plan orixinal que o test conserva.

Casos límite, todos con test (§9):

| Caso | Pasos | Interrupción |
|---|---|---|
| Interrupción no primeiro elemento | N−1, todos RUN_ABORTED ou POLICY | `afterOrdinal` = 0 |
| Interrupción no medio | N−1 | 0 < k < N−1 |
| Interrupción no último elemento | N−1, ningún posterior | k = N−1 |
| Sen interrupción | N | — |
| Aborto por identidade | N; o 1 executado e o resto RUN_ABORTED ou POLICY | ningunha (diagnóstico TOOL sen ordinal, §5.5) |

### 2.2 PS-2: clave canónica e repeticións

- **Identidade canónica dun elemento:** `CanonicalJson.write({"operation": id, "parameters": parámetros})`, coa
  representación literal de C2 (`library`; `types` = `ObjectTypeSelection.key()`). É unha clave descritiva, non un
  identificador.
- **Sen unicidade global.** O dominio admite claves repetidas: `InventoryQueryTest.e13RetryAfterFailureStaysUnknown`
  ten os pasos 4 e 7 con `TEST_OP_OBJECT_INVENTORY` e `{library: TLIBA, types: ALL}` e responde UNKNOWN (PD-5).
- **Duplicados nun pedido:** `ExtractionPlanner` rexeita un pedido con dous elementos de igual clave
  (`DuplicatePlanElement`), antes do preflight e sen chamar ao provedor. Non os fusiona en silencio. C5d non xera
  reintentos: a semántica avanzada de reintentos segue adiada (PD-5).
- **Reintentos lexítimos:** seguen permitidos no modelo e distínguense pola posición.
- **Correspondencia:** `PlanCorrespondence.verify(originalPlan, snapshot)` compara por posición; a clave só se usa
  como valor comparado.

**Por que non invalida nada.** A política vive só no planificador, sobre o pedido que se vai executar. O validador do
dominio, a persistencia e `IntegrityChecker` non a aplican, así que os snapshots históricos e os que teñan reintentos
seguen sendo válidos e cargables.

Exemplos:
- `ListObjects(TLIBA, ALL)` nas posicións 4 e 7 (reintento): mesma clave, válido no modelo; o planificador de C5d non
  o produce.
- `ListObjects(TLIBA, ALL)` e `ListObjects(TLIBA, *PGM)`: claves distintas, non son duplicados (xa aparecen xuntos en
  `C4ReplayIntegrationTest`).

## 3. Ampliación do dominio e V005 (C5d-0)

### 3.1 Dominio

- `NotAttemptedReason.PREREQUISITE_NOT_ESTABLISHED`: «non se puido establecer unha condición previa necesaria para
  executar a operación con seguridade».
- **Alcance (R-3):** só se admite nun paso de capacidade `OBJECT_INVENTORY` e ámbito `LIBRARY`. En C5d iso é
  `ListObjects`: identificar a biblioteca e demostrar que a súa colocación é consultable por C4 (§5.4). Non é un
  motivo xenérico: calquera outra capacidade ou ámbito (incluído OBJECT_INVENTORY de ámbito SYSTEM) é unha violación
  de modelo. Ampliar o alcance requiriría unha decisión nova.
- Non require cambios en `NotAttempted` (só POLICY ten tratamento especial), en `CoverageRecord.fromStep` (dá
  SCOPE_NOT_ATTEMPTED e a razón `NOT_ATTEMPTED:PREREQUISITE_NOT_ESTABLISHED`) nin no agregado. Non hai ningún `switch`
  exhaustivo sobre o enum no código de produción.

### 3.2 Restricións: I1-B3 e OBJECT_INVENTORY/LIBRARY

As dúas restricións aplícanse en todas as capas:

| Capa | Só I1-B3 | Só OBJECT_INVENTORY de ámbito LIBRARY |
|---|---|---|
| Dominio (`SnapshotValidator`, `Require.MODEL`) | Na rama I1-B2, ningún paso `NotAttempted` por PREREQUISITE_NOT_ESTABLISHED | En calquera modelo, un paso con ese motivo debe ter `capability` = OBJECT_INVENTORY e `scope.kind` = LIBRARY |
| Persistencia (V005, BEFORE INSERT ON `extraction_step`) | `trg_extraction_step_prerequisite_model`: rexeita o valor se o `content_model` do snapshot non é `I1-B3`, igual que `trg_extraction_step_delivery_model` | `trg_extraction_step_prerequisite_scope`: rexeita o valor se `capability` non é `OBJECT_INVENTORY` ou `scope_kind` non é `LIBRARY` |
| Carga e integridade (`modelCoherence`) | Para I1-B2: «ningún paso con PREREQUISITE_NOT_ESTABLISHED» | Para I1-B3: «ningún paso con PREREQUISITE_NOT_ESTABLISHED fóra de OBJECT_INVENTORY/LIBRARY» |

- I1-B2 segue conxelado: o seu contido nunca leva o valor, así que a súa forma canónica non cambia.
- A restrición de alcance tamén se podería expresar como un CHECK de táboa, pero vai nun trigger para non tocar a
  definición reconstruída máis que no CHECK do motivo (§3.4, paso 2).
- `load()` e `IntegrityChecker` (`MODEL_COHERENCE`) rexeitan unha base manipulada que viole calquera das dúas
  restricións. A API pública da persistencia non cambia.

### 3.3 Por que fai falta V005

`extraction_step.not_attempted_reason` ten `CHECK (… IN ('POLICY', 'PRIOR_FAILURE', 'CAPABILITY_UNAVAILABLE',
'RUN_ABORTED'))` (V001:196, recreado en V004:331). SQLite non permite alterar un CHECK: hai que reconstruír a táboa.

### 3.4 Deseño de V005

Cifras verificadas sobre o esquema efectivo despois de V004 (35 táboas, 168 triggers):
- **7 claves foráneas fillas** de `extraction_step (snapshot_id, ordinal)`: `step_parameter`, `step_assumption`,
  `step_warning`, `coverage_record`, `object_observation`, `diagnostic`, `step_object_type`;
- **10 triggers sobre `extraction_step`:** `_insert_only_writing`, `_no_update`, `_no_delete`, `_no_replace_1`, `_e9`,
  `_types`, `_library_allowed`, `_policy_real`, `_delivery_model`, `_not_sent_empty`;
- **4 triggers doutras táboas que mencionan `extraction_step` no seu corpo:** `trg_step_object_type_list`,
  `trg_step_warning_not_completed`, `trg_step_warning_sent_only` e `trg_evidence_locator`;
- ningún índice sobre `extraction_step`.

**Nomes definitivos (n-7):**
- Migración: `V005__i1_b3_prerequisite_scope.sql`. Segue a convención dos SQL existentes (`V004__i1_b3_persistence.sql`):
  `V<NNN>__` e un nome en snake_case co modelo escrito `i1_b3`. A proposta `V005__i1b3_…` non encaixaba porque os SQL
  escriben `i1_b3`, non `i1b3`.
- Xerador: `scripts/generate-v005-i1b3-prerequisite-scope.js`. Segue a convención dos xeradores
  (`generate-v003-hardening.js`, `generate-v004-i1b3.js`): kebab-case, `v<NNN>` e o modelo escrito `i1b3`. Ten os
  mesmos modos que o de V004: sen argumentos, `--write` e `--check`.

Pasos (`V005__i1_b3_prerequisite_scope.sql`, xerado por
`scripts/generate-v005-i1b3-prerequisite-scope.js`; marca `-- @foreign-keys-off`):

1. `DROP TRIGGER` dos 14 triggers anteriores. Os catro doutras táboas tamén se retiran: un `ALTER TABLE … RENAME`
   con triggers que referencian unha táboa xa borrada falla en SQLite moderno (V004 evitouno retirando todos).
2. `CREATE TABLE extraction_step_new` co texto de V004 e o CHECK ampliado con `'PREREQUISITE_NOT_ESTABLISHED'`.
   Quedan iguais:
   - as demais columnas;
   - a clave primaria `(snapshot_id, ordinal)`;
   - os demais CHECK;
   - as **dúas claves foráneas propias** de `extraction_step` (V004:324 e V004:348):
     - `snapshot_id … REFERENCES snapshot (snapshot_id)`, na columna;
     - `FOREIGN KEY (snapshot_id, artifact_hash) REFERENCES raw_artifact (snapshot_id, hash)`, de táboa.

   Non se deben confundir coas 7 claves foráneas fillas, que son as doutras táboas que apuntan a `extraction_step`.
3. `INSERT INTO extraction_step_new (todas as columnas) SELECT (as mesmas) FROM extraction_step`: copia literal, sen
   transformar ningún valor.
4. `DROP TABLE extraction_step` e `ALTER TABLE extraction_step_new RENAME TO extraction_step`. As 7 claves foráneas
   fillas referencian a táboa polo nome e seguen apuntando a ela.
5. Recrear os 14 triggers **co mesmo texto** que en V004 (o xerador cópiao de V004 e `--check` compárao).
6. Crear os dous triggers novos da §3.2: `trg_extraction_step_prerequisite_model` e
   `trg_extraction_step_prerequisite_scope`. Total despois de V005: 170 triggers.

Transacción (sen cambios en `MigrationRunner`): `foreign_keys` OFF, unha transacción, `PRAGMA foreign_key_check` antes
do commit, rollback completo se falla calquera sentenza ou o check, e restauración de `foreign_keys` e `autocommit`.

Rexistro: `MigrationRunner.MIGRATIONS` engade V005 (checksum con CRLF normalizado, como as demais).
`WRITABLE_MODELS` = `{3 → {I1-B2}, 4 → {I1-B2, I1-B3}, 5 → {I1-B2, I1-B3}}`; con este código só se alcanza a 5, porque
`verify()` esixe todas as migracións.

**Base con V005 aberta por un programa anterior:** `MigrationRunner.migrate` atopa a versión 5 rexistrada e descoñecida
e lanza `PersistenceException("MIGRATION", "a base de datos ten migracións descoñecidas…")`. Falla pechado: non migra,
non le nin reinterpreta. Non hai rollback de V005, igual ca en V004.

**Datos antigos:** as filas copiadas non cambian; os snapshots I1-B2 e I1-B3 cárganse e verifícanse cos seus hashes
orixinais (§9, M-4).

**Tests existentes que hai que adaptar (m-1).** `SqliteDatabase.create` e `SqliteDatabase.open` aplican todas as
migracións de `MIGRATIONS`. Por iso, ao engadir V005, todo test que crea ou abre unha base completa pasa a velas con
V005 aplicada. Revisei os tests de persistencia en modo lectura e estes son os casos con asercións que dependen do
número de migracións ou do esquema final:

| Test (liña actual) | Contrato que valida hoxe | Por que o afecta V005 | Adaptación | Comportamento histórico que segue protexido |
|---|---|---|---|---|
| `ContentModelGuardTest.anUnknownMigrationIsNotAValidSchemaVersion` (:128) | Unha migración rexistrada e descoñecida para o código impide gardar (`MODEL`, «migración descoñecida») | Simula a migración futura inserindo `(5, 'V005__future.sql', …)`. Coa V005 real, a versión 5 xa existe: a inserción falla antes de chegar a gardar (`version` é a clave primaria de `schema_migration`, `MigrationRunner:54`) e o test xa non proba o que di | Usar unha versión futura que non colida: `(6, 'V006__future.sql', …)` | Fallo pechado ante calquera migración descoñecida |
| `ContentModelGuardTest.writableModelsPerSchemaVersion` (:169–170) | O mapa completo `WRITABLE_MODELS` (versión → modelos escribibles) | O mapa gaña a entrada `5 → {I1-B2, I1-B3}` | Esperar `{3 → {I1-B2}, 4 → {I1-B2, I1-B3}, 5 → {I1-B2, I1-B3}}` | Unha versión que non estea no mapa non admite escrituras; as entradas 3 e 4 non cambian |
| `ContentModelGuardTest.writableModelsPerSchemaVersion` (:171) | O código coñece exactamente catro migracións | Pasan a ser cinco | Esperar 5 | Lista de migracións pechada e explícita |
| `MigrationTest` (:138) | O mesmo, despois de crear a base | Igual | Esperar 5; a :137 (`MIGRATIONS.size()` = filas de `schema_migration`) non cambia | Unha base nova ten exactamente as migracións do código |
| `V003UpgradeTest` (:105) | Unha base V003 aberta co código actual queda actualizada (4 filas en `schema_migration`) | `open()` aplica V004 e V005 | Esperar 5; o resto do test (snapshots V003 legados cargables) non cambia | Actualización de bases V003 sen perder nin reinterpretar datos |
| `V004MigrationTest` (:88–89) | Despois de `open()` sobre unha base V003 hai catro migracións e a versión 4 é `V004__i1_b3_persistence.sql` | `open()` tamén aplica V005: hai cinco filas | Esperar 5. Manter a :89, porque a versión 4 segue sendo V004 | V004 rexístrase co seu nome e checksum |
| `V004MigrationTest` (:94–104) | Os triggers de V003 seguen co mesmo texto, V004 engade 16 + 8 e o total é 168 | Despois de `open()` tamén se aplicou V005: total 170. Os 14 triggers recreados teñen o mesmo texto, así que a comparación con V003 segue pasando | Separar os dous contratos: (a) comprobar V004 illada migrando só `MIGRATIONS.subList(0, 4)`, como xa fai o test con `subList(0, 3)` para preparar V003, e manter alí 168 e todas as asercións; (b) deixar o efecto de `open()` (total 170) en M-2 | O que V004 engadiu e a preservación do texto dos triggers de V003 |

- A lista sae dunha procura en modo lectura nos tests de persistencia; antes de C5d-0 non se executou ningún test.
- Cada adaptación revísase con QC-1: o test debe seguir comprobando o mesmo contrato, non só unha cifra nova.
- Se durante C5d-0 aparece outro test afectado, débese engadir a esta táboa coa mesma análise antes de cambialo.
- `V004MigrationTest:185` (`version = 4` presente) e as asercións sobre bases V003 (`subList(0, 3)`) non dependen de
  V005.

## 4. Arquitectura

```
ibmi-domain ◄── ibmi-application ◄── ibmi-replay
    ▲              ▲  application.catalog         (C2, sen cambios)
    │              │  application.classification  (C4, sen cambios)
    │              │  application.extraction      (novo, C5d)
    └── ibmi-persistence-sqlite                    (API sen cambios; non depende de application)
                   ▲
           ibmi-extraction (novo; paquete ibmi.intelligence.extraction) → application + persistence-sqlite
```

### 4.1 `ibmi-application`, paquete `ibmi.intelligence.application.extraction`

| Tipo | Papel |
|---|---|
| `ExtractionRequest` | `snapshotId`, `runId`, `toolVersion`, perfil, orixe, se se pide o perfil do sistema e as listaxes (biblioteca, `ObjectTypeSelection`). Sen identificadores xerados |
| `ExtractionPlanner` | Función pura: pedido → `List<CatalogOperation>` en orde canónica (§5.1). Rexeita duplicados (`DuplicatePlanElement`) |
| `ExtractionOrchestrator` | Recibe `CatalogGateway` e `Clock`. Só usa `gateway.preflight` e `gateway.execute`. Monta un único `SnapshotBuilder` I1-B3 |
| `ExtractionResult` | `SnapshotCandidateReady(Snapshot)` \| `Rejected(PreflightResult.PlanRejected)` |
| `PlanCorrespondence` | `verify(originalPlan, snapshot)`: PS-1 e PS-2; o plan orixinal é obrigatorio (§2.1) |
| `StepAssumptionConflict` | DC-4 (§6.2) |
| Regra `C5D-T1-STEP-V1` | Paso T1 (§5.3) |

Non depende da persistencia nin de `ibmi-replay`. Non hai novas dependencias de terceiros.

### 4.2 `ibmi-extraction`, paquete `ibmi.intelligence.extraction`

| Tipo | Papel |
|---|---|
| `ExtractionService` | Recibe o orquestrador e o `SqliteSnapshotRepository`. Ver §7 |
| `ExtractionServiceResult` | `Persisted(Snapshot)` \| `NotExtracted(ExtractionResult.Rejected)` |
| `CandidateNotPersisted` | Excepción co candidato e a `PersistenceException` orixinal |

Non referencia `CatalogQueryProvider`: o gateway (co provedor inxectado) constrúeo quen compón (en C5d, os tests).
O paquete non pode ser `ibmi.intelligence.application.*` (garda 3 de C2: paquete partido).

### 4.3 POMs (alcance previsto, sen cambios agora)

- `src/backend/pom.xml`: `<module>ibmi-extraction</module>` despois de `ibmi-persistence-sqlite`.
- `ibmi-extraction/pom.xml`: produción `ibmi-application` e `ibmi-persistence-sqlite`; test `ibmi-domain` (test-jar)
  e JUnit herdado. O enforcer xa admite `ibmi.intelligence:*`.
- `ibmi-arch-tests/pom.xml`: dependencia de test de `ibmi-extraction`.

### 4.4 Gardas de arquitectura

| Garda | Comprobación |
|---|---|
| Política CORE | `ProductionModulesScanTest.POLICIES` engade `ibmi-extraction`. As gardas 2 e 4 de C2 percorren `POLICIES`, así que o cobren sen cambios |
| Chamadas ao provedor | Garda 2 de C2: só `application.catalog` invoca `execute(AuthorizedOperation)` |
| Sen provedor en `ibmi-extraction` | Garda nova: o bytecode de produción de `ibmi-extraction` non referencia `CatalogQueryProvider` |
| Dependencias | `application.extraction` non referencia `ibmi.intelligence.persistence` nin `ibmi.intelligence.replay`; `ibmi-extraction` non depende de `ibmi-replay` en produción |
| Paquete partido | Garda 3 de C2, que percorre todos os módulos do reactor |
| Determinismo (F-7) | Para `application.extraction`: prohibe as chamadas estáticas de `java/time/Clock` (`system*`, `tick*`…), calquera `now` de `java.time`, `System.currentTimeMillis` e `nanoTime`, `UUID` e os xeradores aleatorios da lista de C4. **Admite** o tipo `Clock` e `clock.instant()` sobre o reloxo inxectado |

**Límites da garda de determinismo.** Non pode demostrar que o `Clock` inxectado sexa fixo (a composición de produción
fornece o real e os tests un fixo), e herda os límites de m3 de C4: APIs fóra da lista, variables de ambiente, orde de
iteración non garantida, reflexión e valores construídos en tempo de execución. Non detecta todas as fontes de
indeterminismo.

**Reloxo:** a composición pasa o mesmo `Clock` ao gateway (tempo dos pasos) e ao orquestrador (`startedAt` e `endedAt`
da execución).

## 5. Fluxo e máquina de estados

### 5.1 Plan canónico

1. `SystemIdentity`, sempre (B2.2-2).
2. `SystemProfileProbe`, se se pide.
3. `ListLibraries`, sempre que haxa listaxes (colocación, §5.4, e agregado).
4. `ListObjects`, ordenadas por (biblioteca, `types.key()`) en orde de `String`.

### 5.2 Máquina de estados

```
REQUEST ──planner──► DuplicatePlanElement (excepción; 0 chamadas)
   │
PLANNED ──preflight──► Rejected(PlanRejected) (0 chamadas; sen run nin snapshot)
   │ Approved
RUNNING(i), para i = 1..N en orde:
   1. Decisión LibraryNotAllowed           → NotAttempted(POLICY, ALLOWED_LIBRARIES)            → seguinte
   2. LIST_OBJECTS sen *SYSBAS demostrado  → NotAttempted(PRIOR_FAILURE | PREREQUISITE_NOT_ESTABLISHED) (§5.4), sen chamar → seguinte
   3. gateway.execute(i):
      - ProviderInvocationException        → INTERRUPTED(PROVIDER_FAILURE | PROVIDER_CANNOT_SERVE)
      - NotSentByLibraryPolicy             → (xa cuberto en 1)
      - Sent → StepClassifier.classify(ctx, sent):
          Classified                       → paso → seguinte
          NotRepresentable T1              → paso C5D-T1-STEP-V1 → seguinte
          NotRepresentable R1–R4/CONFLICT  → INTERRUPTED(UNREPRESENTABLE_RESPONSE)
   4. Supostos do paso en conflito cos de outro paso → StepAssumptionConflict (excepción)
   5. Só se o elemento SystemIdentity produciu un paso (non houbo INTERRUPTED en 3):
      observada = ObservedSystemIdentity(Classified.identifiers() se o paso é Classified; List.of() se é T1)
                  unha única instancia (§5.5, n-1)
      IdentityGuard.check(profile.expectedIdentity(), observada).allowsExtraction()?
        si  → seguinte
        non, paso con identificadores           → IDENTITY_ABORT (caso B da §5.5)
        non, paso sen identificadores (T1, T2, FAILED) → IDENTITY_ABORT (caso C da §5.5; sempre UNCONFIRMED)
      Se o elemento SystemIdentity remata en INTERRUPTED (caso A da §5.5), non se avalía este punto.
INTERRUPTED (afterOrdinal = pasos creados) ou IDENTITY_ABORT:
   resto dos elementos → POLICY se a súa decisión é LibraryNotAllowed; se non, RUN_ABORTED. Ningunha chamada máis.
   Só IDENTITY_ABORT engade o diagnóstico TOOL sen ordinal C5D-IDENTITY-ABORT-V1 (§5.5); INTERRUPTED nunca o engade.
END: run FINISHED, ou ABORTED (interrupción ou identidade) → build()
     → PlanCorrespondence.verify(plan, snapshot) → SnapshotCandidateReady
Calquera outra excepción (erro do gateway C2-GATEWAY/C2-TOKEN, C4-CONTEXT, invariante do dominio, Error) → propágase:
sen candidato e sen persistencia.
```

- **Contexto de C4:** `StepContext.of(i, sistema, op)`; para LIST_OBJECTS, `StepContext.sysbasListing` **só** se o paso
  de enumeración desta execución deu para esa biblioteca unha `LibraryPlacement` con `listable()` (base SYSBAS).
- **Aborto por identidade:** sen interrupción e cun diagnóstico TOOL sen ordinal (§5.5, casos B e C). Un fallo que
  interrompe o propio elemento de identidade é unha interrupción normal (§5.5, caso A).
- **Execución e snapshot:** `ExtractionRun` coa orixe do pedido, `providers = [gateway.manifest().descriptor()]` (o
  preflight xa comprobou que é o provedor do perfil; resolve o pendente de C2 §7 para os snapshots de C5d), `startedAt`
  e `endedAt` do reloxo inxectado e o estado FINISHED ou ABORTED.

### 5.3 DC-1: paso T1 (`C5D-T1-STEP-V1`)

Entradas: a abstención `nr` (`NotRepresentable`), `tf = (TransportFailed) nr.response()`, o resultado `sent`
(`GatewayResult.Sent`), a operación `op` e o ordinal `i`.

- **Coherencia:** TRANSPORT_NOT_SENT esixe `tf.delivery()` = NOT_SENT, e TRANSPORT_UNDETERMINED esixe UNDETERMINED. Se
  non coinciden é un erro de contrato (`IllegalStateException`), non unha clasificación.
- **`RawArtifact`:** `tf.received()` sen cambios. En NOT_SENT está baleiro (C2-D14, que o dominio volve comprobar); en
  UNDETERMINED leva os bytes recibidos, sen descodificar.
- **`StepExecution.Executed`:**

| Campo | Valor |
|---|---|
| `channel` | `tf.channel()` |
| `deliveryReport` | NOT_SENT ou UNDETERMINED (D4 de C5b) |
| `sentText` | `null` |
| `attemptedText` | `tf.attemptedText()` |
| `outcome` | FAILED |
| `classificationRule` | `C5D-T1-STEP-V1` |
| `sqlState`, `sqlCode`, `rowCount` | `null` |
| `warnings` | baleira |
| `startedAt`, `durationMillis` | `sent.startedAt()`, `sent.durationMillis()` |
| `artifactHash` | `tf.received().hash()` |

- **`ExtractionStep`:** ordinal `i`; `op.id()`, a capacidade, o ámbito, os tipos e os parámetros da `CatalogOperation`
  (os mesmos que deriva C4); `assumptionIds` = os identificadores de `nr.sourceAssumptions()`, que se declaran no
  builder. Non se engade ningún suposto da regra.
- **Diagnósticos:** `nr.receivedDiagnostics()` e `nr.abstentionDiagnostic()`, reemitidos con `stepOrdinal = i` e
  todos os demais campos idénticos (m2 de C4). Non se crea ningún diagnóstico propio da regra: o paso cítaa en
  `classificationRule`.
- Sen evidencias nin observacións. Cobertura SCOPE_FAILED. A execución continúa.

### 5.4 DC-2: colocación SYSBAS non demostrada

O paso de enumeración é o elemento `ListLibraries` desta execución. As colocacións son `Classified.libraries()`, que
C4 só produce cando a enumeración é COMPLETED ou COMPLETED_WITH_WARNINGS e a correspondencia non falla. A biblioteca
búscase por igualdade literal exacta (C4 esixe nomes únicos na enumeración).

A táboa só se aplica a elementos `ListObjects` (OBJECT_INVENTORY de ámbito LIBRARY, R-3). Os demais elementos nunca
reciben PREREQUISITE_NOT_ESTABLISHED: execútanse, quedan en POLICY ou RUN_ABORTED, ou interrompen a execución segundo
a §5.2.

| Situación | Que se sabe | Representación | Cobertura |
|---|---|---|---|
| Biblioteca non permitida (en calquera momento) | Decisión do preflight | POLICY (E10 e INV-COV-4 teñen prioridade) | BY_POLICY |
| `ListLibraries` executada sen colocacións: FAILED, UNAUTHORIZED, UNAVAILABLE, T1 ou T2, ou correspondencia fallida | Un paso previo fallou de verdade | PRIOR_FAILURE, co detalle `enumeración <ordinal> <resultado>` | NOT_ATTEMPTED |
| `ListLibraries` interrompida, ou execución xa abortada | Execución ABORTED | RUN_ABORTED (aborto existente) | NOT_ATTEMPTED |
| Enumeración COMPLETED e biblioteca ausente | A enumeración completa non a lista | PREREQUISITE_NOT_ESTABLISHED, `NOT_ENUMERATED` | NOT_ATTEMPTED; `findLibrary` ABSENT (certo pola enumeración completa); obxectos UNKNOWN |
| Enumeración COMPLETED_WITH_WARNINGS e biblioteca non identificada | Enumeración parcial | PREREQUISITE_NOT_ESTABLISHED, `NOT_ENUMERATED` | NOT_ATTEMPTED; `findLibrary` UNKNOWN (SCOPE_PARTIAL); obxectos UNKNOWN |
| Colocación IASP | Namespace literal e diagnóstico `ASP-SYN-V1` | PREREQUISITE_NOT_ESTABLISHED, `IASP:<namespace>` | Fillo esperado NOT_ATTEMPTED → agregado PARTIAL |
| Colocación `*ASP_UNDETERMINED` | Diagnóstico `ASP-SYN-V1` | PREREQUISITE_NOT_ESTABLISHED, `ASP_UNDETERMINED` | igual |
| Colocación SYSBAS | Evidencia da fila | `ListObjects` enviada con `sysbasListing` | segundo o resultado |

- `PRIOR_FAILURE` só se usa cando existe un paso de enumeración que fallou. Nunca para unha colocación non soportada.
- `POLICY` e `CAPABILITY_UNAVAILABLE` non se usan: non hai unha regra de perfil nin unha `Capability` acreditada.
- Ningunha liña declara ausencia de obxectos: `InventoryQuery` só responde ABSENT con cobertura SCOPE_COMPLETE.

### 5.5 R-2: aborto por identidade

Mantense a decisión do deseño xeral de C5. Hai tres casos, que nunca se mesturan (m-3 e DR-1):

| Caso | Que produce a operación de identidade | Resultado |
|---|---|---|
| A | Unha interrupción, sen paso | Interrupción normal. Sen diagnóstico de aborto por identidade |
| B | Un paso con identificadores, e `IdentityGuard` rexeita a identidade (UNCONFIRMED ou MISMATCH) | ABORTED e diagnóstico TOOL sen ordinal |
| C | Un paso sen identificadores (T1, T2 ou FAILED), e `IdentityGuard` dá UNCONFIRMED | ABORTED e diagnóstico TOOL sen ordinal (DR-1, opción (a)) |

A diferenza fundamental: no caso A non hai ningún paso que `IdentityGuard` poida avaliar. No caso C si hai un paso,
aínda que non achegue identificadores. O aborto do caso C débese ao resultado de `IdentityGuard`, non a unha
interrupción do transporte.

**Caso A: falla a operación que obtén a identidade.** O elemento `SystemIdentity` remata nunha fila de interrupción
da §6.1:
- `ProviderInvocationException` → PROVIDER_FAILURE;
- causa `ProviderCannotServeOperation` → PROVIDER_CANNOT_SERVE;
- abstención R1–R4 ou ASSUMPTION_CONFLICT de C4 → UNREPRESENTABLE_RESPONSE.

Neste caso:
- aplícanse as regras normais de interrupción: `afterOrdinal` = 0, execución ABORTED e elementos posteriores
  RUN_ABORTED ou POLICY co detalle da interrupción;
- non hai paso de identidade nin identidade avaliable, e `IdentityGuard` non decide o aborto: o punto 5 da §5.2 non
  se executa;
- **non** se crea o diagnóstico `C5D-IDENTITY-ABORT-V1`;
- o snapshot é válido para B2.2-2, que admite unha interrupción do propio elemento de identidade. O `identityCheck`
  que recalcula `build()` co `ObservedSystemIdentity` baleiro é UNCONFIRMED, pero a causa do aborto é a interrupción.

**Casos B e C: o elemento de identidade produce un paso e `IdentityGuard` rexeita a identidade.**
`IdentityGuard.check(profile.expectedIdentity(), observada).allowsExtraction()` é falso:
- **Caso B:** o paso é `Classified` e achega identificadores. O estado é UNCONFIRMED ou MISMATCH.
- **Caso C:** o paso non achega identificadores:
  - un T1 (`C5D-T1-STEP-V1`, FAILED);
  - un T2 (paso SENT FAILED);
  - un `Classified` sen identificadores (FAILED, UNAUTHORIZED ou UNAVAILABLE).

  A identidade observada é a baleira.

**O estado do caso C é sempre UNCONFIRMED.** Comprobouse en `IdentityGuard` (`:52–96`):
- cunha identidade baleira non pode haber discrepancia;
- ningún identificador obrigatorio queda confirmado;
- `ExpectedIdentity` esixe polo menos un MANDATORY (`ExpectedIdentity:23`).

Os achados, ordenados por código, tipo e detalle, son:
- un `REQUIRED_IDENTIFIER_NOT_OBSERVED` por cada identificador esperado que debe coincidir, polo menos un
  (`IdentityGuard:55`);
- un `NO_MANDATORY_CONFIRMED` (`IdentityGuard:90`).

No caso C, o paso **conserva o seu resultado orixinal**: os campos de `C5D-T1-STEP-V1`, o paso T2 SENT FAILED ou o
`Classified` FAILED, UNAUTHORIZED ou UNAVAILABLE. Non se reclasifica nin se substitúe.

Nos casos B e C:

- **Non se crea ningún `ExtractionStep` ficticio:** o paso de identidade queda como se executou, e os elementos
  posteriores quedan RUN_ABORTED, ou POLICY se a biblioteca non está permitida, co detalle literal
  `identidade <ESTADO>`.
- **Non se crea ningunha `RunInterruption`:** a identidade non é unha resposta irrepresentable nin un fallo do
  provedor. B2.2-2 só admitiría unha interrupción do propio elemento de identidade, e aquí ese elemento é un paso.
- **Execución ABORTED.**
- **Créase un `Diagnostic`** coa causa e a trazabilidade dispoñible:

| Campo | Valor |
|---|---|
| `severity` | ERROR |
| `codeKind` | TOOL |
| `code` | `C5D-IDENTITY-ABORT:<ESTADO>`: UNCONFIRMED ou MISMATCH no caso B; sempre UNCONFIRMED no caso C |
| `messageLiteral` | Texto fixo co estado e os achados de `IdentityCheckResult.findings()` (código, tipo de identificador e detalle literal), na orde que devolve `IdentityGuard` |
| `stepOrdinal` | `null`: o aborto pertence á execución, non a un paso |
| `evidenceId` | `null` |
| `rule` | `C5D-IDENTITY-ABORT-V1` |

- O identificador calcúlase con `DIAGNOSTIC-ID-V1`, como todos. Como hai como moito un aborto por identidade, non
  colisiona.
- O dominio xa o admite: `SnapshotValidator` só comproba que os diagnósticos non estean duplicados e que, se levan
  ordinal ou evidencia, existan. Non fai falta ningún cambio no dominio nin en V005.
- O diagnóstico só repite o que xa está no `identityCheck` gardado e na mensaxe dos achados. Non engade feitos
  observados.
- **Coherencia con DC-1 e B2.2-2:**
  - no caso C, o paso T1 constrúese segundo `C5D-T1-STEP-V1` sen ningún cambio, e o aborto decídese despois, no punto 5
    da §5.2;
  - B2.2-2 admite que o paso de identidade estea executado (é o único permitido), esixe ABORTED e prohibe executar
    calquera outro paso, e iso é o que se produce;
  - o caso C non é unha interrupción: non hai `RunInterruption`, así que `afterOrdinal` non se aplica.
- **PS-1:** nos casos B e C hai N pasos (o 1 é o de identidade; os demais, RUN_ABORTED ou POLICY) e ningunha
  interrupción, así que cada elemento do plan aparece exactamente unha vez. No caso A hai N−1 pasos e a interrupción
  representa o elemento 1 (`afterOrdinal` = 0).
- **O fixture histórico `TestSnapshots.abortedUnconfirmed`** (I1-B2) é un caso C sen este diagnóstico:
  - representa o comportamento histórico anterior a C5d e forma parte dos golden protexidos;
  - **non se modifica nin se rexenera** para axustar o seu contido ou o seu hash ao comportamento novo;
  - segue sendo válido e cargable;
  - non determina o resultado esperado de C5d, que queda cuberto especificamente por O-32.

**Código do diagnóstico (n-3).** Revisei os códigos TOOL existentes. Conviven dúas formas e ningunha é obrigatoria:
- **C4:** o código é `<REGRA-VERSIÓN>:<motivo>` e a regra é o mesmo identificador versionado. Exemplos:
  `MAP-SYN-V1:<motivo>` (`ColumnMapper:66`), `ASP-SYN-V1:UNSUPPORTED_IASP` (`AspSynV1:33`) e
  `CLASSIFY-SYN-V1:<motivo>` (`StepClassifier:213`).
- **C5b, no dominio:** o código vai sen versión e a versión vai só na regra. Exemplos: `C5-ASSUMPTION-CONFLICT` e
  `C5-ARTIFACT-NOT-PRESERVED`, coa regra `C5-ASSUMPTIONS-V1` (`SnapshotBuilder:62–66`).
- Os códigos de `LocalFailureReport` son os do provedor.

`Diagnostic` non impón ningún formato ao código; só esixe que `codeKind` e `code` vaian xuntos. O código aprobado
`C5D-IDENTITY-ABORT:<ESTADO>` coa regra `C5D-IDENTITY-ABORT-V1` segue a forma de C5b (versión só na regra), cun
sufixo `:<ESTADO>` como os de C4. **Consérvase sen cambios:** o sufixo `-V1` no código non forma parte de ningunha
convención obrigatoria.

**Unha única identidade observada (n-1).** A semántica de `build()` comprobouse no código:
- `SnapshotBuilder.observedIdentity(…)` garda a instancia que recibe; se non se chama, usa
  `new ObservedSystemIdentity(List.of())` (`SnapshotBuilder:75`, `:151`);
- `build()` volve calcular `IdentityGuard.check(profile.expectedIdentity(), observedIdentity)` e garda o resultado
  (`SnapshotBuilder:245–246`);
- `SnapshotValidator` esixe que o `identityCheck` gardado sexa igual ao recalculado (regra A1.2.2, `:107`);
- `IdentityGuard.check` é unha función estática e pura.

Requisito: o orquestrador constrúe **unha única instancia** de `ObservedSystemIdentity`, cos identificadores
(`Classified.identifiers()`) do paso de identidade, e usa exactamente esa instancia:
- para decidir o punto 5 da §5.2, con `IdentityGuard.check(profile.expectedIdentity(), observada)`, usando o mesmo
  `ConnectionProfile` que entrega ao builder;
- para `SnapshotBuilder.observedIdentity(observada)`, chamado unha vez.

Non se reconstrúe a identidade noutro punto. Así, o estado que decide o aborto e o que contén o diagnóstico coinciden
co `identityCheck` do snapshot. A regra A1.2.2 non detecta unha diverxencia entre a decisión do orquestrador e o
snapshot: por exemplo, un aborto decidido con UNCONFIRMED nun snapshot cuxo `identityCheck` diga MATCH. Por iso a
cobre o test O-30.

**DR-1, decisión aprobada: opción (a).** Un paso de identidade sen identificadores (T1, T2 ou FAILED) para o que
`IdentityGuard` devolve UNCONFIRMED produce tamén aborto por identidade co diagnóstico TOOL sen ordinal. É o caso C
da táboa do principio desta sección.
- O diagnóstico describe a decisión de `IdentityGuard` e os seus achados, non datos da operación. O fallo da operación
  queda no propio paso.
- Todo aborto por identidade sen interrupción leva así unha explicación explícita.
- A decisión non require cambios no dominio nin en V005. Cóbrea O-32 (§9.3).

## 6. Correspondencia C2/C4 → I1-B3, supostos e diagnósticos

### 6.1 Táboa

| Resultado | Representación | Execución | Supostos | Diagnósticos | Cobertura |
|---|---|---|---|---|---|
| `Classified` (R5–R10, correspondencia fallida) | `Classified.step` | continúa | `Classified.assumptions` | os de C4 (xa co ordinal) | segundo o resultado |
| `Classified` T2 (SENT_NO_RESPONSE, INTERRUPTED) | paso SENT, FAILED | continúa | orixe + `PV-C4-CLS-TRANSPORT` | informe local co ordinal | SCOPE_FAILED |
| T1 TRANSPORT_NOT_SENT | paso `C5D-T1-STEP-V1`, NOT_SENT | continúa | orixe | recibidos e abstención, co ordinal | SCOPE_FAILED |
| T1 TRANSPORT_UNDETERMINED | paso `C5D-T1-STEP-V1`, UNDETERMINED | continúa | orixe | igual | SCOPE_FAILED |
| R1, R2, R3, R4 | interrupción UNREPRESENTABLE_RESPONSE, SENT | ABORTED | orixe = exactamente `sourceAssumptions` | recibidos e abstención, sen ordinal | nota `(INTERRUPTED:…)` só se é a listaxe dun fillo esperado |
| ASSUMPTION_CONFLICT (de C4) | igual | ABORTED | igual | igual | igual |
| `ProviderInvocationException` | interrupción PROVIDER_FAILURE, UNDETERMINED | ABORTED | ningún | ningún | igual |
| causa `ProviderCannotServeOperation` | interrupción PROVIDER_CANNOT_SERVE, UNDETERMINED | ABORTED | ningún | ningún | igual |
| `NotSentByLibraryPolicy` | NotAttempted POLICY | continúa | — | — | BY_POLICY |
| PRIOR_FAILURE | NotAttempted, sen chamar | continúa | — | — | NOT_ATTEMPTED |
| PREREQUISITE_NOT_ESTABLISHED (só `ListObjects`, OBJECT_INVENTORY/LIBRARY) | NotAttempted, sen chamar | continúa | — | — | NOT_ATTEMPTED |
| Identidade con identificadores UNCONFIRMED ou MISMATCH (caso B da §5.5) | paso de identidade tal como se executou; sen interrupción | ABORTED | os do paso | `C5D-IDENTITY-ABORT:<ESTADO>`, TOOL, sen ordinal | a do paso de identidade |
| Paso de identidade sen identificadores: T1, T2 ou FAILED (caso C da §5.5, DR-1 (a)) | paso de identidade co seu resultado orixinal; sen interrupción | ABORTED | os do paso | os do propio paso (T1 ou T2) e `C5D-IDENTITY-ABORT:UNCONFIRMED`, TOOL, sen ordinal | a do paso de identidade (SCOPE_FAILED) |
| Interrupción do propio elemento de identidade (caso A da §5.5) | as filas de interrupción anteriores, `afterOrdinal` = 0 | ABORTED | os da fila | os da fila; **nunca** `C5D-IDENTITY-ABORT` | as da fila |
| Elementos posteriores a un aborto | RUN_ABORTED ou POLICY | — | — | — | NOT_ATTEMPTED ou BY_POLICY |
| `PlanRejected` | `Rejected`, sen run | — | — | — | — |
| `StepAssumptionConflict` | excepción, sen candidato | — | — | — | — |
| Fallo de `build()` | excepción, sen candidato | — | — | — | — |
| Fallo de `save()` | `CandidateNotPersisted` | — | — | — | — |

**Interrupción UNREPRESENTABLE_RESPONSE** (§4.3 de C5b):
- `sentText` é o de `Responded` ou o `attemptedText` dun T2, e `received` son os bytes de `Responded` ou o `received`
  de `TransportFailed`;
- `abstentionReason` = `nr.reason().name()`, `classificationRule` = `CLASSIFY-SYN-V1`;
- `detail` = a mensaxe literal de `nr.abstentionDiagnostic()`.

**Interrupcións do provedor:**
- `detail` = `ProviderInvocationException.MESSAGE`, a mensaxe fixa: o texto da causa non é determinista e non se
  copia;
- sen textos, sen supostos e sen bytes.

O fluxo nunca produce UNREPRESENTABLE_RESPONSE con entrega distinta de SENT: T1 sempre vai á súa fila, e C4 abstense en
T1 antes de mirar os supostos.

### 6.2 Supostos

- **Procedencia:**
  - pasos clasificados: `Classified.assumptions` (orixe e `PV-C4-*`);
  - pasos T1: `nr.sourceAssumptions()`;
  - interrupción: exactamente `nr.sourceAssumptions()` (nunca supostos doutros pasos nin de C4).
- **Momento:** todo se entrega ao builder antes da única chamada a `build()` (O4). Non hai unha segunda fase.
- **Dentro de `build()`:** a resolución `C5-ASSUMPTIONS-V1` de C5b (conflitos da orixe da interrupción e DB-4) non
  cambia.
- **Entre pasos (DC-4):** antes de declarar os supostos dun paso, o orquestrador comproba os xa declarados por pasos
  anteriores. Se un identificador ten outro enunciado, lanza `StepAssumptionConflict(assumptionId,
  enunciadoDeclarado, ordinalDeclarante, enunciadoNovo, ordinalNovo)`.
  - É unha `RuntimeException` propia de `application.extraction`: non é unha `ProviderInvocationException` (C2, que se
    representa como interrupción) nin unha `NotRepresentable` (un valor de C4, non unha excepción).
  - Non hai candidato nin persistencia. Sen esta comprobación, `SnapshotBuilder.assumption` lanzaría unha violación de
    modelo sen contexto.
- **PD-12:** os pasos sintéticos citan polo menos un suposto (C3-D3). A interrupción con bytes cita os supostos
  citables ou aplícase DB-4, que resolve `build()`.

### 6.3 Diagnósticos e trazabilidade

- Os diagnósticos dun paso (clasificado ou T1) levan o seu ordinal. Como o ordinal forma parte do identificador
  (`DIAGNOSTIC-ID-V1`), dous T1 iguais en pasos distintos non colapsan (m2 de C4).
- Os da interrupción van sen ordinal; como hai como moito unha interrupción, non colisionan.
- O do aborto por identidade (§5.5) vai sen ordinal e ten un `code` e unha `rule` propios. Unha execución abortada
  pola identidade non chega a ter interrupción, así que tampouco colisiona.
- Trazabilidade plan → snapshot: PS-1 por posición, só co plan orixinal (§2.1). Diagnóstico → paso: o ordinal.
  Interrupción → elemento: k+1. Aborto por identidade → o diagnóstico TOOL, o `identityCheck` gardado e o detalle dos
  pasos posteriores.

### 6.4 Cobertura

- Toda a cobertura sae de `CoverageRecord.fromStep` e do agregado. Non se crean rexistros a man.
- O agregado declárase se e só se `ListLibraries` ten paso. Unha enumeración interrompida non xera agregado, como no
  golden `c5b-not-preserved`.
- Bibliotecas listables: segundo o resultado. Non listables ou sen colocación: SCOPE_NOT_ATTEMPTED, e o agregado queda
  PARTIAL ou NOT_ATTEMPTED.
- Enumeración completa fronte a parcial: só a completa permite ABSENT para unha biblioteca. A parcial deixa UNKNOWN.
- Nunca se declara ABSENT sen cobertura concluínte.

## 7. Persistencia e atomicidade

`ExtractionService.extract(request)`:

| Resultado do orquestrador | Acción | Resultado do servizo |
|---|---|---|
| `Rejected` | 0 chamadas a `save()` | `NotExtracted(rejected)` |
| `SnapshotCandidateReady` e `save()` remata | exactamente 1 chamada | `Persisted(snapshot)`, construído só despois de que `save()` volva sen erro |
| `SnapshotCandidateReady` e `save()` falla | exactamente 1 chamada | lanza `CandidateNotPersisted(candidate, cause)` |
| Excepción do orquestrador | 0 chamadas | propágase |

**`CandidateNotPersisted`: excepción, non resultado tipado.** É a única opción recomendada:
- un fallo de `save()` é un fallo de infraestrutura, non un resultado normal da extracción;
- o deseño xeral de C5 pediu non engadir `NotPersisted` nin `Failed` aos resultados;
- unha excepción non se pode ignorar en silencio, mentres que un terceiro caso de resultado podería tratarse coma un
  éxito.

A excepción:
- leva o candidato inmutable (`SnapshotCandidateReady`) e a `PersistenceException` orixinal como causa (`getCause()`,
  a mesma instancia);
- a súa mensaxe é fixa e non afirma persistencia.

Ningún resultado afirma que exista un snapshot gardado antes de que `save()` volva sen erro.

**Atomicidade:** é a de C5c. Unha transacción, rollback, ningunha fila WRITING residual; os rexeitamentos previos
(D-5, MODEL, B5.4) prodúcense antes de abrir a transacción. O estado do provedor e do gateway nunca se le: o snapshot
só se constrúe cos valores de `GatewayResult`.

## 8. Fronteira C5d / C5e / C6

- **C5d:** planificador, orquestrador, composición e persistencia do candidato, con provedores sintéticos directos
  nos tests (implementacións de proba de `CatalogQueryProvider`, espías e stubs), sempre a través de `CatalogGateway`.
- **C5e:** integración específica do replay co orquestrador e a persistencia, fixtures `replay-c5` e pegada do
  conxunto.
- **C6:** corpus e validación experimental.

## 9. Matriz de tests

Tipos: U = unitario; I = integración; M = migración; A = arquitectura. Columna **CA**: condición de aceptación da
§9.0 que cobre o test. Se o test non cobre ningunha das seis, a columna leva «—».

### 9.0 Condicións de aceptación CA-8.1–CA-8.6

Son as seis condicións que se pediron na encomenda de deseño. Numéranse **CA-8.n** para non confundilas coa §8 deste
documento (fronteira C5d/C5e/C6). As referencias da matriz e das subetapas apuntan aquí.

| CA | Condición | Contrato exacto | Tests |
|---|---|---|---|
| CA-8.1 | **V005** | Preservación das filas, dos triggers e das claves foráneas; `foreign_key_check` antes do commit; rollback completo ante un fallo | M-1 (filas e bytes), M-2 (triggers), M-3 (columnas, clave primaria, claves foráneas propias e fillas), M-5 (rollback), M-6 (`foreign_key_check`) |
| CA-8.2 | **Compatibilidade I1-B2** | PREREQUISITE_NOT_ESTABLISHED rexéitase para I1-B2 no dominio e na persistencia (escritura, carga e integridade) | D-2 (dominio), D-3 (trigger), D-4 (`load()` e `IntegrityChecker`) |
| CA-8.3 | **Enumeración incompleta** | Unha biblioteca non enumerada nun resultado parcial nunca se declara ausente | O-20 |
| CA-8.4 | **SYSBAS** | Non se crea ningún `StepContext` con `*SYSBAS` sen evidencia de colocación SYSBAS desa biblioteca nesta execución | O-22 |
| CA-8.5 | **Atomicidade** | `CandidateNotPersisted` conserva o candidato e a causa, non afirma persistencia e non deixa filas residuais | C-6 |
| CA-8.6 | **Documentación** | A ampliación do vocabulario de I1-B3 queda documentada en C5d (§1.1) sen modificar o documento pechado `I-1_C5B.md` | Sen test automático: comprobación documental en C5d-4 (§1.1 presente e `I-1_C5B.md` sen cambios en Git) |

Algúns tests relacionados quedan fóra destas condicións, porque cobren outros contratos:
- M-4 (carga cos hashes orixinais), M-7 (fallo pechado) e M-8 (xerador) cobren a compatibilidade e a reprodutibilidade
  de V005, non os puntos de CA-8.1.
- D-7, D-8 e D-9 cobren R-3, non CA-8.2.
- O-18, O-19 e O-21 cobren DC-2; contribúen a CA-8.4, pero a súa comprobación directa é O-22.

### 9.1 V005 e dominio (C5d-0)

| ID | Intención | Contrato | CA | Módulo | Tipo |
|---|---|---|---|---|---|
| M-1 | Base V004 con datos (I1-B2 e I1-B3, incluídos os fixtures legados V002 e V003) → V005: mesmas filas en todas as táboas e mesmos bytes | preservación | CA-8.1 | persistence | M |
| M-2 | Os 14 triggers recreados teñen o mesmo texto que en V004; os dous novos existen; total 170 despois de `open()` | preservación de triggers | CA-8.1 | persistence | M |
| M-3 | Columnas, clave primaria, CHECK, as dúas claves foráneas propias (`snapshot`, `raw_artifact`) e as 7 fillas de `extraction_step` iguais salvo o CHECK ampliado; `foreign_key_check` baleiro | esquema | CA-8.1 | persistence | M |
| M-4 | Os snapshots antigos cárganse e verifícanse cos hashes orixinais, tamén despois de reabrir | compatibilidade | — | persistence | M |
| M-5 | Unha V005 de proba que falla a metade → rollback completo: triggers, táboas, claves foráneas e `autocommit` restaurados, e a base segue íntegra (`integrity_check` e `IntegrityChecker`) | atomicidade da migración | CA-8.1 | persistence | M |
| M-6 | Unha V005 de proba que rompe unha clave foránea → rexeitada por `foreign_key_check` e sen aplicarse | FK | CA-8.1 | persistence | M |
| M-7 | Un programa con catro migracións ante unha base con V005 → `MIGRATION`, falla pechado | compatibilidade | — | persistence | M |
| M-8 | Os xeradores `--check` de V004 e de V005 dan OK | reprodutibilidade | — | persistence | M |
| D-1 | I1-B3 con PREREQUISITE_NOT_ESTABLISHED nun paso OBJECT_INVENTORY/LIBRARY válido; cobertura NOT_ATTEMPTED e a razón literal | dominio | — | domain | U |
| D-2 | I1-B2 con PREREQUISITE_NOT_ESTABLISHED → violación de modelo | dominio | CA-8.2 | domain | U |
| D-3 | Inserción SQL dun paso PREREQUISITE_NOT_ESTABLISHED nun snapshot I1-B2 → rexeitado polo trigger | persistencia | CA-8.2 | persistence | I |
| D-4 | Base manipulada (I1-B2 con ese motivo) → `load()` falla e `IntegrityChecker` dá MODEL_COHERENCE | carga | CA-8.2 | persistence | I |
| D-5 | Golden I1-B2 e I1-B3 iguais byte a byte; formas canónicas sen cambios | hashes | — | domain | U |
| D-6 | Round-trip `save`/`load` dun I1-B3 con PREREQUISITE_NOT_ESTABLISHED, reapertura e `IntegrityChecker` ok | persistencia I1-B3 | — | persistence | I |
| D-7 | I1-B3 con PREREQUISITE_NOT_ESTABLISHED noutra capacidade (SYSTEM_IDENTITY, SYSTEM_PROFILE, LIBRARY_INVENTORY) ou en OBJECT_INVENTORY de ámbito SYSTEM → violación de modelo (un caso por combinación) | R-3, dominio | — | domain | U |
| D-8 | Inserción SQL do mesmo motivo nun paso I1-B3 fóra de OBJECT_INVENTORY/LIBRARY → rexeitada por `trg_extraction_step_prerequisite_scope`. As filas deben cumprir os demais triggers, para que só poida fallar este | R-3, persistencia | — | persistence | I |
| D-9 | Base manipulada (I1-B3 con ese motivo fóra de OBJECT_INVENTORY/LIBRARY) → `load()` falla e `IntegrityChecker` dá MODEL_COHERENCE | R-3, carga | — | persistence | I |

### 9.2 Planificador e PS-2 (C5d-1)

| ID | Intención | Contrato | CA | Módulo | Tipo |
|---|---|---|---|---|---|
| P-1 | Plan canónico: identidade, perfil, bibliotecas e listaxes ordenadas | §5.1 | — | application | U |
| P-2 | Pedido duplicado → `DuplicatePlanElement`, sen preflight nin chamadas | PS-2 | — | application | U |
| P-3 | `(TLIBA, ALL)` e `(TLIBA, *PGM)` son elementos distintos | PS-2 | — | application | U |
| P-4 | Reconstrúe **dentro do propio test** o escenario de `InventoryQueryTest.e13RetryAfterFailureStaysUnknown` (pasos 4 e 7 coa mesma clave). Non hai fixture reutilizable: e13 constrúe o snapshot no corpo do test. O snapshot é válido e `PlanCorrespondence.verify(plan, snapshot)`, cun plan de claves repetidas, compara por posición | PS-2 e PD-5 | — | application | U |
| P-5 | A clave canónica é o `CanonicalJson` literal de `{operation, parameters}` | PS-2 | — | application | U |

### 9.3 Orquestrador (C5d-2)

Todos comproban o `ExtractionResult` e o snapshot en memoria. Ningún usa `ExtractionService` nin a persistencia
(n-5).

| ID | Intención | Contrato | CA | Módulo | Tipo |
|---|---|---|---|---|---|
| O-1 | Plan rexeitado (STRICT) → `Rejected` con todas as decisións, 0 chamadas | C2-D8 | — | application | U |
| O-2 | O espía non rexistra ningunha chamada antes de que remate o preflight | C2-D8 | — | application | U |
| O-3 | Biblioteca non permitida → POLICY, tamén despois dun aborto | E10, INV-COV-4 | — | application | U |
| O-4 | Execución secuencial, unha chamada por elemento enviado | gateway | — | application | U |
| O-5 | `Classified` → paso e continúa (R5–R10, correspondencia fallida) | §6.1 | — | application | U |
| O-6 | T2 SENT_NO_RESPONSE e INTERRUPTED → paso SENT FAILED, continúa | §6.1 | — | application | U |
| O-7 | T1 NOT_SENT → os campos exactos de §5.3, artefacto baleiro, diagnósticos co ordinal (só cambia `stepOrdinal`), e o seguinte elemento execútase | DC-1 | — | application | U |
| O-8 | T1 UNDETERMINED → igual, cos bytes sen descodificar | DC-1 | — | application | U |
| O-9 | Dous T1 iguais en pasos distintos → diagnósticos con identificadores distintos | m2 de C4 | — | application | U |
| O-10 | R1, R2, R3 e R4 (un test por motivo) → interrupción SENT, posteriores RUN_ABORTED ou POLICY | §6.1 | — | application | U |
| O-11 | ASSUMPTION_CONFLICT de C4 → interrupción | §6.1 | — | application | U |
| O-12 | `ProviderInvocationException` → PROVIDER_FAILURE, sen supostos nin textos | §6.1 | — | application | U |
| O-13 | Causa `ProviderCannotServeOperation` → PROVIDER_CANNOT_SERVE | D8 | — | application | U |
| O-14 | Despois dun aborto, as chamadas son exactamente k+1 | §5.2 | — | application | U |
| O-15 | A procedencia da orixe da interrupción é exactamente `sourceAssumptions` | §4.3 de C5b | — | application | U |
| O-16 | Nunca se produce UNREPRESENTABLE_RESPONSE con entrega distinta de SENT (todas as filas) | integración C4–C5d | — | application | U |
| O-17 | PD-12: interrupción con bytes citables, e DB-4 | DB-1, DB-4 | — | application | U |
| O-18 | Enumeración FAILED, T1, T2 e correspondencia fallida → listaxes PRIOR_FAILURE, sen chamadas | DC-2 | — | application | U |
| O-19 | Enumeración completa sen a biblioteca → PREREQUISITE_NOT_ESTABLISHED; `findLibrary` ABSENT e obxectos UNKNOWN | DC-2 | — | application | U |
| O-20 | Enumeración parcial sen a biblioteca → PREREQUISITE_NOT_ESTABLISHED; `findLibrary` e obxectos UNKNOWN, nunca ABSENT | DC-2 | CA-8.3 | application | U |
| O-21 | IASP e `*ASP_UNDETERMINED` → PREREQUISITE_NOT_ESTABLISHED; agregado PARTIAL | DC-2 | — | application | U |
| O-22 | Gateway espía: ningún `StepContext` con `*SYSBAS` sen unha colocación SYSBAS desa biblioteca nesta execución; e ningún envío | DC-2 | CA-8.4 | application | U |
| O-23 | Conflito de supostos entre pasos → `StepAssumptionConflict` co identificador, os dous enunciados e os dous ordinais; sen candidato | DC-4 | — | application | U |
| O-24 | Conflito entre a orixe da interrupción e un suposto declarado → resolución C5b (diagnóstico), sen excepción | C5b §5 | — | application | U |
| O-25 | Caso B: paso `Classified` de identidade **con identificadores** que `IdentityGuard` rexeita, con estado UNCONFIRMED ou MISMATCH (un test por estado) → aborto ABORTED, sen interrupción nin paso ficticio; un único diagnóstico TOOL sen ordinal cos campos da §5.5 e os achados de `IdentityGuard`; posteriores RUN_ABORTED ou POLICY; ningunha chamada despois da identidade | R-2, B2.2-2 | — | application | U |
| O-26 | Fallo de `build()` → excepción, sen candidato | §7 | — | application | U |
| O-27 | Dúas execucións cun reloxo fixo → os mesmos hashes | determinismo | — | application | U |
| O-28 | `run.providers` contén o provedor do perfil | C2 §7 | — | application | U |
| O-29 | DC-2 nunca produce PREREQUISITE_NOT_ESTABLISHED para un elemento que non sexa `ListObjects` | R-3 | — | application | U |
| O-30 | Unha única `ObservedSystemIdentity` (n-1, n-6). Con identidades MATCH, WEAKENED, UNCONFIRMED e MISMATCH, e cun paso sen identificadores: `snapshot.observedIdentity()` é igual á instancia avaliada polo orquestrador; a execución acaba ABORTED sen interrupción se e só se `!snapshot.identityCheck().status().allowsExtraction()`; e, cando hai diagnóstico de aborto, o seu `<ESTADO>` é `snapshot.identityCheck().status()`. Detecta a diverxencia que A1.2.2 non ve (§5.5). Non repite as asercións de forma de O-25 nin de O-32 | R-2, n-1 | — | application | U |
| O-31 | Caso A: o elemento de identidade é interrompido (PROVIDER_FAILURE, PROVIDER_CANNOT_SERVE e unha abstención R1) → interrupción con `afterOrdinal` = 0, posteriores RUN_ABORTED ou POLICY e **ningún** diagnóstico `C5D-IDENTITY-ABORT`; o snapshot supera B2.2-2 | m-3, B2.2-2 | — | application | U |
| O-32 | Caso C (DR-1 (a)): paso de identidade **sen identificadores**, un test por variante (T1 NOT_SENT, T1 UNDETERMINED, T2 e `Classified` FAILED). Comproba: (1) o paso conserva o seu resultado orixinal (campos de `C5D-T1-STEP-V1`, SENT FAILED ou o `Classified`); (2) non hai `RunInterruption`; (3) hai un único diagnóstico TOOL con `stepOrdinal` nulo; (4) `code` = `C5D-IDENTITY-ABORT:UNCONFIRMED` e `rule` = `C5D-IDENTITY-ABORT-V1`; (5) a mensaxe contén os achados `REQUIRED_IDENTIFIER_NOT_OBSERVED` (un por identificador esperado que debe coincidir) e `NO_MANDATORY_CONFIRMED`; (6) a execución é ABORTED; (7) os elementos posteriores quedan RUN_ABORTED ou POLICY co detalle `identidade UNCONFIRMED`, sen máis chamadas; (8) hai N pasos, ningún ficticio, e `PlanCorrespondence.verify(plan, snapshot)` dá correcto | DR-1, R-2, B2.2-2, PS-1 | — | application | U |
| O-33 | Coherencia interna de DC-1: unha `NotRepresentable` construída a man con TRANSPORT_NOT_SENT e entrega UNDETERMINED (ou ao revés) → `IllegalStateException` da regra `C5D-T1-STEP-V1`, sen paso nin candidato (§5.3) | DC-1 | — | application | U |

### 9.4 PS-1, composición e persistencia (C5d-1, C5d-3 e C5d-4)

| ID | Intención | Contrato | CA | Módulo | Tipo | Subetapa |
|---|---|---|---|---|---|---|
| C-1 | `PlanCorrespondence.verify(originalPlan, snapshot)` co plan orixinal conservado polo test e o snapshot **cargado**: interrupción no primeiro, no medio e no último elemento, sen interrupción e aborto por identidade (casos B e C, co diagnóstico TOOL despois de recargar) | PS-1, R-2 | — | extraction | I | C5d-4 |
| C-2 | Un snapshot alterado (paso desprazado ou parámetro distinto) ou un plan distinto (outra orde, outra lonxitude) → `verify` falla | PS-1 | — | application | U | C5d-1 |
| C-3 | `Rejected` → 0 chamadas a `save` | DC-3 | — | extraction | I | C5d-3 |
| C-4 | Candidato → exactamente 1 `save`, `Persisted`, e o snapshot cargado é igual | DC-3 | — | extraction | I | C5d-3 |
| C-5 | Reapertura e `IntegrityChecker` ok para cada caso da §6.1 que produce candidato | C5c | — | extraction | I | C5d-3 |
| C-6 | `save` falla (B5.4, D-5 e fallo dentro da transacción mediante un trigger de proba) → `CandidateNotPersisted` co mesmo candidato e a mesma causa (`getCause()`, mesma instancia); a mensaxe non afirma persistencia; sen filas en ningunha táboa | §7 | CA-8.5 | extraction | I | C5d-3 |
| C-7 | `StepAssumptionConflict` → 0 chamadas a `save` | DC-4 | — | extraction | I | C5d-3 |
| C-8 | `verify` cun plan nulo → erro de contrato; non hai variante só co snapshot | PS-1 | — | application | U | C5d-1 |

### 9.5 Arquitectura (C5d-4)

| ID | Intención | Contrato | Módulo | Tipo |
|---|---|---|---|---|
| A-1 | `ibmi-extraction` está en `POLICIES` como CORE; as gardas 2 e 4 cóbreno | Política CORE do módulo novo (§4.4) e gardas 2 (chamadas ao provedor) e 4 (reflexión) de C2 | arch-tests | A |
| A-2 | `ibmi-extraction` non referencia `CatalogQueryProvider` (con sensibilidade) | DC-3: o provedor só se inxecta no gateway; `ibmi-extraction` non o toca (§4.2) | arch-tests | A |
| A-3 | `application.extraction` non referencia a persistencia nin o replay | Separación orquestración/persistencia (§4.1, §4.4) | arch-tests | A |
| A-4 | Paquete partido: ningunha clase de `ibmi-extraction` en `ibmi/intelligence/application` | Garda 3 de C2 (§4.2) | arch-tests | A |
| A-5 | Garda de determinismo: detecta `Clock.system*`, `now`, `currentTimeMillis`, `nanoTime`, `UUID` e os xeradores aleatorios, cunha clase de proba por caso; admite un `Clock` inxectado e `instant()` | F-7 (§4.4) | arch-tests | A |

### 9.6 Contaxe

| Grupo | M | D | P | O | C | A | Total |
|---|---|---|---|---|---|---|---|
| Tests | 8 | 9 | 5 | 33 | 8 | 5 | **68** |

CA-8.1 a CA-8.5 teñen tests asociados na §9.0. CA-8.6 é unha comprobación documental, non un test, e non se conta. Fronte á versión auditada (64), os catro novos son O-30, O-31, O-32 e O-33.

## 10. Ficheiros previstos e subetapas

| Subetapa | Ficheiros | Depende de | Criterio de aceptación |
|---|---|---|---|
| C5d-0 | `NotAttemptedReason`, `SnapshotValidator` (rama I1-B2 e regra de alcance R-3), `scripts/generate-v005-i1b3-prerequisite-scope.js`, `V005__i1_b3_prerequisite_scope.sql`, `MigrationRunner`, `SqliteSnapshotRepository` (`WRITABLE_MODELS`, `modelCoherence`), tests M-1…M-8 e D-1…D-9, adaptacións QC-1 dos tests existentes da táboa da §3.4 e os SQL de proba de V005 | — | M e D en verde; CA-8.1 e CA-8.2; golden sen cambios; `--check` de V004, V005 e C4 OK |
| C5d-1 | `application/extraction/{ExtractionRequest, ExtractionPlanner, DuplicatePlanElement, PlanCorrespondence}`, tests P, C-2 e C-8 | C5d-0 | P, C-2 e C-8 en verde |
| C5d-2 | `{ExtractionOrchestrator, ExtractionResult, StepAssumptionConflict}` (incluída a regra T1) e tests O-1…O-33 | C5d-1 | Tests O en verde; CA-8.3 e CA-8.4. Un test por cada fila da §6.1 que produce o orquestrador (todas salvo «Fallo de `save()`», que é de C5d-3) e o de procedencia (`I-1_C5B.md` §4.3). Comproba a máquina de estados e o `ExtractionResult`; non usa composición nin persistencia |
| C5d-3 | `ibmi-extraction/{pom.xml, ExtractionService, ExtractionServiceResult, CandidateNotPersisted}`, o `pom.xml` raíz e tests C-3…C-7 | C5d-2 | C-3…C-7 en verde; CA-8.5: `save` exactamente unha vez, `CandidateNotPersisted` co candidato e a causa e sen filas residuais |
| C5d-4 | Test C-1, comprobación documental CA-8.6, gardas A-1…A-5 (`ProductionModulesScanTest`, `ibmi-arch-tests/pom.xml`, a garda nova) e actualización deste documento co estado real | C5d-3 | dúas execucións de `./mvnw -B clean verify` con JDK 21.0.12.1 en BUILD SUCCESS, `failIfNoTests`, ningunha suite reducida, golden e fixtures sen cambios e sen `install` |

`PlanCorrespondence` vai en C5d-1 porque o orquestrador de C5d-2 chama a `verify(plan, snapshot)` antes de devolver
o candidato (§5.2). A súa validación final con snapshots cargados e o plan orixinal conservado polo test está en C5d-4
(C-1).

## 11. Riscos e limitacións

- **F-6:** a versión da allowlist (`ALLOWLIST-I1-V1`) non se garda no snapshot. I1-B3 non ten onde, e non se amplía
  o modelo.
- **F-7:** a garda de determinismo ten os límites da §4.4.
- **Vocabulario de I1-B3 ampliado despois do seu peche** (§1.1). Mitígano a fronte pechada de V005 e a restrición a
  I1-B3.
- **V005 sen rollback,** igual que V004.
- **PREREQUISITE_NOT_ESTABLISHED non distingue a causa nun campo propio:** a causa só queda no `detail` literal
  (`NOT_ENUMERATED`, `IASP:<namespace>`, `ASP_UNDETERMINED`). O seu alcance está limitado a OBJECT_INVENTORY de
  ámbito LIBRARY (R-3).
- **Limitacións de C5b que seguen:** DB-4, DB-5, o validador non recalcula `C5-ASSUMPTIONS-V1` e só a listaxe dun
  fillo esperado deixa rastro dunha interrupción na cobertura.
- **PS-1 depende do plan orixinal,** que o snapshot non garda. Sen el só se comproban as invariantes internas do
  snapshot e non se pode afirmar a correspondencia co plan histórico (§2.1). Por decisión, non se persiste o plan nin
  se modifica I1-B3.
- **O fixture histórico `abortedUnconfirmed`** é un caso C sen o diagnóstico de aborto (§5.5). Representa o
  comportamento anterior a C5d e non se modifica nin se rexenera. O comportamento de C5d cóbreo O-32.
- **A diverxencia entre a decisión de identidade do orquestrador e o `identityCheck` do snapshot** non a detecta o
  dominio (A1.2.2 só compara o snapshot consigo mesmo). Mitígase cunha única instancia de `ObservedSystemIdentity`
  (§5.5) e co test O-30.
- **A orde de disparo dos triggers BEFORE en SQLite** non forma parte do contrato. D-8 debe construír filas que
  cumpran os demais triggers, para que só poida fallar o de alcance.
- **INC-B-01** segue aberta.

**Achados do deseño:**

| ID | Gravidade | Achado | Tratamento |
|---|---|---|---|
| R-1 | MINOR | Hai catro triggers doutras táboas que mencionan `extraction_step` e que a auditoría anterior non contaba; teñen que retirarse e recrearse en V005 | Incluído na §3.4 (14 triggers + 2 novos) |
| R-2 | — | Aborto por identidade | **Resolto:** diagnóstico TOOL sen ordinal, sen paso ficticio nin interrupción (§5.5) |
| R-3 | — | Alcance de PREREQUISITE_NOT_ESTABLISHED | **Resolto:** só OBJECT_INVENTORY de ámbito LIBRARY, no dominio, en V005 e na carga (§3.2) |
| R-4 | NIT | `I-1_STATUS.md` non recolle o commit de C5c `6ee7004` | Fóra de alcance; require outra autorización |
| m-1 | — | Tests existentes afectados por V005 | **Resolto:** táboa completa na §3.4 |
| m-2 | — | Condicións de aceptación 8.1–8.6 sen definir | **Resolto:** §9.0 (CA-8.1…CA-8.6) e columna CA na matriz |
| m-3 | — | Fallo no propio elemento de identidade | **Resolto:** casos A, B e C na §5.2 e na §5.5, con O-31, O-25 e O-32 |
| n-1…n-7 | — | Precisións da auditoría | **Incorporadas:** n-1 e n-3 na §5.5, n-2 e n-7 na §3.4, n-4 e n-5 na §9 e na §10, n-6 en O-30, O-33 e a táboa A |
| DR-1 | — | O paso de identidade existe pero non contén identidade avaliable (T1, T2 ou FAILED) | **Resolto, opción (a):** caso C da §5.5, con diagnóstico TOOL sen ordinal; cuberto por O-32 |

Non quedan decisións de deseño abertas. Veredicto do documento: **READY_TO_AUTHORIZE_C5D**. Significa que o deseño
está listo para recibir unha autorización posterior; a implementación de C5d e V005 non está autorizada.

Verificación documental: este documento é o único ficheiro novo. Non se modificaron `I-1_STATUS.md`, `I-1_C5B.md`,
V001–V004, C2, C4, os golden nin os fixtures.

Deseño local con datos sintéticos; non é validación en IBM i.
