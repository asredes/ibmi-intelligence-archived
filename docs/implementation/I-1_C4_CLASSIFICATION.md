# I-1, Etapa C4: clasificación e correspondencia determinista das respostas de catálogo

| Campo | Valor |
|---|---|
| Ámbito | Incremento I-1, pista local L (B4.10, B4.12, PD-8, F-2, F-3, F-4) |
| Estado | Implementado e probado localmente con datos **sintéticos**. Pendente de revisión da usuaria. Sen commit |
| Base | `stage-b-closed`, punto de control tras C3 (`e76fbfd`) |
| Non inclúe | Orquestración, planificación, propagación entre pasos, cobertura, agregados, capacidades, snapshots, persistencia, normalización, IA, escenarios de C6, nomes reais de columnas (P0), ningunha conexión a IBM i |
| Non modifica | Dominio, persistencia, migracións, contratos de C2, código de produción e gravacións de C3, documentos protexidos, `I-1_STATUS.md` |

Todas as regras son **sintéticas**: ningún código, columna ou valor ten semántica de IBM i verificada, e cada regra que
se aplica cita o seu suposto `PV-C4-*`. Non é validación en IBM i.

## 1. Módulo e tipos

Paquete `ibmi.intelligence.application.classification` en `ibmi-application` (política `CORE`; só depende do dominio
e dos contratos de C2). Non depende de `ibmi-replay`, Jackson nin a persistencia.

| Tipo | Papel |
|---|---|
| `StepClassifier.classify(StepContext, GatewayResult.Sent)` | Función pura: clasificación e correspondencia dun paso |
| `StepContext(ordinal, system, operation, libraryNamespace)` | Contexto que proporciona C5. Incoherente → `IllegalArgumentException`, sen diagnóstico |
| `StepClassification.Classified` | Paso do dominio (`ExtractionStep` coa execución e os supostos), artefacto, evidencias de fila, observacións, identificadores, perfil, colocacións, diagnósticos e supostos |
| `StepClassification.NotRepresentable` | Abstención: motivo, **resposta orixinal completa**, diagnósticos recibidos e diagnóstico adicional da abstención, supostos da orixe |
| `ClassifySynV1`, `MapSynV1`, `AspSynV1` | As tres regras versionadas, cos seus supostos |
| `LibraryPlacement` | Namespace e posibilidade de listar dunha biblioteca enumerada |
| `ColumnMapper` (interna) | Correspondencia todo ou nada |

## 2. `CLASSIFY-SYN-V1`

Precedencia (primeira que coincide):

| # | Condición | Resultado |
|---|---|---|
| T1 | `TransportFailed` NOT_SENT ou UNDETERMINED | Abstención |
| T2 | `TransportFailed` SENT_NO_RESPONSE ou INTERRUPTED_DURING_RESPONSE | FAILED (texto intentado, sen SQLSTATE nin filas; informe local como diagnóstico TOOL) |
| R1 | Aviso ou erro de tipo TOOL nun `Responded` | Abstención |
| R2 | SQLSTATE `01…` sen avisos | Abstención (E9) |
| R3 | Erros con SQLSTATE `00000` | Abstención |
| R4 | Avisos con SQLSTATE `00000` | Abstención |
| R5 | Erros, todos `(MESSAGE_ID, SYN-AUTH-01)` | UNAUTHORIZED |
| R6 | Erros, todos `(MESSAGE_ID, SYN-UNAV-01)` | UNAVAILABLE |
| R7 | Outros erros (descoñecidos ou mesturados) | FAILED |
| R8 | Sen erros e SQLSTATE nulo, baleiro ou distinto de `00000` e de `01…` | FAILED |
| R9 | Sen erros, SQLSTATE `01…` e avisos | COMPLETED_WITH_WARNINGS → FAILED se falla a correspondencia |
| R10 | Sen erros nin avisos e SQLSTATE `00000` | COMPLETED → FAILED se falla a correspondencia |

- O SQLCODE consérvase literal e nunca decide.
- Avisos: un `StepWarning` por aviso, literal; `authorizationRelated` só para `(SQLSTATE, 01548)` (caso de proba).
- R1 só se aplica aos códigos TOOL que trae a canle nun `Responded`. Os diagnósticos TOOL que crea C4 (transporte,
  abstención, correspondencia, ASP) non son entrada e non activan R1.
- Todos os pasos executados constrúense cos construtores do dominio: COMPLETED sen avisos e con `00000`;
  COMPLETED_WITH_WARNINGS con avisos e `01…`; E9 sempre cumprida porque R2 exclúe o caso sen avisos.

## 3. `MAP-SYN-V1` (todo ou nada)

Só se fai a correspondencia se a clasificación provisional é COMPLETED ou COMPLETED_WITH_WARNINGS. Se falla, o paso
pasa a FAILED e **descártase todo** (evidencias de fila, observacións, identificadores, perfil, colocacións e
diagnósticos de ASP). As filas quedan só no artefacto.

| Operación | Obrigatorias | Opcionais | Cardinalidade | Saída |
|---|---|---|---|---|
| `SYSTEM_IDENTITY` | Polo menos unha de `SYN_SYSNAME`, `SYN_SERIAL`, `SYN_RDB`, `SYN_VSERIAL`, `SYN_PARTITION` | As outras | Exactamente 1 | 5 identificadores (ID-SYS, ID-SER, ID-RDB, ID-VSER, ID-PART): presente → OBSERVED literal (tamén `""`); ausente ou NULL → UNAVAILABLE |
| `SYSTEM_PROFILE` | `SYN_RELEASE`, `SYN_PTF_GROUP` (non baleiro), `SYN_PTF_LEVEL` (non NULL) | `SYN_PTF_STATUS`, `SYN_JOB_CCSID` | 1 ou máis (unha fila por grupo) | `SystemProfile`; grupos sen repetir; versión e CCSID iguais en todas as filas |
| `LIST_LIBRARIES` | `SYN_LIBNAME` (non baleiro) | `SYN_CREATED`, `SYN_ASP_KIND`, `SYN_IASP_NAME`, `SYN_TEXT` | 0 ou máis; nomes sen repetir | Observación, colocación e evidencia por fila |
| `LIST_OBJECTS` | `SYN_OBJNAME`, `SYN_OBJTYPE` (non baleiros) | `SYN_CREATED`, `SYN_OBJLIB`, `SYN_TEXT`, `SYN_OWNER`, `SYN_ATTRIBUTE` | 0 ou máis; (nome, tipo) sen repetir | Observación e evidencia por fila, en `*SYSBAS` |

- Columnas declaradas repetidas → FAILED; as non declaradas ignóranse (quedan no artefacto).
- Os valores obrigatorios nunca poden ser NULL; ademais, non baleiros só onde o dominio o esixe.
- `SYN_OBJLIB` presente (tamén NULL) e distinto literal da biblioteca do ámbito → FAILED. Tipo non pedido → FAILED.
- 0 filas: COMPLETED con 0 observacións en bibliotecas e obxectos (coa cabeceira obrigatoria); FAILED en identidade
  e perfil (sen fila non hai evidencia; un perfil sen grupos afirmaría "sen PTF").
- Atributos das observacións: as columnas opcionais declaradas (presente, NULL ou columna ausente). Encarnación
  coñecida se `SYN_CREATED` está presente; se non, descoñecida (INV-OI-4).
- Orde fixa das comprobacións (a primeira que falla detense; un só diagnóstico de correspondencia por paso):
  cabeceira na orde declarada (obrigatoria ausente → repetida); condicións da operación e cardinalidade; filas por
  índice (valor obrigatorio → valor non representable → fóra de ámbito → tipo non pedido → repetido → distinto entre
  filas).
- Diagnóstico: `ERROR`, `TOOL`, código `MAP-SYN-V1:<motivo>`, mensaxe fixa con columna e fila (nunca valores de cela),
  paso, **sen evidencia**, regra `MAP-SYN-V1`. Motivos: `REQUIRED_COLUMN_ABSENT`, `DUPLICATE_COLUMN`, `CARDINALITY`,
  `REQUIRED_VALUE_MISSING`, `UNREPRESENTABLE_VALUE`, `OUT_OF_SCOPE`, `TYPE_NOT_REQUESTED`, `DUPLICATE_VALUE`,
  `INCONSISTENT_VALUE`.

## 4. `ASP-SYN-V1`

| Caso | Condición | Namespace | Listable |
|---|---|---|---|
| SYSBAS | `SYN_ASP_KIND` = `SYSBAS` e `SYN_IASP_NAME` ausente ou NULL | `*SYSBAS` | Si |
| IASP | `SYN_ASP_KIND` = `IASP` e `SYN_IASP_NAME` presente, non baleiro e distinto de `*SYSBAS` e `*ASP_UNDETERMINED` | o nome, literal | Non |
| Indeterminado | Calquera outro caso | `*ASP_UNDETERMINED` | Non |

Os non listables emiten un diagnóstico `WARNING`, `TOOL` (`ASP-SYN-V1:UNSUPPORTED_IASP` ou
`ASP-SYN-V1:ASP_UNDETERMINED`), ligado á evidencia da fila.

**Límite con C5 (non demostrado en C4):** C4 só identifica namespace e listabilidade. Non produce cobertura nin
autoriza consultas a un IASP. O ámbito de biblioteca do dominio non leva namespace e as consultas buscan as
bibliotecas polo nome; por iso C4 esixe nomes únicos na enumeración e só clasifica `LIST_OBJECTS` con `*SYSBAS`. C5
non pode converter a falta de listaxe dunha biblioteca non listable en ausencia de obxectos, e debe garantir a
coherencia da cobertura e do agregado para esas bibliotecas. C4 non comproba que o plan respecte a listabilidade.

## 5. Supostos, evidencias, identificadores e diagnósticos

- **Supostos do paso:** os da orixe máis os das regras aplicadas: `PV-C4-CLS-TRANSPORT` (T2), `PV-C4-CLS-AUTH` (R5),
  `PV-C4-CLS-UNAV` (R6), `PV-C4-CLS-01548` (se hai ese aviso), `PV-C4-MAP-SYN` (se se fixo a correspondencia, tamén se
  falla), `PV-C4-CLS-SUCCESS` (só COMPLETED final), `PV-C4-ASP-SYN` (enumeración correcta con filas). Un suposto da
  orixe co identificador dunha regra e outro enunciado → abstención `ASSUMPTION_CONFLICT`.
- **Evidencias:** unha `CATALOG_ROW` por fila correspondida: hash do artefacto, paso, fila, columnas presentes na orde
  declarada, `ProducedBy("ibmi-application/classification", "MAP-SYN-V1", "1")`, `PRIMARY_PRESERVED` (como os
  fixtures sintéticos de B; a orixe sintética márcaa o snapshot). Sen evidencias derivadas (sen normalización).
- **Identificadores:** os do dominio, derivados do contido (`EVIDENCE-ID-V1`, `DIAGNOSTIC-ID-V1`,
  `INCARNATION-ID-V1`); observacións por (paso, fila). Sen datas, valores aleatorios nin orde non garantida (garda
  `ClassificationDeterminismGuardTest`).
- **Diagnósticos:** un por aviso (WARNING) ou erro (ERROR) da canle, cos tipos e códigos literais e a regra
  `CLASSIFY-SYN-V1`; o informe local de T2; o de correspondencia; os de ASP. Os que terían o mesmo identificador
  emítense unha vez, na orde da primeira aparición (a lista completa de avisos queda no paso).
- **Trazabilidade:** observación → evidencia da súa fila → paso, fila, columnas, regra e hash; identificadores → a
  evidencia da fila 0, fonte `step:<ordinal>` e canle; perfil → as evidencias de todas as filas (o modelo non liga
  cada grupo de PTF á súa fila).

## 6. Abstención e conservación (autorización, punto 3)

`NotRepresentable` conserva a resposta recibida **completa e sen cambios** (bytes, orixe, avisos e erros literais
ou, nun fallo de transporte, o informe local). `receivedDiagnostics` é a súa representación como diagnósticos, sen
paso; `abstentionDiagnostic` (TOOL, `CLASSIFY-SYN-V1:<motivo>`, sen paso nin evidencia) é adicional e non substitúe
ningún. Non se modifica C2 nin o dominio.

**Diagnósticos duplicados (m5).** `receivedDiagnostics` elimina os diagnósticos que terían o mesmo identificador
(conserva o primeiro, na orde de aparición). As repeticións non se perden: seguen sendo recuperables na resposta
orixinal (`response`), que se conserva completa.

**Sen contexto do paso (m2).** `NotRepresentable` non incorpora o contexto do paso (ordinal nin operación): ese
contexto ténno quen chama (C5). O diagnóstico explicativo e os diagnósticos recibidos teñen ordinal nulo, polo que
dúas abstencións iguais en pasos distintos, ou o mesmo informe local repetido, dan diagnósticos co mesmo
identificador. É un requisito de C5 (§10), non se resolve en C4.

## 7. Decisións aplicadas

| # | Decisión | Aplicación |
|---|---|---|
| D-C4-1 | NOT_SENT e UNDETERMINED → abstención | T1 |
| D-C4-2 | SQLSTATE 01 sen aviso → abstención | R2 |
| D-C4-3 | Respostas sen éxito: sen observacións nin evidencias de fila | Todo ou nada |
| D-C4-4 | Paquete en `ibmi-application` | §1 |
| D-C4-5 | Sen normalización; F-6 adiada | Valores literais; sen evidencias derivadas |
| D-C4-6 | C4 non produce capacidades | Pendente para C5/C6 ou P0 |
| D-C4-7 | Compatibilidade con construtores e asercións explícitas, sen snapshots | `C4Fixtures.assertConsistent` |
| D-C4-8 | `replay-c4/` co xerador `scripts/generate-replay-c4.js` e `--check` | §8 |

**Concrecións e desviacións respecto da proposta (todas dentro do alcance):**
1. `UNREPRESENTABLE_VALUE`: `SYN_CREATED` presente pero baleiro non se pode representar (a encarnación coñecida esixe
   un valor non baleiro e INV-OI-4 prohibe a descoñecida cunha data presente) → FAILED. Tamén é a rede de seguridade
   se o dominio rexeitase un elemento por outra restrición: nunca se conserva nada parcial.
2. Valores obrigatorios: sempre non NULL; non baleiros só onde o dominio o esixe (`SYN_RELEASE` e `SYN_PTF_LEVEL`
   admiten `""`).
3. Mensaxe da canle baleira: o dominio esixe unha mensaxe non baleira no diagnóstico; nese caso o diagnóstico leva o
   texto fixo `StepClassifier.BLANK_CHANNEL_MESSAGE`. A mensaxe literal consérvase no aviso do paso e no artefacto.
4. Erros idénticos da canle dan un só diagnóstico; o paso executado do dominio non garda os erros, así que a súa
   multiplicidade só queda no artefacto.
5. `Classified` inclúe o `ExtractionStep` completo (cos supostos), non só a execución.
6. O `--check` do xerador compara as gravacións byte a byte e tolera CRLF só en `SHA256SUMS` (texto).
7. Garda nova `ClassificationDeterminismGuardTest`.

## 8. Gravacións `replay-c4/` e xerador

Nove gravacións (identidade, perfil, enumeración con SYSBAS, IASP e ASP indeterminado, obxectos COMPLETED,
UNAUTHORIZED, COMPLETED_WITH_WARNINGS, transporte enviado, NOT_SENT e fóra de ámbito), xeradas por
`scripts/generate-replay-c4.js` (Node, sen rede). O xerador só crea ou sobrescribe os ficheiros da súa lista fixa,
nunca borra, detense se atopa ficheiros alleos (salvo `README.md`, escrito a man) e o modo `--check` comproba o disco.
JSON dunha soa liña sen saltos de liña. `replay-c3` non se tocou.

## 9. Tests

| Módulo | Clase | Tests | Que demostra |
|---|---|---|---|
| ibmi-application | `ClassifySynV1Test` | 24 | T1–R10, precedencia, abstencións e conservación, supostos aplicados, SQLCODE literal, fallo de correspondencia, diagnósticos repetidos, mensaxe baleira, conflito de supostos, contexto incoherente, determinismo |
| | `MapSynV1Test` | 10 | Contratos das catro operacións, cardinalidades, NULL, ausente, repetidos, literais, fóra de ámbito, tipo non pedido, orde das comprobacións, todo ou nada |
| | `AspSynV1Test` | 4 | Os tres casos do contrato e os literais reservados; invariantes de `LibraryPlacement` |
| ibmi-replay | `C4ReplayIntegrationTest` | 2 | Plan completo reprodución → gateway → C4 sobre `replay-c4`; dúas execucións idénticas |
| | `ReplayC4FixturesTest` | 3 | `--check` do xerador; SHA256SUMS = hashes de Java; o cargador acepta o conxunto; JSON sen saltos de liña |
| ibmi-arch-tests | `ClassificationDeterminismGuardTest` | 2 | Sen fontes non deterministas no paquete; sensibilidade e sen falsos positivos |

`C4Fixtures.assertConsistent` aplica a cada paso clasificado as regras do validador que dependen só del (D-3,
INV-EV-1/5/6, B4.1, G-4, PD-12, diagnósticos únicos) e a política todo ou nada. A validación sobre o snapshot é de C5.

## 10. Limitacións e pendentes

- Todo é sintético; `00000`, `01…`, `01548`, `SYN-AUTH-01` e `SYN-UNAV-01` son convencións con suposto.
- C4 non comproba que o plan respecte a listabilidade; a coherencia de cobertura e agregado das bibliotecas non
  listables é un requisito de C5.
- Perfil: trazabilidade por perfil, non por grupo de PTF.
- Pendentes para C5: que facer coas abstencións (incluído NOT_SENT fronte a `sentText`); a orixe das capacidades
  (D-C4-6); a persistencia da versión da allowlist; o tratamento das excepcións do provedor; os de C2 e C3 abertos.
- F-6 (normalización rexistrada) adiada ata que exista unha normalización real e se propoña o cambio de modelo.
- **Requisito para C5 (m2):** ao incorporar abstencións ao snapshot, C5 debe resolver as posibles colisións de
  identificadores dos seus diagnósticos (ordinal nulo, §6), preservando a trazabilidade de cada abstención co paso
  de orixe. Non se modifica C4 nin o contrato do dominio para isto.
- **Límites da garda de determinismo (m3):** `ClassificationDeterminismGuardTest` usa unha lista pechada de clases e
  métodos prohibidos (`UUID`, `Random`, `SecureRandom`, `ThreadLocalRandom`, `Clock`, `System.currentTimeMillis`,
  `System.nanoTime`, `Math.random` e os `now()` de `Instant`, `LocalDateTime`, `LocalDate`, `ZonedDateTime` e
  `OffsetDateTime`). Non garante detectar todos os mecanismos indirectamente non deterministas, entre eles: outras
  APIs temporais (por exemplo `LocalTime.now` ou `Year.now`); xeradores aleatorios que non están na lista (por
  exemplo `SplittableRandom`); variables de ambiente e propiedades do sistema; dependencias da configuración
  rexional; a orde de iteración non garantida de coleccións; e valores construídos dinamicamente (por exemplo,
  nomes de clase ou métodos obtidos por reflexión en tempo de execución). A revisión independente de C4 confirmou
  que o código actual non usa ningún destes mecanismos (as coleccións hash só se usan para buscar e comprobar
  pertenza, nunca se percorren); iso non significa que a garda os detecte.
- INC-B-01 segue aberta.

## 11. Validación (2026-11-30)

Comando, desde `src/backend`, con `JAVA_HOME` = JDK 21.0.12.1 (o enforcer `[21,22)` pasou en todos os módulos) e
`failIfNoTests` activo: `./mvnw -B clean verify`. Sen `-DskipTests`. Rexistros completos e informes de surefire de
cada execución gardados fóra do repositorio antes da seguinte.

| Execución | Resultado | domain | application | replay | persistence | arch-tests |
|---|---|---|---|---|---|---|
| 1 | BUILD SUCCESS | 116 | 126 | 95 (1 omitido) | 84 | 51 |
| 2 | BUILD SUCCESS | 116 | 126 | 95 (1 omitido) | 84 | 51 |

- Dúas execucións completas e consecutivas, sen ningún cambio de ficheiros entre elas, coas mesmas clases e contaxes.
- Contaxes: application 126 = 88 + 38 de C4; replay 95 = 90 + 5 de C4e; arch-tests 51 = 49 + 2 da garda de
  determinismo.
- A única omisión segue sendo a das ligazóns simbólicas (C3, privilexios de Windows). O test do `--check` do xerador
  executouse nas dúas e non se omitiu. Ningún volcado de surefire. Ningunha incidencia de tipo INC-B-01.
- Comprobacións manuais adicionais: `node scripts/generate-replay-c4.js --check` → `CHECK OK 17 ficheiros`;
  `sha256sum -c SHA256SUMS` en `replay-c4/` sen erros; ningún byte CR nin LF nos JSON; o xerador négase a escribir e
  a comprobar se hai un ficheiro alleo no directorio (proba manual cun ficheiro temporal, xa borrado).

Verificación local con datos sintéticos; non é validación en IBM i.
