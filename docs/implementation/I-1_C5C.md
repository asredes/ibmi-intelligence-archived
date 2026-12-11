# I-1, subfase C5c: V004 e persistencia de I1-B3

Estado: implementada, pendente de revisión. Sen commit.

Ámbito: persistir e recuperar snapshots do modelo de contido I1-B3 (migración V004, gardado, carga e verificación de
integridade), mantendo a compatibilidade con I1-B2. Datos sintéticos; non hai conexión a ningún IBM i.

Fóra de C5c:
- **C5d:** planificador e orquestrador, incluídas PS-1 e PS-2 e a decisión D6 (quen constrúe o paso dunha abstención
  T1 de C4). Sen autorizar.
- **C5e:** integración co provedor de reprodución. Sen autorizar.
- **C6:** corpus de escenarios.

C2, C3 e C4 non cambian. As migracións V001–V003 non cambian.

## 1. Decisións aprobadas

| ID | Decisión | Implementación |
|---|---|---|
| C5C-1 | Modificar `MigrationRunner` só para incorporar V004 | Unha entrada máis na lista `MIGRATIONS` (§3) |
| C5C-2 | Xerador `scripts/generate-v004-i1b3.js` | Determinista, con `--check` e `--write` (§2.6) |
| C5C-3 | Reconstruír `snapshot` e `extraction_step` | §2.2 e §2.3 |
| C5C-4 | Filas históricas con `delivery_report` nulo | Cópianse con `delivery_report` e `attempted_text` nulos |
| C5C-5 | V004 escribe I1-B2 e I1-B3 | `WRITABLE_MODELS` = `{3 → {I1-B2}, 4 → {I1-B2, I1-B3}}` e trigger de entrada |
| C5C-6 (D1) | `SnapshotBuilder(String)` crea I1-B3 | §4 |
| C5C-7 | Interrupción en catro táboas relacionais | §2.4 |
| C5C-8 | A barreira SQL só comproba invariantes estruturais e relacións | §2.5; a orde dos pasos, RUN_ABORTED e a execución ABORTED son do dominio |
| C5C-9 | Modelos cargables: I1-B2 e I1-B3; I1-B1 rexeitado | `LOADABLE_MODELS` (§5) |
| C5C-10 | Documentar a limitación de `verify()` | §8 |
| C5C-11 | Migración automática ao abrir; V004 sen rollback | §6 e §8 |
| C5C-12 | Fixture V003 con snapshots I1-B2, xerado co código anterior a V004 | §7.1 |
| C5C-13 | Bytes das interrupcións en `raw_artifact` | §5.3 |

## 2. Migración V004 (`V004__i1_b3_persistence.sql`)

Xerada por `scripts/generate-v004-i1b3.js`. Primeira liña `-- @foreign-keys-off`: `MigrationRunner` desactiva as
claves foráneas, aplica a migración nunha transacción, executa `PRAGMA foreign_key_check` antes do commit e volve
activalas, como en V003.

### 2.1 Triggers

SQLite non deixa renomear unha táboa mentres hai triggers que apuntan a unha táboa borrada. Por iso V004:
1. elimina os **144 triggers vixentes**, que son exactamente os que crea V003 (V003 eliminou todos os de V002);
2. reconstrúe as táboas e crea as novas;
3. volve crear os 144 triggers **co mesmo texto**, lido polo xerador do ficheiro V003 (que non cambia: o seu
   checksum está rexistrado). Só se substitúe `trg_snapshot_insert_writing_same_origin`: o modelo dun snapshot novo
   ten que estar en `('I1-B2', 'I1-B3')` (antes, só I1-B2);
4. crea 16 triggers de inmutabilidade para as catro táboas novas e 8 de coherencia (§2.5).

Total despois de V004: 168 triggers. `V004MigrationTest` compara o texto de cada trigger antes e despois.

### 2.2 `snapshot`

Igual que en V003, salvo o CHECK do modelo: `content_model IN ('I1-B1', 'I1-B2', 'I1-B3')`. As filas cópianse sen
cambios (tamén o seu modelo).

### 2.3 `extraction_step`

Conserva todas as columnas e restricións de V001 e V003 e engade:
- `delivery_report` (`SENT`, `NOT_SENT`, `UNDETERMINED` ou nulo);
- `attempted_text`.

O CHECK de execución pasa a ser:
- **NOT_ATTEMPTED:** sen entrega nin texto intentado (ademais das condicións de sempre).
- **EXECUTED con entrega nula ou SENT:** `sent_text` presente e `attempted_text` nulo.
- **EXECUTED con NOT_SENT ou UNDETERMINED:** `sent_text` nulo, `attempted_text` presente, resultado FAILED e sen
  SQLSTATE, SQLCODE nin filas.

As filas existentes cópianse con `delivery_report` e `attempted_text` nulos (C5C-4). Non se reescribe ningún valor e
non se inventa ningunha entrega: unha entrega nula só existe nos modelos I1-B1 e I1-B2, que non a gardan.

### 2.4 Interrupción (`RunInterruption`)

| Táboa | Contido | Claves |
|---|---|---|
| `run_interruption` | `after_ordinal`, `operation`, `capability`, ámbito (`scope_kind`, `scope_library`), `object_type_selection`, `cause`, `abstention_reason`, `classification_rule`, `delivery_report`, `sent_text`, `attempted_text`, `detail`, `artifact_hash` | PK `snapshot_id` (**como moito unha por snapshot**); FK a `snapshot`; FK (`snapshot_id`, `artifact_hash`) a `raw_artifact` |
| `interruption_parameter` | `key`, `value` | PK (`snapshot_id`, `key`); FK a `run_interruption` |
| `interruption_assumption` | `assumption_id` | PK (`snapshot_id`, `assumption_id`); FK a `run_interruption` e a `assumption` |
| `interruption_object_type` | `object_type` | PK (`snapshot_id`, `object_type`); FK a `run_interruption` |

Os CHECK de `run_interruption` repiten as regras locais de `RunInterruption`: ámbito coherente; con
UNREPRESENTABLE_RESPONSE, motivo e regra de abstención, e o texto segundo a entrega (SENT → `sent_text`; noutro caso
`attempted_text`); sen resposta (PROVIDER_FAILURE, PROVIDER_CANNOT_SERVE), sen textos, sen artefacto, sen motivo nin
regra e con entrega UNDETERMINED.

Non hai máis columnas que as necesarias para reconstruír o modelo.

### 2.5 Segunda barreira estrutural (C5C-8)

| Trigger | Regra |
|---|---|
| `trg_extraction_step_delivery_model` | Un paso executado leva `delivery_report` se e só se o snapshot é I1-B3 (`C5C-MODEL`) |
| `trg_extraction_step_not_sent_empty` | Un paso NOT_SENT referencia un artefacto de 0 bytes (C2-D14) |
| `trg_step_warning_sent_only` | Un paso NOT_SENT ou UNDETERMINED non ten avisos (`C5B-DELIVERY`) |
| `trg_run_interruption_model` | Só un snapshot I1-B3 ten interrupción (`C5C-MODEL`) |
| `trg_run_interruption_types` | As listaxes de obxectos, e só elas, declaran os tipos pedidos (G-4) |
| `trg_run_interruption_not_sent_empty` | O artefacto dunha interrupción NOT_SENT, se o hai, ten 0 bytes (C2-D14) |
| `trg_interruption_assumption_response` | Unha interrupción sen resposta non cita supostos (`C5B-INTERRUPTION`, MINOR-A) |
| `trg_interruption_object_type_list` | Só unha selección LIST enumera tipos (G-4) |

Non se repiten en SQL: a orde dos pasos fronte a `after_ordinal`, a regra RUN_ABORTED, a execución ABORTED cunha
interrupción, PD-12, DB-4 nin C5-ASSUMPTIONS-V1. Compróbaas o dominio ao gardar (o snapshot xa é válido) e ao cargar
(`SnapshotData` valida de novo). `I1B3IntegrityTest.anInterruptionInARunThatIsNotAbortedIsRejectedByTheDomainNotBySql`
comproba que SQLite acepta o cambio e que a carga o rexeita coa regra `C5B-INTERRUPTION`.

### 2.6 Xerador

- `node scripts/generate-v004-i1b3.js` escribe o SQL na saída estándar.
- `--write` escribe o ficheiro V004.
- `--check` comproba, sen escribir nada, que o ficheiro V004 é exactamente o que xera o script. Normaliza os finais de
  liña igual que `MigrationRunner`.

O xerador é determinista: só depende do texto de V003 e do propio script.

## 3. `MigrationRunner`

Único cambio: `V004__i1_b3_persistence.sql` engádese ao final da lista `MIGRATIONS`. Non cambian:
- a lista explícita e ordenada;
- a aplicación de cada migración nunha transacción, co seu rexistro en `schema_migration` dentro dela;
- a comprobación de nomes e checksums;
- o fallo pechado ante migracións descoñecidas;
- `verify()`.

## 4. Dominio e modelo por defecto (D1)

- `SnapshotBuilder(String)` crea I1-B3. I1-B2 só se crea con `SnapshotBuilder(String, ContentModel.I1_B2)`.
- `SnapshotData` sen modelo segue creando I1-B2: é o construtor que usa a carga dos snapshots I1-B2.
- `ContentModel.fromId(String)`: o modelo dun identificador literal, ou baleiro se non se coñece (I1-B1).
- `SnapshotCanonicalForm.CONTENT_MODEL` segue valendo "I1-B2" e identifica o modelo conxelado; a persistencia xa non
  a usa.
- **Chamadores revisados un a un:**
  - os tres fixtures históricos de `TestSnapshots` (`standard`/`standardBuilder`, `extended` e
    `abortedUnconfirmed`), que xeran os golden I1-B2, indican I1-B2 explicitamente;
  - os tests que comproban I1-B2 en `C5bModelTest` e `C5bInterruptionContractTest` indican I1-B2 explicitamente;
  - `InventoryQueryTest` e `SnapshotInvariantsTest` non dependen do modelo: quedan co valor por defecto (I1-B3).
- Golden I1-B2: sen cambios (ver §7.2).

## 5. Contratos de `save()`, `load()` e `IntegrityChecker`

### 5.1 `save()`

- A garda de C5b non cambia e actúa antes de abrir a transacción: `MigrationRunner.verify` sen diferenzas e modelo
  en `WRITABLE_MODELS` da versión aplicada. Se non, `PersistenceException("MODEL")` sen ningunha fila.
- **I1-B2:** igual ca antes; `delivery_report` e `attempted_text` quedan nulos e non hai interrupción.
- **I1-B3:** cada paso executado garda `delivery_report` e `attempted_text`; a interrupción, se a hai, gárdase en
  `run_interruption` e nas súas táboas fillas despois dos artefactos e dos supostos que referencia.
- Todo nunha única transacción: un fallo a metade non deixa ningunha fila
  (`I1B3PersistenceTest.aFailureHalfwayThroughAnI1B3SaveLeavesNoRows`).

### 5.2 `load()`

1. Estado FINALIZED, como antes.
2. Modelo cargable (`LOADABLE_MODELS` = I1-B2 e I1-B3). Calquera outro, `MODEL`, sen reinterpretar os datos.
3. Coherencia entre o modelo e as filas (`modelCoherence`), antes de reconstruír nada:
   - **I1-B2:** ningún paso con entrega ou texto intentado e ningunha fila nas táboas de interrupción;
   - **I1-B3:** todo paso executado ten entrega.

   Se non, `PersistenceException("B5.4-INTEGRITY")`.
4. Reconstrución co construtor do propio modelo: un I1-B2 nunca se carga como I1-B3 nin ao revés.
5. Validación do dominio e comprobación dos hashes de contido e manifesto, como antes.

### 5.3 Artefactos e interrupcións

- Os bytes da interrupción gárdanse en `raw_artifact`, como os de calquera paso (C5C-13), e nunca se descodifican nin
  se transforman.
- `artifact_hash` nulo: non hai artefacto. Unha referencia a unha fila de 0 bytes: artefacto baleiro. Son distintos
  ao gardar e ao cargar.
- **DB-4:** non hai bytes que gardar; o diagnóstico `C5-ARTIFACT-NOT-PRESERVED` gárdase en `diagnostic` sen ordinal.
- **Separación SYNTHETIC/REAL:** por base de datos (D-5), sen cambios.
- **PD-12 e supostos:** os supostos citados van en `interruption_assumption`; o dominio volve aplicar PD-12 e B4.12 ao
  cargar.

### 5.4 `IntegrityChecker`

Comprobacións, en orde: `SQLITE_INTEGRITY`, `MIGRATIONS`, `STATE`, `ARTIFACT_HASH`, **`ARTIFACT_REFERENCE`** (novo:
pasos, evidencias e interrupción só referencian artefactos do mesmo snapshot), `MODEL_VERSION` (agora cos modelos
cargables), **`MODEL_COHERENCE`** (novo: se falla, non se reconstrúe o contido), `CONTENT_INVARIANTS`,
`CONTENT_HASH`, `MANIFEST`, `MANIFEST_HASH`. `scanDatabase()` non cambia.

## 6. Compatibilidade I1-B2 e actualización

- Unha base V003 pasa a V004 ao abrila (C5C-11). As filas consérvanse e os snapshots I1-B2 cárganse e verifican cos
  seus hashes orixinais (`V003UpgradeTest`, sobre o fixture V003).
- Unha base B (V002, I1-B1) pasa a V004; o snapshot I1-B1 segue rexeitándose sen reinterpretalo (`LegacyUpgradeTest`).
- **Sen rollback:** V004 non se desfai. O código anterior a C5c rexeita unha base con V004 ("migración descoñecida").
  Antes de abrir unha base que importe co código de C5c, convén facer unha copia.

## 7. Tests e evidencias

### 7.1 Fixture V003 (C5C-12)

`src/backend/ibmi-persistence-sqlite/src/test/resources/legacy/i1-b2-v003.dbfixture` (SHA-256
`5d368afcf52a258a7ac29583f5c793e9b961086b6007775279d642810ca38f29`):
- creado co código de `3817bbf` (tres migracións), antes de engadir V004, cun programa local que chama
  `SqliteDatabase.create` e `SqliteSnapshotRepository.save`;
- catro snapshots I1-B2: `v003-standard`, `v003-extended` e `v003-unconfirmed` (os fixtures dos golden I1-B2) e
  `v003-empty-artifact` (un paso cun artefacto de 0 bytes);
- os `content_hash` dos tres primeiros son os dos golden de `tests/golden/stage-b/`;
- hashes de contido e manifesto en `i1-b2-v003.hashes.properties` e filas por táboa en
  `i1-b2-v003.counts.properties`. Detalle en `legacy/README.md`.

### 7.2 Tests

| Módulo | Clase | Tests | Que demostra |
|---|---|---|---|
| ibmi-domain | `ContentModelDefaultTest` (novo) | 4 | D1: o builder por defecto crea I1-B3; os fixtures históricos seguen sendo I1-B2 co golden byte a byte; `SnapshotData` sen modelo crea I1-B2; `fromId` só recoñece os identificadores literais |
| ibmi-persistence-sqlite | `V004MigrationTest` (novo) | 6 | V003 baleira → V004 cos 144 triggers de V003 co mesmo texto (salvo o substituído) e 24 novos; columnas novas; rollback dunha V004 que falla a metade (triggers, táboas, claves foráneas e autocommit); clave foránea rota; base sen o rexistro de V004, sen V003, con checksum alterado ou con migración descoñecida: falla pechada |
| | `V003UpgradeTest` (novo) | 5 | O fixture é V003 con I1-B2; a actualización conserva cada fila e cada byte e deixa a entrega histórica nula; carga como I1-B2 cos hashes orixinais e os dos golden; os dous modelos se escriben e sobreviven a pechar e reabrir; inmutabilidade despois da actualización |
| | `I1B3PersistenceTest` (novo) | 9 | Ida e volta de nove fixtures I1-B3 (sen interrupción, entrega non-SENT, as tres causas e unha interrupción con selección `LIST` de tipos de obxecto) cos mesmos hashes; golden I1-B3 despois de cargar; filas da entrega e da interrupción; selección `LIST` dunha interrupción gardada con `save()` e recuperada con `load()` despois de pechar e reabrir a base de datos (tipos en orde canónica, `key()`, parámetros e `covers()`); bytes exactos; ausente fronte a baleiro; builder por defecto; atomicidade; reapertura cos dous modelos |
| | `I1B3IntegrityTest` (novo) | 14 | Artefacto alterado, tamaño incorrecto, artefacto referenciado inexistente; I1-B2 con filas de I1-B3; I1-B3 sen entrega; execución non ABORTED rexeitada polo dominio e non por SQL; barreira SQL (modelo, NOT_SENT con bytes, forma dos pasos non-SENT, avisos, unha interrupción por snapshot e só en I1-B3, causas sen resposta, G-4); inmutabilidade |
| | `ContentModelGuardTest` (adaptado) | 8 | Sen V004 verificada non se escribe ningún modelo; con V004 gárdase I1-B3 coa súa etiqueta; o trigger de V004 rexeita I1-B1 e modelos descoñecidos; migración descoñecida, checksum alterado (V003 e V004) ou migración ausente; mapas de modelos |
| | `MigrationTest` (adaptado) | 9 | 33 táboas con datos de snapshot, cos seus triggers; desde V002 aplícanse V003 e V004 |

Fixtures novos de dominio en `C5bSnapshots`: `notSentEmptyArtifact`, `undeterminedPartialBytes` e `withoutResponse`
(PROVIDER_FAILURE e PROVIDER_CANNOT_SERVE).

Os tests de persistencia anteriores seguen sen cambios e en verde (`PersistenceRoundTripTest`, `LegacyUpgradeTest`,
`IntegrityTamperTest`, `StoredImmutabilityTest`, `SchemaInvariantsTest`, `ReplaceProtectionTest`,
`DataOriginSeparationTest`, `IncompleteSnapshotScanTest`, `SqliteInventoryQueriesTest`).

### 7.3 Validación

Dúas `./mvnw -B clean verify` consecutivas desde a raíz do reactor, con JDK 21.0.12.1 e `failIfNoTests`, sen
cambios entre elas e sen `install`:

| Módulo | Execución 1 | Execución 2 | Antes de C5c |
|---|---|---|---|
| domain | 170 | 170 | 166 (+4) |
| application | 132 | 132 | 132 |
| replay | 96, 1 omitido | 96, 1 omitido | 96 |
| persistence | 126 | 126 | 91 (+35) |
| arch-tests | 51 | 51 | 51 |

- Ningunha suite desapareceu e ningunha suite previa ten menos tests.
- A única omisión é o test de ligazóns simbólicas de C3 (`PathConfinementTest`, privilexios de Windows).
- `node scripts/generate-v004-i1b3.js --check`: `CHECK OK` (144 triggers de V003 reproducidos).
- `node scripts/generate-replay-c4.js --check`: `CHECK OK 17 ficheiros`.
- Golden I1-B2 (`tests/golden/stage-b/`) e I1-B3 (`tests/golden/stage-c5b/`): sen cambios.

## 8. Limitacións coñecidas

- **`verify()` ante esquemas manipulados (C5C-10):** `MigrationRunner.verify` só compara `schema_migration` co
  código. Non detecta un esquema alterado se o rexistro de migracións segue intacto (por exemplo, un trigger
  borrado). Os tests de manipulación fano a propósito. Non se crea agora un segundo verificador. O ficheiro local non
  é unha fronteira de seguridade.
- **Sen rollback de V004 (C5C-11):** a migración aplícase ao abrir e non se desfai (§6).
- **A barreira SQL é estrutural (C5C-8):** unha base manipulada que só incumpra regras semánticas (orde, RUN_ABORTED,
  ABORTED, PD-12) detéctase ao cargar ou con `IntegrityChecker`, non ao escribir en SQL.
- **`WRITABLE_MODELS[3]`:** con este código, `verify()` só pasa con V004 aplicada; a entrada de V003 documenta o
  comportamento da versión anterior e non se alcanza en execución.
- **Limitacións de C5b que seguen:** UNREPRESENTABLE_RESPONSE con NOT_SENT ou UNDETERMINED segue permitida no
  dominio (C5d non debe producila); a cobertura de §8 de `I-1_C5B.md`; DB-4 e DB-5.
- **`~/.m2`:** os jar de `ibmi-domain` instalados durante C5b seguen sen corresponder a ningún commit. Compilar sempre
  desde a raíz do reactor ou con `-am`; non usar `install`.

## 9. Estado

- **C5c:** implementada, pendente de revisión. Sen commit.
- **C5d, C5e e C6:** sen autorizar. D6 segue aberta para C5d.

Verificación local con datos sintéticos; non é validación en IBM i.
