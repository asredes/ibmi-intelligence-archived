# I-1, Etapa C3: provedor de reprodución (`ibmi-replay`)

| Campo | Valor |
|---|---|
| Ámbito | Incremento I-1, pista local L (ARCHITECTURE_PHASE_A_B v0.3, B4.12, B9.1) |
| Estado | **Pechada.** Implementada e probada localmente con datos **sintéticos**; revisada (revisión independente e remates C3-R01…R03, R09) e comprometida en `1ee2cca` (rama `stage-b-closed`) |
| Non inclúe | C4 (clasificación e normalización), C5 (orquestrador e snapshot), C6 (corpus e escenarios), C7, ningunha conexión a IBM i |
| Non modifica | Dominio, persistencia, migracións V001–V003, fixtures e golden existentes, documentos protexidos |
| Cambio en C2 | Só `ResponseOrigin.sourceAssumptions` (C3-D3); ver §10 de `I-1_C2_APPLICATION_CONTRACTS.md` |

As gravacións proban **a nosa lóxica**, non o comportamento de IBM i (B4.12). O formato do contido
(`SYN-RESULT-V1`) é **propio e sintético**: non representa ningún formato de transporte real, que segue aberto ata
PoC-T. O confinamento de rutas e as gardas de bytecode son controis do noso código, **non unha fronteira de
seguridade**.

## 1. Decisións aplicadas

| # | Decisión | Implementación |
|---|---|---|
| C3-D1 | jackson-core 2.21.8, sen Databind | Só a API de fluxo (`StrictJson`). Dependencia e permiso do enforcer só en `ibmi-replay` (§2) |
| C3-D2 | `RecordingNotFound` | Excepción tipada; nunca un resultado baleiro nin un `TransportFailed` |
| C3-D3 | `ResponseOrigin.sourceAssumptions` | Contrato de C2 modificado; obrigatorio e non baleiro para `REPLAYED_RECORDING` |
| C3-D4 | `tests/fixtures/synthetic/replay-c3/` | 10 gravacións mínimas, README e `SHA256SUMS` |
| C3-D5 | `SYN-RESULT-V1` | Celas como cadeas ou null; números e booleanos rexeitados; literais conservados |
| — | Pegada `REPLAY-FP-V1` sobre CANON-V1 | `RecordingSet.fingerprint` (§6) |
| — | Límites | Sobre ≤ 1 MiB; contido ≤ 16 MiB |
| — | `payload` ausente en `NOT_SENT` e `SENT_NO_RESPONSE`; `sqlCode` como cadea | §3 e §5 |

## 2. Módulo e dependencias

- Módulo `src/backend/ibmi-replay`, paquete `ibmi.intelligence.replay`. Orde do reactor: `ibmi-domain`,
  `ibmi-application`, `ibmi-replay`, `ibmi-persistence-sqlite`, `ibmi-arch-tests`.
- Dependencias de produción: `ibmi-application`, `ibmi-domain` e `com.fasterxml.jackson.core:jackson-core:2.21.8`.
  En test: o `test-jar` de `ibmi-domain` (perfil sintético `TestSnapshots`) e JUnit.
- Árbore efectiva (`./mvnw -B -q dependency:tree -pl ibmi-replay`): `jackson-core:2.21.8:compile` sen dependencias
  transitivas; ningún outro artefacto de Jackson.
- **Enforcer.** A lista de permitidas do POM pai **non cambia**. O POM de `ibmi-replay` engade á lista herdada
  (`combine.children="append"`) exactamente `com.fasterxml.jackson.core:jackson-core:2.21.8`. Que a regra pasa en
  `ibmi-replay` con Jackson **e** cos módulos `ibmi.intelligence` demostra que a entrada se engade e non substitúe a
  lista. Calquera outro artefacto de Jackson ou outra versión segue rexeitado.
- **Versión 2.21.8** (Maven Central, consultado o 2026-11-30): a liña 2.21.x recibe parches (2.21.9, 24-11-2026),
  igual que a 2.18.x, mentres que 2.19 e 2.20 non; isto é unha inferencia polo ritmo de publicación, non unha
  política LTS verificada. 2.21.8 publicouse o 17-10-2026 (máis de dúas semanas). jackson-core 2.x funciona con
  Java 8 ou posterior. A 3.x ten outro groupId e outro paquete; F-8 aprobou Jackson 2.

Ficheiros de C1 modificados só para integrar o módulo: POM pai (`<modules>`), `ibmi-arch-tests/pom.xml` (dependencia
de test) e `ProductionModulesScanTest` (`ibmi-replay` coa política `CORE`).

| Clase | Papel |
|---|---|
| `StrictJson` | Lectura JSON estrita sobre jackson-core (paquete privado) |
| `RecordingFormat` | Formatos `REPLAY-REC-V1` e `SYN-RESULT-V1`, límites e patróns de nomes |
| `RecordingLoader` | Carga todo ou nada, con confinamento de rutas |
| `RecordingSet`, `Recording` | Conxunto inmutable en memoria e a súa pegada |
| `ReplayCatalogQueryProvider` | Implementación de `CatalogQueryProvider` (C2) |
| `RecordingRejected`, `RecordingNotFound` | Erros tipados (`rule()` identifica a regra incumprida) |

## 3. Formato `REPLAY-REC-V1`

Cada gravación é un **sobre** (`<recordingId>.rec.json`) e, segundo o caso, un **ficheiro de contido** no mesmo
directorio. Os bytes do contido son exactamente os do `RawArtifact`; os metadatos nunca entran nel.

| Campo do sobre | Regra (regra de rexeitamento) |
|---|---|
| `format` | `"REPLAY-REC-V1"` (`FORMAT_VERSION`) |
| `recordingId` | `[A-Za-z0-9._-]{1,64}` (`RECORDING_ID`); igual ao nome do sobre sen o sufixo (`RECORDING_ID_FILE`) |
| `origin` | `"SYNTHETIC"` (`ORIGIN_NOT_SYNTHETIC`) |
| `assumptions` | Polo menos un `{id, statement}` (`ASSUMPTIONS_MISSING`); `Assumption` do dominio (`ASSUMPTION_INVALID`); sen ids repetidos (`ASSUMPTION_REPEATED`) |
| `operation` | Un dos catro identificadores de C2 (`OPERATION`) |
| `parameters` | Exactamente as claves que xera a operación: `library` e `types` en `LIST_OBJECTS`, ningunha no resto (`PARAMETERS`) |
| `channel`, `sentText` | Cadeas non baleiras (`FIELD_BLANK`) |
| `outcome` | `RESPONDED` ou `TRANSPORT_FAILED` (`OUTCOME`) |
| `payload` | `{file, mediaType, sha256}`; `file` é un nome simple, non un sobre (`PAYLOAD_FILE_NAME`); hash `sha256:<hex>` (`PAYLOAD_HASH_SYNTAX`) |
| `transport` | Só con `TRANSPORT_FAILED`: `{delivery, localReport: {code, message}}` (`TRANSPORT_FIELDS`, `DELIVERY`) |

`RESPONDED` require contido `application/json` (`PAYLOAD_REQUIRED`, `PAYLOAD_MEDIA_TYPE`).

**`SYN-RESULT-V1`** (só nas respostas): `format`, `columns [{name, type|null}]`, `rows` (cada cela cadea ou null),
`sqlState` (cadea ou null), `sqlCode` (cadea cun enteiro decimal ou null), `warnings` e `errors`
(`{codeKind, code, message}`; `TOOL` non se admite porque non é saída da canle). As regras son `RESULT_FORMAT`,
`RESULT_ROW`, `RESULT_CELL`, `RESULT_SQLCODE` e `RESULT_CODE_KIND`.

**Lectura estrita (sobre e contido):** UTF-8 estrito (`JSON_UTF8`), sen BOM (`JSON_BOM`), chaves duplicadas
rexeitadas pola detección estrita de jackson-core (`JSON_SYNTAX`), sen números (`JSON_NUMBER`) nin booleanos
(`JSON_BOOLEAN`), sen contido despois do valor raíz, campos descoñecidos (`UNKNOWN_FIELD`) e obrigatorios
(`MISSING_FIELD`).

**Regras do conxunto:** a mesma operación e parámetros en dúas gravacións (`DUPLICATE_KEY`); o mesmo suposto con
dous enunciados (`ASSUMPTION_CONFLICT`, anticipa a regra de `SnapshotBuilder`); un contido citado por dous sobres
(`PAYLOAD_SHARED`); un ficheiro que ningún sobre cita (`FILE_UNREFERENCED`); un conxunto sen sobres (`SET_EMPTY`).

## 4. Carga, preflight e execución

| Fase | Que ocorre | Garantía |
|---|---|---|
| 1. Carga (`RecordingLoader.load`) | Le e valida **todo** o conxunto, tamén as gravacións de bibliotecas que despois non se permitan. Todo queda en memoria, inmutable | Ler ficheiros sintéticos non é executar unha consulta. Todo ou nada |
| 2. Preflight (gateway de C2) | Puro; só usa o manifesto | Non chama o provedor (C2) |
| 3. Execución (`CatalogGateway.execute`) | Só cun elemento autorizado. O provedor serve desde memoria | Unha operación rexeitada no preflight ou excluída pola política de bibliotecas non chega nunca a `execute` do provedor |

O provedor non consome nin reconstrúe o elemento autorizado: verificalo segue sendo do gateway. A semántica de C2
non cambia.

## 5. Confinamento de rutas

Conservador e verificable; **non é unha fronteira de seguridade**. Protexe contra erros no conxunto de proba, non
contra un proceso local malicioso nin contra cambios concorrentes do sistema de ficheiros.

1. **Raíz inequívoca.** A base pásase explicitamente e debe ser un directorio (`BASE`). O nome do conxunto é un nome
   simple, sen separadores, `.` nin `..` (`SET_NAME`). A raíz é `realpath(base)/nome`; debe ser un directorio que non
   sexa ligazón e a súa ruta real debe ser exactamente esa (`ROOT`).
2. **Fase 1, sen ler contido.** Lístase só a raíz, sen recursión, lendo os atributos sen seguir ligazóns. Rexéitanse:
   ligazóns simbólicas e puntos de reanálise como as junctions de Windows (`PATH_LINK`), subdirectorios
   (`PATH_SUBDIRECTORY`), ficheiros especiais (`PATH_NOT_REGULAR`), nomes que non sexan simples (`PATH_NAME`, inclúe
   `:` dos fluxos alternativos de NTFS e os nomes que empezan por punto) e ficheiros cuxa ruta real non sexa a
   esperada (`PATH_LINK`). `README.md` e `SHA256SUMS` valídanse igual pero nunca se len.
3. **Referencias.** O contido citado debe ser un ficheiro validado na fase 1 (`PAYLOAD_UNKNOWN`) e ter un tamaño
   dentro do límite **antes** de abrilo (`ENVELOPE_TOO_LARGE`, `PAYLOAD_TOO_LARGE`).
4. **Fase 2.** Só se len ficheiros validados, sen seguir ligazóns e cunha lectura limitada ao tamaño máximo.
5. **Integridade.** O SHA-256 do contido lido debe coincidir co declarado (`PAYLOAD_HASH`). O hash do sobre
   calcúlase sobre os bytes lidos.

Que a base sexa realmente `tests/fixtures/synthetic` é responsabilidade de quen configura o provedor; os tests usan
esa ruta do repositorio.

## 6. Pegada `REPLAY-FP-V1`

SHA-256 dos bytes UTF-8 da forma canónica CANON-V1 (`CanonicalJson` do dominio) de:

```json
{"format":"REPLAY-FP-V1","recordings":[{"envelopeSha256":"sha256:…","payloadSha256":"sha256:…"|null,"recordingId":"…"}, …]}
```

Ordenado por `recordingId` (`String.compareTo`; ids ASCII e únicos, polo que a orde é total e coincide coa dos
bytes). Os campos van nomeados e CANON-V1 fixa a orde das claves e os escapes: non hai concatenacións ambiguas.
`payloadSha256` é null nas gravacións sen contido. A pegada vai en `ProviderManifest.fingerprint`.

## 7. Fallos de transporte

| `delivery` | `payload` | Artefacto | Descodificación |
|---|---|---|---|
| `NOT_SENT` | Ausente (`PAYLOAD_FORBIDDEN` se o hai) | Baleiro, `application/octet-stream` | Ningunha |
| `SENT_NO_RESPONSE` | Ausente (`PAYLOAD_FORBIDDEN`) | Baleiro | Ningunha |
| `INTERRUPTED_DURING_RESPONSE` | Obrigatorio (`PAYLOAD_REQUIRED`); desde C5a pode ter cero bytes | Os bytes parciais, sen cambios (baleiro se non chegou ningún) | **Nunca** |
| `UNDETERMINED` | Opcional; se o hai, polo menos 1 byte | Os bytes recibidos ou baleiro | **Nunca** |

- O informe local é `LocalFailureReport(provedor, versión, code, message, "REPLAY-REC-V1")`; a mensaxe simula o erro
  do cliente local, non do sistema. Convértese nun `Diagnostic` TOOL sen evidencia (C2).
- C3 non crea evidencias. Un fallo de transporte dá sempre `TransportFailed`, nunca `Responded`; a regra de que nunca
  se presenta como `COMMAND_OUTPUT` nin como resposta sintética equivalente aplícase en C4/C5 (§6 de C2).
- A gravación `fail-undetermined` ten como bytes un documento `SYN-RESULT-V1` completo: o test comproba que se
  devolve como bytes dun `TransportFailed`, sen descodificar.

## 8. Provedor

- Manifesto: `ProviderDescriptor(providerId, version, "REPLAY", "Sen pegada: le só ficheiros locais ao iniciar…")`,
  `CATALOG-CONTRACT-V1`, `ProviderKind.REPLAY`, orixe `SYNTHETIC`, operacións declaradas = as que teñen gravación,
  limitacións (inclúe "non valida o comportamento de IBM i") e pegada `REPLAY-FP-V1`.
- `execute`: busca exacta e literal por operación e parámetros (`SYNLIBA` ≠ `synliba`). Orixe
  `ResponseOrigin(REPLAYED_RECORDING, recordingId, hash do sobre, supostos)`. Sen gravación: `RecordingNotFound`.

## 9. Gravacións sintéticas (`replay-c3`)

Dez gravacións (catro operacións, un aviso 01548 literal, un erro SQLSTATE 42704 con `sqlCode` -204, columna
repetida, cadea baleira ≠ NULL, espazos e minúsculas literais, e un fallo por cada estado de entrega). Nomes
inventados (`SYNSYS01`, `SYNLIB*`). Supostos `PV-SYN-C3-01` e `PV-SYN-C3-02`. Os ficheiros JSON teñen unha soa liña e
ningún salto de liña, para que `core.autocrlf` non altere os bytes (o mesmo criterio que os golden de B).
`SHA256SUMS` calculouse con `sha256sum`. Detalle en `tests/fixtures/synthetic/replay-c3/README.md`.

## 10. Tests

| Módulo | Clase | Tests | Que demostra |
|---|---|---|---|
| ibmi-replay | `RecordingLoaderTest` | 42 | Regras do sobre, do contido, dos fallos de transporte e do conxunto, incluído o valor raíz que non é obxecto (`JSON_SHAPE`, remate C3-R02); límites de tamaño antes de ler; ficheiros ignorados nunca lidos |
| | `PathConfinementTest` | 26 | Nomes de conxunto e de contido, base e raíz, subdirectorios, nomes non admitidos, validación de rutas antes de ler, ligazóns simbólicas e junctions como entrada e como raíz |
| | `ReplayCatalogQueryProviderTest` | 12 (13 desde C5a) | Manifesto, bytes exactos, literais, orixe e supostos, os catro estados de entrega, informe TOOL, `RecordingNotFound`, busca literal; desde C5a, interrompida con cero bytes a través do gateway |
| | `LoadPreflightExecutionTest` | 5 | Cero chamadas ao provedor para o rexeitado no preflight e para a biblioteca excluída; a mesma gravación sérvese cando outro plan a permite; unha chamada por operación; execución sen sistema de ficheiros |
| | `FingerprintAndIndependentHashTest` | 5 | Reprodutibilidade; pegada segundo a especificación; cambio dun byte; `SHA256SUMS` (sha256sum) e Node coinciden cos hashes e coa pegada |
| ibmi-application | `ProviderResponseTest` | +3 | Contrato de `sourceAssumptions` (C3-D3) |
| | `DomainIntegrationTest` | +1 | Compatibilidade de `sourceAssumptions` co dominio, sen construír snapshots |
| ibmi-arch-tests | `ReplayDependencyGuardTest` | 6 | Lista de permitidas do pai sen cambios; Jackson só en `ibmi-replay` e só jackson-core; classpath efectivo con `jackson-core-2.21.8.jar` e sen Databind; dominio, aplicación e persistencia sen referencias a `ibmi-replay` nin a Jackson (POM e bytecode), con proba de sensibilidade; paquete partido |

Ademais, as gardas existentes aplícanse ao módulo novo sen cambios: verificador de bytecode (`CORE`), chamadas a
`execute` só desde o gateway, construtores dos elementos autorizados, reflexión e paquete partido de
`ibmi-application`.

**Omisión xustificada:** `PathConfinementTest.symbolicLinksAreRejectedAsEntriesAndAsRoot` omítese neste Windows
porque crear ligazóns simbólicas require un privilexio que o usuario non ten ("El cliente no dispone de un privilegio
requerido"). O caso equivalente de Windows (junctions, que non requiren privilexios) execútase e pasa.

**Regras sen test automatizado (C3-R02):** `PATH_NOT_REGULAR` (require un ficheiro especial, que en Windows non se
pode crear sen privilexios nin ferramentas alleas ao proxecto; as junctions rexéitanse antes como `PATH_LINK`) e
`PATH_IO` (require un erro de E/S nun ficheiro xa validado; en Windows podería provocarse cun bloqueo de ficheiro,
pero o test dependería dun só sistema operativo). O detalle está no comentario de `RecordingLoaderTest`.

**Remate C3-R03:** `ReplayCatalogQueryProviderTest` comproba, para os catro estados de entrega, que o código e a
mensaxe do informe local nunca aparecen nos bytes recibidos (substitúe unha aserción que sempre era certa). O número
de tests da clase non cambia.

## 11. Limitacións e riscos

- Non é validación de IBM i: `SYN-RESULT-V1` e os valores son inventados.
- O confinamento non protexe contra procesos locais nin contra cambios entre a fase 1 e a fase 2 (o hash detecta os
  do contido, non os do sobre, que non leva hash declarado).
- O verificador de bytecode só examina as clases do reactor, non o jar de jackson-core; o noso código só crea
  analizadores sobre texto en memoria.
- A detección de chaves duplicadas depende de jackson-core; o test comproba a mensaxe da versión fixada.
- Os ficheiros das gravacións non poden levar saltos de liña: se `core.autocrlf` os alterase, o cargador rexeitaría
  o conxunto (`PAYLOAD_HASH`), nunca o serviría alterado.
- Unha dependencia externa en produción por primeira vez fóra de SQLite, só neste módulo e sen Databind.

## 12. Pendentes para etapas seguintes

- C4/C5: copiar `sourceAssumptionIds` a `ExtractionStep.assumptionIds` e os supostos ao snapshot.
- C5: tratamento de `RecordingNotFound` e doutras excepcións do provedor no orquestrador. C5a implementou a parte de
  C2: `ProviderInvocationException`, `ProviderCannotServeOperation` (que `RecordingNotFound` estende) e a envoltura
  da chamada `provider.execute(token)` no gateway (§11 do documento de C2). Segue pendente que o orquestrador de C5
  interprete e xestione estas excepcións.
- C5: decidir se se persiste no snapshot a gravación (`sourceId`, `sourceHash`) ou a pegada do conxunto.
- C6: organización do corpus de escenarios (o cargador actual só admite conxuntos planos, sen subdirectorios).
- Pendentes de C2 que seguen abertos: `NOT_SENT` fronte a `sentText`, `Diagnostic` TOOL no snapshot, versión da
  allowlist no snapshot, `providerId` en `run.providers`.
- INC-B-01 segue aberta.

## 13. Validación (2026-11-30)

Comando, desde `src/backend`, con `JAVA_HOME` = JDK 21.0.12.1 (o enforcer `[21,22)` pasou en todos os módulos):
`./mvnw -B clean verify`. Sen `-DskipTests`. Rexistros completos e informes de surefire de cada execución gardados
fóra do repositorio antes da execución seguinte.

**Implementación inicial de C3** (antes dos remates da revisión independente):

| Execución | Resultado Maven | domain | application | replay | persistence | arch-tests | Válida |
|---|---|---|---|---|---|---|---|
| 1 | BUILD SUCCESS | **0** (ver 13.1) | 88 | 89 (1 omitido) | 84 | 49 | **Non** |
| 2 | BUILD SUCCESS | 116 | 88 | 89 (1 omitido) | 84 | 49 | Si |
| 3 | BUILD SUCCESS | 116 | 88 | 89 (1 omitido) | 84 | 49 | Si |

- As execucións 2 e 3 son consecutivas, sen ningún cambio de ficheiros entre elas, e dan as mesmas clases e contaxes.
  A execución 1 non é evidencia válida (§13.1).

**Validación final, despois dos remates** (C3-R01, C3-R02, C3-R03 e C3-R09, con `failIfNoTests` activo):

| Execución | Resultado Maven | domain | application | replay | persistence | arch-tests | Válida |
|---|---|---|---|---|---|---|---|
| R1 | BUILD SUCCESS | 116 | 88 | 90 (1 omitido) | 84 | 49 | Si |
| R2 | BUILD SUCCESS | 116 | 88 | 90 (1 omitido) | 84 | 49 | Si |

- R1 e R2 son dúas `clean verify` completas e consecutivas, sen ningún cambio de ficheiros entre elas, e dan as
  mesmas clases e contaxes. Son a evidencia válida do estado final de C3.
- Fronte á execución 3, a única diferenza é `RecordingLoaderTest` (de 41 a 42, polo test de `JSON_SHAPE`). Non se
  perdeu ningún test.
- Con `failIfNoTests` activo, un módulo que non execute ningún test fai fallar o build. Comprobouse nun proxecto
  illado fóra do repositorio, cunha copia idéntica do POM pai e unha clase `Test*` sen tests: o build falla con "No
  tests were executed!", e co POM pai anterior pasaba en silencio coa mesma firma que a execución 1.
- En todas as execucións válidas: sen fallos nin erros. A única omisión é a do test de ligazóns simbólicas (§10), e o
  test de junctions execútase. O único aviso é o xa coñecido "JAR will be empty" de `ibmi-arch-tests`. Ningún volcado
  de surefire.
- Contaxes: application 88 = 84 de C2 + 4 de C3-D3; replay 90 = 89 + 1 de C3-R02; arch-tests 49 = 43 + 6 de
  `ReplayDependencyGuardTest`.

### 13.1 Incidencia da execución 1 (aberta, sen causa confirmada)

- **Síntoma:** en `ibmi-domain`, surefire iniciou o proceso de tests e informou "Tests run: 0", sen ningunha clase
  executada, sen erro e sen informes. O build terminou en BUILD SUCCESS: **un fallo silencioso**, detectado só
  comparando as contaxes. A execución non se considera válida.
- **Compilación:** as mensaxes de compilación do dominio (64 fontes e 12 de test) son idénticas ás da execución 2.
  A única diferenza na fase de dominio é que non se executou ningunha clase.
- **Datas (recollidas antes de que a execución 2 borrase `target`):** as 12 clases de test escribíronse entre
  10:15:35,84 e 10:15:36,95, e o directorio `surefire-reports` ten data 10:15:36,713, anterior ás últimas clases
  (`IdentityGuardTest.class`, 10:15:36,950). Na execución 3, como control, as clases de test escribíronse en 0,53 s
  e o primeiro informe de surefire é 1,4 s posterior á última. A evidencia é compatible cunha escritura en
  `target/test-classes` que se solapou co inicio de surefire, pero non o demostra.
- **Contexto:** o servidor Java de VS Code (JDT LS, PID 12068) estaba activo. O seu rexistro non ten entradas desde as
  09:11:44, polo que non achega evidencia nin a favor nin en contra. Durante a implementación o IDE avisou de que o
  POM cambiara.
- **Outro dato (execución 3):** o directorio `ibmi-domain/target/surefire-reports` modificouse ás 10:19:24,87, 53 s
  despois do último informe e mentres corría `EnforcerFixtureTest` noutro módulo; ningún ficheiro ten esa data.
  Sen causa identificada.
- **Mecanismo (revisión independente, bytecode de surefire 3.5.2 lido cos jars do repositorio local):**
  - "No tests to run." só se escribe se `target/test-classes` non existe; non apareceu.
  - Se a exploración do directorio non atopa ningunha clase, surefire informa 0 tests **sen iniciar o proceso de tests
    nin escribir o banner**. Na execución 1 si se iniciou e escribiu o banner: **atopou polo menos unha clase de test**.
  - No proceso de tests, cada clase atopada pásase por un filtro (`TestPlanScannerFilter`) que pregunta a JUnit se
    contén tests; as que non conteñen ningún descártanse **sen erro**. Un fallo ao cargar a clase si dá erro, como en
    C2.
  - O patrón de inclusión por defecto `**/Test*.java` recolle `TestSnapshots`, que non contén tests. É a única clase
    de test do dominio con esa característica, e era a de data máis antiga entre as clases de test. A clase atopada
    foi, polo tanto, `TestSnapshots` (a lista de clases do proceso de tests non queda no rexistro: é a única
    compatible coa evidencia).
  - Unha exploración que atopa `TestSnapshots.class` pero non as clases `*Test` produce exactamente o observado:
    proceso iniciado, banner, 0 tests, ningún erro e ningún informe.
- **Interpretación:** o mecanismo máis probable é que surefire explorou `target/test-classes` nun estado incompleto.
  **Non está confirmada a causa que produciu ese estado** nin quen escribiu as clases despois. Non se atribúe ningunha
  causa (QC-2). Non se detivo nin se reconfigurou o IDE.
- **Relación con INC-B-01:** é un terceiro síntoma do mesmo tipo (B: recursos non atopados; C2: clase non atopada;
  C3: ningún test executado) no mesmo directorio de OneDrive co IDE activo. É un dato novo para INC-B-01, que segue
  aberta sen atribución causal; non se modificou o documento de decisións.
- **`failIfNoTests` (corrección dunha afirmación anterior desta sección, que pedía comprobalo):** o bytecode de
  surefire 3.5.2 confirma que detecta este caso. Despois de executar o proceso de tests, `SurefireHelper` falla con
  "No tests were executed!" se se completaron 0 tests e `failIfNoTests` está activo; antes do proceso, o propio mojo
  falla tamén se a exploración non atopa ningunha clase ou se non existe o directorio de clases de test. Activalo fai fallar o build en vez de pasar en silencio. Aplicouse nos
  remates de C3 (C3-R09, no `pluginManagement` do POM pai).
- **Validez:** a execución 1 **non se considera evidencia válida** da cobertura de tests de C3. As execucións 2 e 3
  seguen sendo a evidencia válida da implementación revisada.

Verificación local con datos sintéticos; non é validación en IBM i.
