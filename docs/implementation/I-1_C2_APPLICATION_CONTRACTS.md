# I-1, Etapa C2: contratos de aplicación e allowlist de operacións

| Campo | Valor |
|---|---|
| Ámbito | Incremento I-1, pista local L (ARCHITECTURE_PHASE_A_B v0.3, B3.5, B6.1–B6.3, B6.7, B9.1) |
| Estado | **Pechada.** Implementada e probada localmente con datos **sintéticos**; revisada pola usuaria e comprometida en `f04a048` (rama `stage-b-closed`). Cambio posterior autorizado en C3: `ResponseOrigin.sourceAssumptions` (C3-D3, §10) |
| Non inclúe | C3 (Replay), C4 (clasificación e normalización), C5 (orquestrador e snapshot), C6 (corpus), C7 (API e UI), ningunha conexión a IBM i |
| Non modifica | Dominio, persistencia, migracións V001–V003, fixtures, golden e documentos protexidos |

Ningunha comprobación deste documento é unha validación en IBM i. A encapsulación de Java e as gardas de bytecode
son controis do noso código (capa L1 de B6.1), **non unha fronteira de seguridade**.

## 1. Módulo e dependencias

- Módulo novo `src/backend/ibmi-application` (paquete `ibmi.intelligence.application.catalog`).
- Dependencia de produción: só `ibmi.intelligence:ibmi-domain`. En test: o `test-jar` de `ibmi-domain` (fixture
  `TestSnapshots`) e JUnit, herdado do POM pai.
- Sen SQLite, Jackson, frameworks nin clientes de IBM i, SSH ou Mapepire. As regras do enforcer de C1 non cambian:
  `ibmi.intelligence:*` xa estaba na lista de permitidas.
- Orde do reactor: `ibmi-domain`, `ibmi-application`, `ibmi-persistence-sqlite`, `ibmi-arch-tests`.

Ficheiros de C1 modificados (autorizados, só para integrar o módulo):

| Ficheiro | Cambio |
|---|---|
| `src/backend/pom.xml` | `<module>ibmi-application</module>` |
| `ibmi-arch-tests/pom.xml` | Dependencia de test de `ibmi-application` |
| `ProductionModulesScanTest` | `ibmi-application` coa política `CORE` |

`BytecodeScanner` **non** se modificou: as gardas novas usan un lector propio do pool de constantes
(`ConstantPoolReader`), porque necesitan resolver propietario, nome e descritor das referencias.

## 2. Contratos

| Paquete | Tipos |
|---|---|
| `operation` | `CatalogOperation` (selada), `SystemIdentity`, `SystemProfileProbe`, `ListLibraries`, `ListObjects`, `OperationKind` |
| `response` | `ProviderResponse` (selada), `Responded`, `TransportFailed`, `DeliveryState`, `Cell` (`Value`/`SqlNull`), `ResultColumn`, `ResponseWarning`, `ResponseError`, `ResponseOrigin`, `LocalFailureReport` |
| `provider` | `CatalogQueryProvider`, `ProviderManifest`, `ProviderKind`, `CatalogContract` |
| `policy` | `OperationAllowlist` (con `ApprovedPlan` e `AuthorizedOperation` aniñadas), `AuthorizationContext`, `AuthorizationDecision`, `PreExecutionRejection`, `ModePolicy`, `OperationClassification`, `ParameterStructure`, `PlanPreflight`, `PreflightResult` |
| (raíz) | `CatalogGateway`, `GatewayResult` |

### 2.1 Operacións (C2-D1, C2-D10)

| Operación | Identificador | Capacidade do dominio | Ámbito | Parámetros |
|---|---|---|---|---|
| `SystemIdentity` | `CATALOG.SYSTEM_IDENTITY/1` | SYSTEM_IDENTITY | SYSTEM | — |
| `SystemProfileProbe` | `CATALOG.SYSTEM_PROFILE/1` | SYSTEM_PROFILE | SYSTEM | — |
| `ListLibraries` | `CATALOG.LIST_LIBRARIES/1` | LIBRARY_INVENTORY | SYSTEM | — |
| `ListObjects` | `CATALOG.LIST_OBJECTS/1` | OBJECT_INVENTORY | LIBRARY(biblioteca) | `library`, `types` (`ObjectTypeSelection.key()`) |

- O ámbito, os tipos e os parámetros derívanse da operación; quen chama non os escolle por separado. As claves de
  parámetros son as mesmas que usan os fixtures do dominio.
- O identificador é o valor de `ExtractionStep.operation` e, por tanto, entra no `content_hash`. Un cambio de
  semántica é unha operación nova con outra versión.
- `ListObjects` admite ALL e LIST coas regras existentes de `ObjectTypeSelection`; a LIST conserva o conxunto exacto
  pedido, sen cambiar maiúsculas.
- A construción só comproba que non hai nulos. A estrutura dos parámetros compróbase no preflight, para informar de
  todos os rexeitamentos do plan de unha vez.

### 2.2 Resposta (C2-D3, C2-D4, C2-D9, C2-D14)

| Caso | Representación |
|---|---|
| Resultado baleiro | `Responded` con `rows` baleiro |
| Columna non devolta | Non está en `columns`; non existe cela "ausente" |
| Valor NULL | `Cell.SqlNull` |
| Columnas co mesmo nome | Válidas; consérvanse por posición |
| Execución con erro | `Responded` con SQLSTATE e `errors` literais |
| Fallo de transporte | `TransportFailed` |
| Operación non executada | Non é unha resposta: o provedor non se chama |

- Os avisos e os erros son literais (`CodeKind`, código, mensaxe). A clasificación (StepOutcome, aviso de
  autorización) é de C4. Non se impón coherencia SQLSTATE/avisos: E9 aplícaa o dominio cando C4 constrúa o paso.
- `Responded.decodingRule` nomea a regra versionada que obtén columnas e filas a partir dos bytes recibidos.

### 2.3 TransportFailed e RawArtifact

- Os bytes do `RawArtifact` (`received`) son **exclusivamente** os recibidos do provedor. Nunca se introduce texto
  local de erro neles.
- Un fallo sen bytes recibidos é un artefacto **baleiro**. O dominio xa o admite como resultado literal dun paso
  (`PersistenceRoundTripTest.emptyArtifactRoundTrips`), polo que se cumpre `StepExecution.Executed.artifactHash` sen
  xerar bytes.
- Con `NOT_SENT` ou `SENT_NO_RESPONSE`, o artefacto debe estar baleiro (invariante `C2-D14`). Con
  `INTERRUPTED_DURING_RESPONSE` consérvanse exactamente os bytes parciais; nunca se presentan como filas.
- O informe local do fallo é `LocalFailureReport`, que se converte nun `Diagnostic` de tipo `TOOL`, sen evidencia,
  para a súa integración en C4/C5. Non se xera ningún artefacto local: co dominio actual, un segundo artefacto só
  podería citarse cunha evidencia de saída do sistema (presentaríase como resposta do sistema) ou quedaría sen
  referenciar (o snapshot rexéitao).
- `ResponseOrigin` identifica a procedencia dos bytes (na pista L, só `REPLAYED_RECORDING`). Desde C3 leva tamén os
  supostos `PV-` que declara a fonte (`sourceAssumptions`), obrigatorios para `REPLAYED_RECORDING` (§10).

### 2.4 Manifesto (C2-D5)

`ProviderManifest` é inmutable e envolve o `ProviderDescriptor` do dominio, que non se modificou. Engade versión do
contrato, tipo (`ProviderKind.REPLAY`, que debe coincidir con `descriptor.kind`), orixe declarada, operacións
declaradas (polo menos unha), limitacións e pegada opcional.

**Capacidade declarada non é capacidade comprobada.** `declaredOperations` só se usa para rexeitar un plan antes da
execución. A capacidade do sistema segue sendo a `Capability` do dominio, con evidencia; ningún código crea unha
`Capability` a partir do manifesto.

## 3. Autorización (C2-D6, C2-D7, C2-D8)

### 3.1 Orde de avaliación (`OperationAllowlist.evaluate`, `ALLOWLIST-I1-V1`)

| # | Comprobación | Resultado se falla | Categoría |
|---|---|---|---|
| 1 | Provedor = `profile.providerId`, contrato = `CATALOG-CONTRACT-V1`, orixe declarada = orixe da execución | `ProviderIncompatibleWithProfile` | Configuración |
| 2 | Estrutura dos parámetros (`PARAM-STRUCT-V1`) | `InvalidParameter` | Validación |
| 3 | Táboa de modos (`ModePolicy`) | `OperationNotPermittedInMode` | Autorización |
| 4 | Operación declarada no manifesto | `OperationNotDeclaredByProvider` | Incompatibilidade |
| 5 | Biblioteca de `ListObjects` en `allowed_libraries`, por igualdade literal exacta | `LibraryNotAllowed` | Política |

A biblioteca avalíase ao final: un paso POLICY só se produce cando todo o demais é válido. Todas as decisións levan a
versión da allowlist; a súa persistencia no snapshot queda para C5 (C2-D13).

### 3.2 Táboa de modos

As catro operacións están clasificadas, segundo B6.7, como E0 con etiqueta **Inferido**. Segundo B6.3:

| Modo | Regra | Resultado coa clasificación actual |
|---|---|---|
| LAB | E0 | As catro permitidas |
| STRICT_READ_ONLY | E0 cunha clasificación que non sexa só inferida | **Ningunha permitida** |

Non se relaxa B6.3 nin B6.7: cambiar o resultado require cambiar a clasificación documentada.

### 3.3 Rexeitamentos e cobertura

| Caso | Tratamento |
|---|---|
| Biblioteca non permitida | `LibraryNotAllowed` → exclusivamente `NotAttempted(POLICY, ALLOWED_LIBRARIES)` → `SCOPE_UNAVAILABLE_BY_POLICY` (probado contra o dominio) |
| Parámetro inválido | Erro de validación previo á execución |
| Operación non permitida polo modo | Erro de autorización previo á execución |
| Operación non declarada polo provedor | Incompatibilidade previa á execución |
| Provedor incompatible co perfil | Erro de configuración previo á execución |

Os casos distintos da biblioteca non crean pasos nin usan `CAPABILITY_UNAVAILABLE` (que no dominio significa o perfil
de capacidades do sistema). Non se modificaron `NotAttemptedReason`, `PolicyRule`, `CoverageRecord` nin
`SnapshotValidator`.

### 3.4 Nomes: tres capas separadas

1. **Estrutura** (`ParameterStructure`, `PARAM-STRUCT-V1`): rexéitase só o non representable (nulo, baleiro ou só
   espazos, caracteres de control U+0000–U+001F e U+007F, substitutos UTF-16 desemparellados). Sen límites de
   lonxitude, maiúsculas, comiñas nin forma IBM.
2. **Autorización da biblioteca**: igualdade literal exacta (`TLIB` ≠ `TLIBA`, `tliba` ≠ `TLIBA`).
3. **Regras de nomes** para consultas de ausencia: `IbmiNameRule` (D-9), só en `InventoryQuery`, sen cambios.
   `ibmi-application` non a usa.

Un nome válido pouco habitual (minúsculas, comiñas) envíase se o perfil o permite literalmente. A súa ausencia nunca
se afirma (UNKNOWN `NAME_NOT_VALIDATED`), e unha coincidencia literal segue dando PRESENT.

### 3.5 ListLibraries

`ListLibraries` pode enumerar o sistema completo, incluídas as bibliotecas non permitidas, que poden quedar como
observacións do inventario. A enumeración **non** autoriza nada: `AuthorizationContext` non contén resultados de
operacións, `ConnectionProfile` é inmutable e a autorización só le `allowed_libraries`. Unha biblioteca enumerada e
non permitida dá `LibraryNotAllowed` e non se consulta (`CatalogGatewayTest.theLibraryEnumerationDoesNotAuthorizeAnything`).
Os fillos esperados do agregado seguen sendo enumeradas ∩ permitidas (PD-3, sen cambios).

## 4. Ciclo de vida: preflight, elementos autorizados e gateway

1. **Preflight** (`PlanPreflight.check` / `CatalogGateway.preflight`): avalía todo o plan con `evaluate`, que é pura.
   Non emite elementos, non chama o provedor (o manifesto captúrase unha vez ao construír o gateway) e non modifica
   nada. Se hai algún rexeitamento, devolve `PlanRejected` con **todas** as decisións (permitidas, de biblioteca e
   rexeitadas): non se executa nada, nin se crean ExtractionRun nin snapshot. Se non, devolve `Approved` cun
   `ApprovedPlan`.
2. **Emisión** (`OperationAllowlist.issue`): un `AuthorizedOperation` por operación permitida, unha soa vez, cando se
   vai executar, sen volver avaliar as regras (perfil, manifesto e táboa son inmutables). Non se emite para
   bibliotecas non permitidas, para plans doutra allowlist nin para índices inexistentes.
3. **Execución** (`CatalogGateway.execute`): comproba que o plan é da súa allowlist e do seu provedor. Unha biblioteca
   non permitida devolve `NotSentByLibraryPolicy` sen chamar o provedor. Unha operación permitida emite o elemento, o
   comproba (instancia emisora, plan, perfil, provedor, estado de consumo), consómeo e chama o provedor **unha única
   vez**. Un segundo intento rexéitase sen chamar o provedor. O tempo mídese cun `Clock` inxectado. Se o provedor
   lanza unha excepción, o gateway envólvea en `ProviderInvocationException` (§11).

### 4.1 AuthorizedOperation

- `public static final class`, aniñada en `OperationAllowlist`, cun único construtor `private`. Non é un `record`
  (o construtor canónico dun record público non pode ser privado). Non é `Serializable` nin `Cloneable`. Non hai
  factorías públicas. É de uso único (`consume`).
- `ApprovedPlan` segue o mesmo patrón.
- Como os construtores son privados e a clase está aniñada, só `OperationAllowlist` (o seu "nest") os pode
  invocar. A diferenza dun construtor privado de paquete, un paquete partido non dá acceso.

**Limitacións (non é unha fronteira de seguridade):**
- Sen JPMS, a reflexión (`setAccessible`) constrúe un elemento falsificado indistinguible dun lexítimo
  (`EncapsulationLimitationTest`, limitación documentada como test).
- Quen constrúe o gateway ten a referencia ao provedor e podería chamalo directamente cun elemento emitido. Non se
  pode impedir na linguaxe: detéctao a garda 2 no código de produción do reactor.

## 5. Gardas de arquitectura (`ibmi-arch-tests`)

| Garda | Comprobación | Sensibilidade demostrada |
|---|---|---|
| 1. Construtores | Só `OperationAllowlist`, `AuthorizedOperation` e `ApprovedPlan` referencian os construtores de `AuthorizedOperation` e `ApprovedPlan` | Retirando a excepción da allowlist, a garda sinala a referencia real de `OperationAllowlist`; unha clase de proba que constrúe un análogo fóra das clases permitidas é detectada |
| 2. Chamadas ao provedor | Só o paquete `ibmi.intelligence.application.catalog` invoca `execute(AuthorizedOperation)`, polo tipo da interface **ou** polo descritor do método (chamadas a través dunha implementación concreta) | Cambiando o paquete permitido, a garda sinala `CatalogGateway`; detecta clases de proba que chaman polo tipo da interface e por un tipo concreto |
| 3. Paquete partido | Ningún outro módulo ten clases en `ibmi/intelligence/application` (`target/classes` e `target/test-classes`) | Unha clase copiada a ese paquete nun directorio temporal é detectada |
| 4. Reflexión | Nos módulos CORE, sen `setAccessible`/`trySetAccessible` de `java.lang.reflect`, `MethodHandles.privateLookupIn` nin `Unsafe` (`sun.misc` ou `jdk.internal.misc`, por nome interno ou con puntos) | Detecta cada uso en clases de proba; sen falsos positivos en records, switch con patróns, `MethodHandles.lookup()`, reflexión de só lectura e enums. O código CORE actual non dá ningún achado |

As clases de proba (`AccessFixtures`) nunca se executan: só se examina o seu bytecode.

**Limitacións da análise de bytecode** (as de C1, máis): nomes construídos en tempo de execución, reflexión cun
método obtido por nome non constante, JNI, axentes, `MethodHandles` dinámicos, bytecode modificado despois do build e
código de terceiros ou de test non examinado. A garda 4 só cobre os módulos de produción do reactor.

## 6. Fixtures históricos

`TestSnapshots.extended` (paso 2) e `TestSnapshots.abortedUnconfirmed` (paso 1), pechados na Etapa B, modelan un fallo
de conexión como paso FAILED cun artefacto JSON sintético `{"error": ...}` e unha evidencia `COMMAND_OUTPUT`
`PRIMARY_PRESERVED`. Co modelo de C2 iso leríase como "o sistema devolveu este texto". **Non se modificaron** (os
golden dependen deles), pero o corpus de C6 e o código de C4/C5 **non deben repetir ese patrón** para fallos de
transporte: bytes recibidos (ou artefacto baleiro) e `Diagnostic` TOOL.

## 7. Pendentes para C4/C5

- **`DeliveryState.NOT_SENT` e `sentText`.** `StepExecution.Executed.sentText` é obrigatorio e significa "texto
  exacto enviado". Un `NOT_SENT` non se debe converter nun `Executed` cun texto inventado. A correspondencia co
  dominio está pendente de C4/C5; non se modificou o dominio.
- Integración do `LocalFailureReport` como `Diagnostic` TOOL no snapshot (C4/C5).
- Persistencia da versión da allowlist no snapshot (C5, C2-D13).
- Excepción dun provedor: o contrato pide devolver sempre `Responded` ou `TransportFailed`. Desde C5a, se o provedor
  lanza unha excepción, o gateway envólvea en `ProviderInvocationException` (§11). O tratamento no orquestrador
  segue pendente de C5.
- Comprobación no snapshot de que `profile.providerId` está entre `run.providers`: o gateway compróbao en execución;
  o validador do dominio non (risco R6 da proposta, sen cambios).

## 8. Tests

| Módulo | Clase | Tests | Que demostra |
|---|---|---|---|
| ibmi-application | `CatalogOperationTest` | 6 | Identificadores, conxunto pechado, ámbitos e parámetros derivados, tipos literais |
| | `ProviderResponseTest` | 11 (14 desde C3) | Baleiro ≠ columna ausente ≠ NULL, columnas repetidas, inmutabilidade, literais sen clasificar, bytes de TransportFailed, Diagnostic TOOL; desde C3, o contrato de `sourceAssumptions` (§10) |
| | `ProviderManifestTest` | 5 | Validación, inmutabilidade, sen `Capability` |
| | `ParameterStructureTest` | 19 | Estrutura independente de `IbmiNameRule` |
| | `OperationAllowlistTest` | 16 | Táboa de modos, STRICT sen operacións, igualdade literal, orde de avaliación, configuración |
| | `PlanPreflightTest` | 7 | Plan completo, todas as decisións conservadas, sen elementos nin chamadas |
| | `AuthorizedOperationTest` | 5 | Final, construtores privados, non serializable, uso único, emisión única |
| | `CatalogGatewayTest` | 9 | Provedor espía: 0 chamadas para o non autorizado, 1 por operación autorizada, plans alleos, enumeración sen autorización |
| | `DomainIntegrationTest` | 6 (7 desde C3) | `LibraryNotAllowed` → POLICY → `SCOPE_UNAVAILABLE_BY_POLICY` nun snapshot real; artefacto baleiro + Diagnostic TOOL; reproducibilidade; desde C3, compatibilidade de `sourceAssumptions` co dominio (§10) |
| ibmi-arch-tests | `ApplicationAccessGuardTest` | 11 | Gardas 1–4 e a súa sensibilidade |
| | `EncapsulationLimitationTest` | 1 | A reflexión elude a encapsulación (limitación) |

## 9. Validación (2026-11-27)

Comando, desde `src/backend`, con `JAVA_HOME` = JDK 21.0.12.1 (o enforcer `[21,22)` pasou en todos os módulos):
`./mvnw -B clean verify`. Rexistros completos gardados fóra do repositorio.

| Execución | Resultado | ibmi-domain | ibmi-application | ibmi-persistence-sqlite | ibmi-arch-tests |
|---|---|---|---|---|---|
| 1 | **BUILD FAILURE** | 116, en verde | 84, en verde | **0 tests**: o descubrimento fallou (ver 9.1) | Non executado |
| 2 | BUILD SUCCESS | 116 | 84 | 84 | 43 |
| 3 | BUILD SUCCESS | 116 | 84 | 84 | 43 |

Nas execucións 2 e 3 non houbo fallos nin omisións. O único aviso é o xa coñecido "JAR will be empty" de
`ibmi-arch-tests`. Entre as execucións 1, 2 e 3 non se cambiou ningún ficheiro.

### 9.1 Incidencia da execución 1 (aberta, sen causa confirmada)

- **Síntoma:** en `ibmi-persistence-sqlite`, JUnit non puido descubrir os tests ("TestEngine with ID
  'junit-jupiter' failed to discover tests", 0 tests executados).
- **Evidencia de surefire:**
  - O `.dump` (creado ás 20:56:16.486) mostra que a resolución de `DataOriginSeparationTest` fallou con
    `NoClassDefFoundError` / `ClassNotFoundException: ibmi.intelligence.persistence.sqlite.SqliteDatabase`.
  - O `.dumpstream` (20:56:16.513) lista as clases de test presentes: faltaba a clase principal, non as de test.
- **Compilación de Maven:** `compile` (10 fontes) e `testCompile` (11 fontes) remataron sen erros. Como os tests
  referencian `SqliteDatabase`, a clase estaba en `target/classes` ao compilar os tests e faltaba segundos despois, no
  descubrimento. Os logs 1 e 2 son idénticos ata o inicio de surefire, salvo os tempos.
- **Marcas temporais:** despois do fallo, os 13 `.class` de `target/classes` tiñan datas entre 20:56:16.582 e
  20:56:19.293, posteriores ao `.dump` e ao final de Maven (20:56:16; última escritura do log, 20:56:16.617). O
  directorio modificouse ás 20:56:19.285. Despois de fallar, Maven non compila, polo que **un proceso externo a Maven
  escribiu nese directorio**. Non se identificou cal.
- **Hipótese plausible, non demostrada:** estaba en execución o servidor de linguaxe Java de VS Code (Eclipse JDT LS
  da extensión redhat.java, con m2e), que ten importado `ibmi-persistence-sqlite` e escribe en `target/classes`. Non hai
  rexistro do IDE nin de accesos a ficheiros que o vincule ás escrituras. Non se atribúe ningunha causa (QC-2). Non se
  descartou unha interferencia de OneDrive ou do antivirus, aínda que non explicaría a creación de clases.
- **Limitacións:** o `clean` da execución 2 borrou as clases e os volcados da execución 1, así que non se pode
  comprobar que compilador as xerou.
- **Resultado:** as dúas execucións seguintes, consecutivas e sen cambios de ficheiros, pasaron enteiras.
- **Relación con INC-B-01:** o síntoma é análogo (un recurso ou clase existente non se atopa durante os tests). É un
  dato novo para INC-B-01, que segue aberta. Non se modificou o documento de decisións.
- Non se detivo nin se reconfigurou o IDE.

## 10. Cambio posterior ao peche: `ResponseOrigin.sourceAssumptions` (C3-D3)

Autorizado na Etapa C3. É o único cambio nun contrato de C2; o resto de contratos e gardas non cambian.

- **Contrato:** `ResponseOrigin(Kind kind, String sourceId, HashValue sourceHash, List<Assumption> sourceAssumptions)`.
  `Assumption` é o tipo do dominio (prefixo `PV-` comprobado por el). O construtor rexeita a lista nula, os elementos
  nulos e os identificadores repetidos; ordena por identificador e garda unha copia inmutable.
  `sourceAssumptionIds()` devolve os identificadores na mesma orde.
- **Obriga específica de `REPLAYED_RECORDING`:** polo menos un suposto (regra `C3-D3`, de B4.12/PD-12). Un tipo de
  orixe futuro definirá a súa propia regra; ningún provedor que non sexa de reprodución ten que inventar supostos de
  gravación.
- **Por que aquí:** os supostos son unha propiedade da fonte sintética. O mesmo sobre que os declara é o que
  identifica `sourceHash`, e un só sitio cobre `Responded` e `TransportFailed`. A aplicación segue sen depender de
  `ibmi-replay`.
- **O que non fai:** non constrúe pasos nin snapshots. Copiar os identificadores a `ExtractionStep.assumptionIds` e
  os supostos ao snapshot (`SnapshotBuilder.assumption`) é de C4/C5. O dominio e a persistencia xa o admiten
  (`assumption`, `step_assumption`) e non se modificaron.
- **Tests afectados (revisión QC-1):**
  - `CatalogFixtures.ORIGIN` (axudante): engade o suposto sintético do dominio (`TestSnapshots.ASSUMPTION`). Os tests
    que o usan seguen comprobando o mesmo comportamento.
  - `ProviderResponseTest`, 3 novos: obriga para `REPLAYED_RECORDING` (lista baleira, nula ou con nulos); orde,
    copia defensiva, inmutabilidade e identificadores repetidos; os supostos viaxan en `Responded` e en
    `TransportFailed`.
  - `DomainIntegrationTest`, 1 novo: os supostos son `Assumption` do dominio e os seus identificadores quedan iguais
    en `ExtractionStep.assumptionIds`. Non constrúe ningún snapshot.

Verificación local con datos sintéticos; non é validación en IBM i.

## 11. Cambio posterior ao peche: excepcións do provedor (C5a)

Autorizado como subfase C5a. Só cambia o tratamento dunha excepción lanzada na chamada ao provedor. A autorización, a
emisión e o consumo do elemento autorizado e as gardas non cambian.

- **`ProviderInvocationException`** (`catalog.provider`, `RuntimeException`, `final`): o gateway lánzaa cando
  `provider.execute(token)` lanza unha `RuntimeException`.
  - A excepción orixinal é a causa, a mesma instancia e sen cambios. `getCause()` devólvea tipada como
    `RuntimeException`.
  - A mensaxe é fixa e determinista (`MESSAGE`); os detalles están na causa.
  - Non leva información do plan (nin índice nin operación): a posición pertence a quen planifica.
- **`ProviderCannotServeOperation`** (`catalog.provider`, abstracta): un provedor lánzaa cando non pode servir a
  operación pedida. É distinta dun fallo inesperado do provedor e recoñécese na causa con `instanceof`. C2 non define
  subclases concretas e non depende de C3 nin de C5.
- **Ámbito do `try`/`catch` en `CatalogGateway.execute`:** rodea só a chamada `provider.execute(token)`.
  - Captúrase só `RuntimeException`; un `Error` propágase sen envolver.
  - Os erros propios de C2 non se envolven: plan doutra allowlist ou doutro provedor, índice inexistente, elemento
    emitido de novo (`C2-TOKEN:`), elemento inválido e resposta nula (`C2-GATEWAY:`). A resposta nula segue a ser
    un erro de contrato do gateway (`IllegalStateException`).
  - O elemento consómese antes da chamada. Despois dunha excepción do provedor non se pode reutilizar: un segundo
    `execute` da mesma operación rexéitase sen chamar o provedor.
- **Primeira implementación:** `RecordingNotFound` (C3) estende `ProviderCannotServeOperation` e conserva
  `operationId()` e `parameters()`. A dependencia segue sendo C3 → C2.
- **Cambio en C3 no mesmo incremento:** unha gravación `INTERRUPTED_DURING_RESPONSE` pode declarar un contido de cero
  bytes, que se reproduce como artefacto baleiro. `TransportFailed` xa o admitía (C2-D14 só obriga a ter o artefacto
  baleiro con `NOT_SENT` e `SENT_NO_RESPONSE`); C2 non cambiou por isto.
- **Tests:**
  - `ProviderInvocationContractTest` (6, novo):
    - envoltura cunha causa idéntica (`assertSame`), mensaxe fixa, elemento consumido e non reutilizable;
    - mensaxe independente da causa e causa nula rexeitada;
    - causa `ProviderCannotServeOperation` recoñecible;
    - erros do gateway sen envolver e sen chamar o provedor;
    - resposta nula como erro de contrato;
    - un `Error` non se captura.
  - `CatalogGatewayTest`: sen cambios.
  - `ReplayCatalogQueryProviderTest` (revisión QC-1):
    - os dous tests de gravación inexistente comproban agora a `ProviderInvocationException` exterior, a causa
      inmediata `RecordingNotFound` (cos mesmos `operationId` e `parameters`) e que esta é un
      `ProviderCannotServeOperation`;
    - como a chamada lanza, non hai resposta baleira nin `TransportFailed`;
    - 1 novo: interrompida con cero bytes a través do gateway.
  - `RecordingLoaderTest` (revisión QC-1):
    - o caso que esixía `PAYLOAD_EMPTY` para unha interrompida con cero bytes pasa a ser un caso válido (carga cun
      artefacto baleiro e o hash dos cero bytes);
    - engádese un caso `PAYLOAD_HASH` con cero bytes;
    - `PAYLOAD_EMPTY` segue comprobándose para `UNDETERMINED` e `PAYLOAD_REQUIRED` para unha interrompida sen
      contido.
