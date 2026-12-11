# I-1, subfase C5b: modelo de dominio I1-B3

Estado: implementada e revisada; correccións das revisións (MINOR-1, 2, 4, 5 e 6, e despois MINOR-A e MINOR-B)
aplicadas, pendentes de revisión.
Sen commit.

Ámbito: introducir o modelo de contido I1-B3 no dominio, coa entrega declarada dos pasos e a interrupción da
execución, e unha garda mínima de persistencia. I1-B2 queda conxelado. Datos sintéticos; non hai conexión a ningún
IBM i.

Fóra de C5b:
- **C5c:** V004 e persistencia completa de I1-B3 (gardar, cargar e `IntegrityChecker`).
- **C5d:** planificador e orquestrador, incluídas PS-1 e PS-2.
- **C5e:** integración co provedor de reprodución.

C2, C3 e C4 non cambian.

## 1. Modelo I1-B3

| Elemento | Contido |
|---|---|
| `ContentModel` | `I1_B2` ("I1-B2") e `I1_B3` ("I1-B3"). I1-B1 non se coñece |
| `DeliveryReport` | SENT, NOT_SENT, UNDETERMINED |
| `StepExecution.Executed` | Engade `deliveryReport` e `attemptedText`. Mantense o construtor de I1-B2, que crea un paso SENT |
| `RunInterruption` | Interrupción da execución nun elemento do plan; como moito unha por snapshot |
| `InterruptionCause` | PROVIDER_FAILURE, PROVIDER_CANNOT_SERVE, UNREPRESENTABLE_RESPONSE |
| `SnapshotData` | Engade `contentModel` e `interruption`. Mantense o construtor anterior, que crea I1-B2 sen interrupción |
| `SnapshotBuilder` | `new SnapshotBuilder(id)` crea I1-B2. I1-B3 só se crea con `new SnapshotBuilder(id, ContentModel.I1_B3)` |

### 1.1 Entrega declarada (`Executed`)

`deliveryReport` é o que declara o provedor. Non confirma que o sistema recibise o texto nin que o procesase. Nun
provedor de reprodución, SENT significa que a gravación declara o envío; non houbo ningún envío real.

| Entrega | `sentText` | `attemptedText` | Restricións |
|---|---|---|---|
| SENT | obrigatorio | nulo | as de sempre (E9 sen cambios) |
| NOT_SENT | nulo | obrigatorio | resultado FAILED; sen SQLSTATE, SQLCODE, filas nin avisos; artefacto baleiro (o snapshot compróbao) |
| UNDETERMINED | nulo | obrigatorio | resultado FAILED; sen SQLSTATE, SQLCODE, filas nin avisos; os bytes recibidos, se os hai, sen descodificar |

Regra: `C5B-DELIVERY`. Un snapshot I1-B2 só admite pasos SENT.

### 1.2 Interrupción (`RunInterruption`)

**Que non é** (D-3): non é un paso nin unha execución. Non ocupa ordinal, non xera rexistro de cobertura STEP e non
sustenta ningunha `Evidence`.

**Campos:** `afterOrdinal`, a forma do elemento do plan (`operation`, `capability`, `scope`, `objectTypes`,
`parameters`), `assumptionIds`, `cause`, `abstentionReason`, `classificationRule`, `deliveryReport`, `sentText`,
`attemptedText`, `detail` e `artifactHash`.

**Regras locais** (`C5B-INTERRUPTION`):
- **UNREPRESENTABLE_RESPONSE:**
  - leva `abstentionReason` e `classificationRule`;
  - leva un texto coherente coa entrega: SENT con `sentText`; NOT_SENT ou UNDETERMINED con `attemptedText`;
  - é a única causa que pode referenciar os bytes recibidos.
- **PROVIDER_FAILURE e PROVIDER_CANNOT_SERVE:** non hai resposta. Non levan textos, artefacto, regra de
  clasificación nin supostos citados (non hai orixe que os declare; MINOR-A). A entrega é UNDETERMINED, porque o contrato do provedor non garante que non se enviase nada.

**Regras no snapshot:**
- a execución está ABORTED;
- `afterOrdinal` ≤ número de pasos;
- os pasos con ordinal maior son `NotAttempted` por RUN_ABORTED ou por POLICY (E10 obriga a POLICY nas
  bibliotecas non permitidas);
- ningún paso con ordinal ≤ `afterOrdinal` é `NotAttempted` por RUN_ABORTED: o elemento interrompido intentouse
  despois deses pasos, así que a execución aínda non estaba abortada (corrección MINOR-2). POLICY e os demais motivos
  non cambian;
- con NOT_SENT, o artefacto referenciado, se o hai, está baleiro (C2-D14, corrección MINOR-1; ver §1.3);
- os supostos citados están declarados (B4.12);
- a biblioteca está permitida (B2.2-5);
- cunha identidade que non permite extraer, só se pode interromper a identidade (B2.2-2);
- o artefacto referenciado existe.

**Correspondencia co plan.** O paso co ordinal j é o elemento j do plan se j ≤ `afterOrdinal`, e o j+1 se é maior. A
interrupción é o elemento `afterOrdinal`+1. PS-1 e PS-2 necesitan o plan, que o snapshot non garda: compróbaas C5d.

### 1.3 Entrega e artefacto da interrupción (MINOR-1)

A regra é a mesma ca nos pasos e non é máis forte que C2-D14:

| Entrega da interrupción | Sen artefacto (`artifactHash` nulo) | Artefacto de 0 bytes | Artefacto con bytes |
|---|---|---|---|
| NOT_SENT | válido | válido (é como `TransportFailed` representa "non se recibiu nada") | rexeitado (`C5B-DELIVERY`) |
| SENT (inclúe SENT_NO_RESPONSE e INTERRUPTED_DURING_RESPONSE de C2) | válido | válido | válido |
| UNDETERMINED | válido | válido | válido (bytes sen descodificar) |

Non ter artefacto e ter un artefacto baleiro son cousas distintas: o primeiro non referencia nada; o segundo
referencia un `RawArtifact` de tamaño 0.

**Onde se comproba:**
- en `SnapshotBuilder.interruption`, sobre os bytes recibidos, antes de resolver nada. Ten que ser aquí porque en DB-4
  os bytes non chegan ao snapshot e o validador non os vería;
- en `SnapshotValidator`, sobre o artefacto que a interrupción referencia, para calquera contido construído sen o
  builder.

Non se escolleu a regra máis estrita ("NOT_SENT nunca leva artefacto"): C2 representa a resposta NOT_SENT cun
artefacto baleiro (`TransportFailed.received`) e un paso NOT_SENT xa leva un artefacto baleiro.

## 2. Decisións implementadas

| Decisión | Implementación |
|---|---|
| DA-1 | Garda en `SqliteSnapshotRepository.save()`, antes de abrir a transacción |
| DA-2 | Invariante I-PERS-MODEL (§3) |
| DB-1 | PD-12 estendida a `RunInterruption` con artefacto (§4) |
| DB-2 | Cítanse exactamente os supostos da orixe que se poden declarar sen conflito (§5) |
| DB-3 | Un diagnóstico TOOL `C5-ASSUMPTION-CONFLICT` por cada conflito (§5) |
| DB-4 | Sen supostos citables nun snapshot sintético, os bytes non se conservan e o hash queda no diagnóstico `C5-ARTIFACT-NOT-PRESERVED` (§6) |
| DB-5 | Limitación de C4 aceptada, sen modificar C4 (§7) |
| O4 | A resolución faise en `SnapshotBuilder.build()`. Todos os supostos entréganse antes de construír; non hai unha segunda fase |

## 3. Invariante I-PERS-MODEL

> `save(s)` só persiste `s` se `s.data().contentModel()` pertence ao conxunto de modelos de escritura admitidos pola
> versión de esquema aplicada á base de datos e polo código de persistencia actual. A etiqueta `content_model`
> gardada procede sempre de `s.data().contentModel()`. Se o modelo non está admitido, `save` lanza
> `PersistenceException("MODEL")` antes de abrir a transacción e non crea nin deixa ningunha fila WRITING.

**Como se determina a versión do esquema.** Non se infire de `MAX(version)`.
1. `MigrationRunner.verify(c)`, o mecanismo existente e sen cambios, ten que devolver unha lista baleira. Iso
   significa:
   - que están aplicadas todas as migracións do código, en secuencia;
   - que teñen os mesmos nomes e checksums;
   - que non hai ningunha migración descoñecida.
2. Só entón a versión é `MigrationRunner.MIGRATIONS.size()`.
3. `SqliteSnapshotRepository.WRITABLE_MODELS` indica os modelos escribibles de cada versión. Hoxe é
   `{3 → {I1-B2}}`; C5c engadirá V004. Unha versión que non estea no mapa non admite ningunha escritura.
4. Se o esquema non se pode verificar, rexéitase o gardado.

**Segunda barreira.** O trigger `trg_snapshot_insert_writing_same_origin` de V003 segue rexeitando no INSERT
calquera `content_model` distinto de I1-B2.

**Sen cambios:** `load()` e `IntegrityChecker` seguen aceptando só I1-B2. Ler I1-B3 é de C5c.

**Consecuencia.** Antes de V004 non hai ningún camiño que garde un I1-B3, nin con etiqueta I1-B3 nin con etiqueta
I1-B2.

## 4. Extensión de PD-12 (DB-1)

> Nun snapshot SYNTHETIC, toda `RunInterruption` con `artifactHash` non nulo cita polo menos un suposto `PV-`
> declarado no snapshot. Unha interrupción sen artefacto non ten esa obriga. Os supostos citados teñen que estar
> declarados, en calquera orixe de datos (B4.12).

A regra para os pasos `Executed` sintéticos non cambia. Isto engade unha regra nova; non relaxa a que había.
`Assumption` non cambia.

### 4.1 Contrato dos supostos: orixe da resposta e plan (MINOR-4)

**Supostos da orixe da resposta.** Son os que declara a fonte dos bytes recibidos: en C2/C3,
`ResponseOrigin.sourceAssumptions`, que C4 expón sen cambios en `NotRepresentable.sourceAssumptions`. C3-D3 obriga a
que unha gravación sintética declare polo menos un.

**Supostos do plan.** No contrato aprobado non existen:
- `CatalogOperation` e o plan aprobado non levan supostos;
- os `assumptionIds` dun paso fíxaos C4 cos supostos da orixe e cos `PV-C4-*` das regras que aplica;
- cando C4 se abstén non aplica ningunha regra, e só expón os supostos da orixe.

Non se engade ningún parámetro para eles: sería un concepto novo sen ningún produtor.

**Decisión:**
- a interrupción só cita supostos da orixe da resposta (é a regra DB-2, sen cambios);
- PD-12 só se pode cumprir con eses supostos, e só cos que non entran en conflito;
- os bytes consérvanse se o snapshot é REAL ou se queda polo menos un suposto da orixe citable. Se non, DB-4;
- un suposto que o snapshot xa declara por outra vía (pasos, identificadores, capacidades) non fai citable nada. Só
  conta para detectar conflitos;
- os conflitos cos supostos xa declarados seguen o algoritmo da §5, sen cambios.

**API.** `SnapshotBuilder.interruption(pending, responseOriginAssumptions, received)`:
- o parámetro chamábase `sourceAssumptions`; o novo nome di de onde veñen;
- regra (`C5B-INTERRUPTION`): unha interrupción sen resposta (PROVIDER_FAILURE ou PROVIDER_CANNOT_SERVE) non
  recibe supostos da orixe, porque non hai orixe. O builder compróbao ao recibila e, ademais, **o construtor de
  `RunInterruption` rexeita que unha interrupción sen resposta cite supostos** (corrección MINOR-A). Así o dominio
  mantén a regra aínda que o contido se constrúa sen o builder.

### 4.2 Representación de cada resultado de C4 (MINOR-B)

Fíxao o deseño aprobado de C5b (§5 e decisións D4, D6 e D8). Este documento só o fai explícito. C5b non cambia C4.

**Tres niveis distintos:**
1. o estado do transporte de C2 (`DeliveryState`);
2. a entrega no dominio (`DeliveryReport`);
3. a representación no snapshot (`StepExecution.Executed` ou `RunInterruption`).

O nivel 3 non depende do 2: depende do resultado de C4.

**`DeliveryState` → `DeliveryReport`** (D4):

| Resposta de C2 | `DeliveryReport` | Texto | Bytes |
|---|---|---|---|
| `Responded` | SENT | `sentText` | os recibidos |
| `TransportFailed` SENT_NO_RESPONSE | SENT | `sentText` = `attemptedText` de C2 (C4 T2 xa o fai) | baleiro (C2-D14) |
| `TransportFailed` INTERRUPTED_DURING_RESPONSE | SENT | igual | os parciais, sen descodificar |
| `TransportFailed` NOT_SENT | NOT_SENT | `attemptedText` | baleiro (C2-D14) |
| `TransportFailed` UNDETERMINED | UNDETERMINED | `attemptedText` | os que haxa, sen descodificar |

Coherencia:
- C2-D14: con NOT_SENT e SENT_NO_RESPONSE o artefacto é baleiro, e o dominio esíxeo con NOT_SENT;
- E9: unha entrega non-SENT non leva SQLSTATE;
- perda aceptada en D4: SENT_NO_RESPONSE e INTERRUPTED con 0 bytes quedan iguais.

**Representación determinista de cada resultado de C4** (C5d non escolle):

| Resultado de C4 | Representación | Execución | Cobertura |
|---|---|---|---|
| `Classified`, incluído T2 (SENT_NO_RESPONSE, INTERRUPTED) | paso `Executed`, SENT | continúa | segundo o resultado (FAILED en T2) |
| `NotRepresentable` T1 TRANSPORT_NOT_SENT | **paso** `Executed` FAILED, NOT_SENT, `attemptedText`, artefacto baleiro | continúa | SCOPE_FAILED |
| `NotRepresentable` T1 TRANSPORT_UNDETERMINED | **paso** `Executed` FAILED, UNDETERMINED, `attemptedText`, bytes sen descodificar | continúa | SCOPE_FAILED |
| `NotRepresentable` R1, R2, R3, R4 ou ASSUMPTION_CONFLICT | **interrupción** UNREPRESENTABLE_RESPONSE, entrega SENT (§1.3) | ABORTED; posteriores RUN_ABORTED ou POLICY | ver nota (*) |
| `ProviderInvocationException` | **interrupción** PROVIDER_FAILURE, UNDETERMINED | ABORTED; posteriores RUN_ABORTED ou POLICY | ver nota (*) |
| `ProviderCannotServeOperation` (p. ex. `RecordingNotFound`) | **interrupción** PROVIDER_CANNOT_SERVE, UNDETERMINED (D8) | ABORTED; posteriores RUN_ABORTED ou POLICY | ver nota (*) |

(*) **Cobertura dunha interrupción** (calquera causa), segundo o código actual (§8):
- **listaxe de obxectos dunha biblioteca que é fillo esperado do agregado:** ese fillo queda SCOPE_FAILED, ou
  SCOPE_PARTIAL se ten outros rexistros, coa nota `(INTERRUPTED:<causa>)` (D5);
- **calquera outra interrupción:** non hai esa transformación nin ningún outro cambio de cobertura. Por exemplo,
  LIBRARY_INVENTORY, SYSTEM_PROFILE, SYSTEM_IDENTITY ou a listaxe de obxectos dunha biblioteca que non é fillo
  esperado;
- **en ningún caso:** non se crea un `ExtractionStep` nin un rexistro de cobertura ficticio, e non se conclúe
  ausencia. Sen cobertura do ámbito, `InventoryQuery` responde UNKNOWN.

**Por que cada un:**
- **T1:** C4 abstense porque o modelo I1-B2 esixía `sentText`, non porque a resposta sexa irrepresentable. I1-B3 xa
  pode representar a entrega real, así que é un paso fallido; a execución continúa, igual ca en T2.
- **R1–R4 e ASSUMPTION_CONFLICT:** representalos como paso esixiría afirmar algo falso (por exemplo, un resultado
  que contradí E9). Por iso son unha interrupción e a execución detense: risco aceptado no deseño.
- **Entrega das interrupcións:** C4 abstense en T1 antes de mirar os supostos ([StepClassifier.java:70-73](../../src/backend/ibmi-application/src/main/java/ibmi/intelligence/application/classification/StepClassifier.java)).
  Polo tanto, unha interrupción UNREPRESENTABLE_RESPONSE procede sempre dunha resposta `Responded` ou dun T2, e a súa
  entrega é sempre SENT.

**Sen dobre representación:**
- cada elemento do plan ten exactamente unha representación: un paso, unha interrupción ou un `NotAttempted`;
- un T1 nunca produce unha interrupción, e unha interrupción nunca produce un paso.

**Limitación aceptada do modelo.**
- O dominio segue podendo representar interrupcións UNREPRESENTABLE_RESPONSE con NOT_SENT ou UNDETERMINED (§1.3).
- O construtor de `RunInterruption` non leva ningunha restrición adicional sobre esas combinacións.
- Non é unha invariante do dominio: é unha obriga do contrato de integración. O fluxo C4–C5d nunca debe producir
  esas combinacións (§4.3, puntos 2 e 4).

**Quen constrúe o paso de T1 (D6, aberta).** O deseño deixou para C5d esta decisión: unha regra versionada nova de C4
ou unha regra propia do orquestrador. Escolla cal escolla, o paso ten que cumprir a táboa anterior. Ademais:
- os seus supostos son os da orixe (`NotRepresentable.sourceAssumptions()`), máis os da regra que o construíu, se
  ten;
- nun snapshot sintético o paso ten que citar polo menos un suposto (B4.12). C3-D3 garante que a gravación declare
  polo menos un;
- se un suposto da orixe ten outro enunciado que un xa declarado, `SnapshotBuilder.assumption` rexéitao. C5d terá
  que resolvelo sen inventar ningún suposto.

### 4.3 Contrato que C5d ten que cumprir

1. Aplicar a táboa da §4.2 sen alternativas.
2. Con `NotRepresentable` R1–R4 ou ASSUMPTION_CONFLICT (UNREPRESENTABLE_RESPONSE):
   - `responseOriginAssumptions` = exactamente `NotRepresentable.sourceAssumptions()`;
   - `received` = os bytes da resposta: os de `Responded`, ou o `received` de `TransportFailed`, que pode ter 0 bytes;
   - entrega SENT e `sentText`: o texto enviado de `Responded`, ou o `attemptedText` dun T2;
   - `abstentionReason` = o nome do motivo de C4, e `classificationRule` = a regra de C4 que se abstivo.
3. Con `ProviderInvocationException` (PROVIDER_FAILURE) ou `ProviderCannotServeOperation` (PROVIDER_CANNOT_SERVE):
   `List.of()` e `null`, entrega UNDETERMINED e sen textos.
4. Con `NotRepresentable` T1: un paso, segundo a §4.2 e a decisión D6. Nunca unha interrupción.
5. Non engadir á lista da orixe supostos doutros pasos, das regras de C4 nin doutra procedencia. Iso faría citables
   supostos que a orixe non declara e ocultaría DB-4.
6. Declarar todos os demais supostos do snapshot antes de `build()`: non hai segunda fase (O4).

O dominio non pode comprobar as regras 1, 4 e 5, porque non coñece C4 nin `ResponseOrigin` (son da capa de
aplicación). Terá que comprobalas C5d cos seus tests de contrato: un por cada fila da táboa da §4.2 e un para a
procedencia dos supostos.

## 5. Algoritmo determinista `C5-ASSUMPTIONS-V1` (DB-2, DB-3)

**Onde se executa:** en `SnapshotBuilder.build()`, despois de reunir os supostos declarados por pasos,
identificadores e capacidades.

**Sobre que traballa:** sobre copias locais. Se a construción falla, o builder queda como estaba.

**Que regras usa:** só a regra do builder (mesmo identificador e distinto enunciado é conflito). Non reproduce
ningunha lóxica de C4.

**Pasos:**
1. **Orde e repetidos:** os supostos da orixe ordénanse por identificador (orde lexicográfica de `String`).
   - un identificador repetido co mesmo enunciado procésase unha vez;
   - un identificador repetido con enunciados distintos é unha violación de modelo.
2. **Clasificación de cada suposto:**
   - mesmo identificador e enunciado xa declarado: citable;
   - identificador non declarado: citable e declárase;
   - mesmo identificador con outro enunciado: conflito.
3. **Supostos citados:** a interrupción cita exactamente os citables, ordenados por identificador.
4. **Diagnóstico de conflito**, un por conflito:
   - gravidade WARNING, `codeKind` TOOL, código `C5-ASSUMPTION-CONFLICT` e regra `C5-ASSUMPTIONS-V1`;
   - sen ordinal nin evidencia;
   - mensaxe literal (os textos van con `CanonicalJson.write`, entre comiñas e escapados, sen ambigüidade):

   ```
   C5-ASSUMPTIONS-V1: o suposto "<id>" non se cita na interrupción por conflito; enunciado declarado="<declarado>"; enunciado da orixe="<orixe>"
   ```

**Orde e duplicados.**
- `SnapshotData` ordena os diagnósticos polo seu identificador, que se deriva do contido.
- O builder funde os diagnósticos idénticos. Dous conflitos distintos teñen mensaxes distintas e, polo tanto,
  identificadores distintos, así que non se perde información.

**Sen fontes de aleatoriedade:** sen UUID, sen reloxo e sen iterar mapas sen orde.

O test `theResultDoesNotDependOnTheOrderOfTheCalls` comproba que unha orde de chamadas distinta dá o mesmo contido e
os mesmos hashes.

## 6. Caso DB-4: bytes que non se conservan

**Cando:** o snapshot é SYNTHETIC, hai bytes recibidos e non queda ningún suposto citable.

**Que pasa:**
- a interrupción non referencia os bytes;
- os bytes non se engaden ao snapshot;
- prodúcese este diagnóstico (gravidade ERROR, TOOL, código `C5-ARTIFACT-NOT-PRESERVED`, regra
  `C5-ASSUMPTIONS-V1`, sen ordinal):

  ```
  C5-ASSUMPTIONS-V1: os bytes recibidos non se conservan no snapshot (ningún suposto da orixe é citable); hash=<sha256:…>; tamaño=<n>
  ```

**Perda:** neste caso **os bytes non se conservan no snapshot**. Só se poden recuperar da gravación replay, a
través de `sourceId` e `sourceHash` da orixe.

Nun snapshot REAL, os bytes consérvanse sempre: PD-12 só se aplica aos sintéticos.

## 7. Limitación de trazabilidade (DB-5)

C4 non di que suposto lle causou o conflito interno: o seu diagnóstico de abstención só di
`CLASSIFY-SYN-V1:ASSUMPTION_CONFLICT`. Hai que ler as regras de C4 para saber que suposto o causou. C4 non se
modifica.

O algoritmo da §5 só detecta, e identifica, os conflitos cos supostos xa declarados no snapshot.

**O validador non pode recalcular C5-ASSUMPTIONS-V1 (NIT-3).** O snapshot non garda os supostos da orixe tal como
chegaron, nin de onde procede cada suposto declarado. Por iso `SnapshotValidator` non pode reconstruír a procedencia
nin repetir a resolución. Sobre un `SnapshotData` construído sen o builder só comproba PD-12 (§4), B4.12 e C2-D14
(§1.3). A resolución só está garantida cando o snapshot se constrúe con `SnapshotBuilder`.

## 8. Invariantes conservadas

- **E9:** sen cambios.
- **D-3:** a interrupción non é un paso nin unha execución.
- **INV-COV-1 a 4:**
  - non hai ningún rexistro STEP para a interrupción;
  - se a interrupción é unha listaxe de obxectos dun fillo do agregado, ese fillo conta un intento SCOPE_FAILED
    ademais dos seus rexistros (só ese intento: SCOPE_FAILED; con outros estados: SCOPE_PARTIAL), coa nota
    `(INTERRUPTED:<causa>)`;
  - sen interrupción, o agregado é o de sempre;
  - **só ese caso deixa rastro na cobertura (MINOR-3).** Unha interrupción de LIBRARY_INVENTORY, SYSTEM_PROFILE ou
    SYSTEM_IDENTITY, ou a listaxe de obxectos dunha biblioteca que non é fillo esperado do agregado (por exemplo, unha
    biblioteca permitida que a enumeración non listou), non cambia ningún rexistro de cobertura. Non se crea ningún
    rexistro novo: a interrupción queda só no seu campo. O caso da enumeración vese no golden `c5b-not-preserved`,
    que ten `coverage: []`. Non hai conclusión falsa: sen cobertura do ámbito, `InventoryQuery` responde UNKNOWN.
- **INV-EV-1, 5 e 6:** a referencia desde a interrupción conta como referencia válida ao artefacto. Non se crea
  ningunha evidencia.
- **B2.2-2:** sen cambios para os pasos; esténdese á interrupción.
- **PS-1 e PS-2:** son responsabilidade de C5d.
- **`NotAttemptedReason` e `CoverageState`:** sen cambios.
- **B5.4:** ningún I1-B3 se garda antes de V004 (§3).
- **Consultas:** `InventoryQuery` responde UNKNOWN (`NO_COVERAGE_FOR_SCOPE`) para o ámbito interrompido: non conclúe
  ausencia.

## 9. Compatibilidade I1-B2 e I1-B3

**I1-B2 está conxelado.** A súa forma canónica dá exactamente os mesmos bytes ca antes. Os seis golden de
`tests/golden/stage-b/` non cambiaron, e `CanonicalContentGoldenTest` compárao byte a byte, cos hashes.

**I1-B3:**
- engade `deliveryReport` e `attemptedText` a cada paso executado;
- engade `interruption` ao contido, nula se non a houbo;
- o seu identificador de modelo vai no contido e no manifesto, así que os hashes dun modelo e doutro nunca
  coinciden.

**Golden I1-B3.** Están en `tests/golden/stage-c5b/`:
- `c5b-delivery`: entregas NOT_SENT e UNDETERMINED;
- `c5b-interrupted`: interrupción con bytes, suposto en conflito, POLICY e RUN_ABORTED, agregado con nota;
- `c5b-not-preserved`: o caso DB-4.

Compróbaos `C5bCanonicalGoldenTest`. `C5bNodeIndependentCanonTest` repite a comprobación con Node, sobre os
ficheiros e sobre a saída de Java.

**Bases de datos I1-B2:**
- seguen en V003, sen migración nova;
- `save` de I1-B2 grava a mesma etiqueta ca antes;
- `load` e `IntegrityChecker` non cambiaron.

## 10. Tests

| Módulo | Clase | Tests | Que demostra |
|---|---|---|---|
| ibmi-domain | `C5bModelTest` | 24 | Combinacións de entrega; E9 sen cambios; NOT_SENT sen bytes; I1-B2 conxelado; regras locais da interrupción; non é paso nin evidencia e a consulta non conclúe ausencia; execución ABORTED; pasos posteriores; B2.2-5; B2.2-2; resolución unha soa vez; artefacto referenciado; PD-12; algoritmo e mensaxe exacta; repetidos; DB-4; orixe REAL; determinismo; builder sen cambios tras un fallo; agregado (FAILED ou PARTIAL coa nota, e sen cambios sen interrupción); diagnósticos sen paso |
| | `C5bInterruptionContractTest` | 19 | MINOR-A: unha interrupción sen resposta é válida sen supostos e o construtor rexéitaa se cita algún (tamén vía `withResolution`); UNREPRESENTABLE_RESPONSE conserva o seu comportamento. MINOR-B: unha abstención T1 é un paso FAILED (NOT_SENT ou UNDETERMINED), a execución continúa FINISHED sen interrupción e a cobertura é SCOPE_FAILED. Correccións da revisión anterior: NOT_SENT sen artefacto, con artefacto baleiro e con bytes (rexeitado no builder e no validador); SENT_NO_RESPONSE, INTERRUPTED e UNDETERMINED sen cambios; RUN_ABORTED antes da interrupción e no seu ordinal rexeitados, POLICY antes e RUN_ABORTED despois válidos; sen resposta non hai supostos da orixe; só se citan supostos da orixe e os declarados por outra vía non evitan DB-4; PROVIDER_FAILURE nun snapshot; I1-B2 con paso UNDETERMINED; biblioteca que non é fillo do agregado; DB-4 con 0 bytes; fixtures deterministas |
| | `C5bCanonicalGoldenTest` | 4 | Tres golden I1-B3 con hashes independentes; o mesmo contido en I1-B2 e I1-B3 ten hashes distintos |
| | `C5bNodeIndependentCanonTest` | 3 | Node coincide nos golden e na saída de Java. Contrato de serialización escrito á man en Node (MINOR-5): claves exactas dos pasos e da interrupción, clave `interruption` presente aínda que sexa nula, nulos explícitos, combinacións de entrega e `attemptedText` nas interrupcións non-SENT, comparados con valores literais; I1-B2 sen campos de I1-B3. Seis mutacións plausibles do JSON detéctanse |
| ibmi-persistence-sqlite | `ContentModelGuardTest` | 7 | I1-B3 rexeitado con MODEL antes da transacción e sen filas; I1-B2 gárdase coa etiqueta do seu modelo; trigger de V003 como segunda barreira; migración descoñecida, checksum alterado e migración ausente rexeitados; só I1-B2 escribible antes de V004 |

**Cambios en fixtures de test:** `TestSnapshots` engade unha sobrecarga de `standardBuilder` co modelo e fai público
`observe`. O camiño de I1-B2 non cambia.

**Fixtures novos:** `C5bSnapshots`, para os fixtures I1-B3.

## 11. Riscos e limitacións

- DB-4 perde os bytes no snapshot (§6).
- O conflito interno de C4 non queda identificado (§7).
- SCOPE_FAILED para unha resposta completa pero non representable é unha simplificación aceptada (D5).
- SENT_NO_RESPONSE e INTERRUPTED con 0 bytes só se distinguen polo código do informe local.
- O nome `Executed` tamén cobre pasos que non se enviaron (NOT_SENT): significa "iniciado".
- Cando C5d monte o snapshot, ten que entregar todos os supostos antes de `build()`.
- O dominio non pode comprobar que a lista de supostos da orixe sexa realmente a da orixe, nin que C5d aplique a
  táboa da §4.2 (§4.3, regras 1, 4 e 5): é parte do contrato de C5d.
- Limitación aceptada do modelo: o dominio segue podendo representar interrupcións UNREPRESENTABLE_RESPONSE con
  NOT_SENT ou UNDETERMINED, e `RunInterruption` non leva ningunha restrición adicional. É unha obriga do contrato de
  integración, non unha invariante do dominio: C5d ten que garantir que o fluxo C4–C5d nunca as produza (§4.2 e
  §4.3).
- D6 (quen constrúe o paso de T1) segue aberta para C5d.
- O validador non pode recalcular C5-ASSUMPTIONS-V1 (§7).
- Unha interrupción que non sexa a listaxe de obxectos dun fillo esperado do agregado non deixa rastro na
  cobertura: non crea pasos nin rexistros ficticios, e a consulta queda en UNKNOWN (§4.2, nota (*), e §8).

Verificación local con datos sintéticos; non é validación en IBM i.
