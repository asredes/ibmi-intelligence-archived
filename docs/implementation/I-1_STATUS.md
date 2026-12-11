# Estado de I-1 (pista local L)

> **Todos os datos usados ata agora son SINTÉTICOS.** Ningunha comprobación deste documento é unha validación en IBM i.
> I-1 está implementado parcialmente: dominio (modelos de contido I1-B2 e I1-B3), persistencia, contratos de
> aplicación, provedor de reprodución e clasificación e correspondencia determinista. Falta completar C5 (persistencia
> de I1-B3, orquestrador e servizo de snapshots, integración), o corpus de escenarios (C6), a API e a UI.
> **Etapa B (dominio e persistencia, incluída a corrección B′): PECHADA o 2026-11-27** por aprobación da usuaria.
> **Etapa C: C1, C2, C3 e C4 PECHADAS** (C4 o 2026-11-30, commit `fc541d9`). **C5 en curso:** C5a (`25818e2`) e C5b
> (`576c001`) completadas e comprometidas en Git; C5c, C5d e C5e pendentes de autorización. C6 sen comezar.

Clasificación: **Implementado** (hai código), **Probado** (hai tests automatizados executados e en verde),
**Simulado** (funciona só con datos sintéticos ou provedores de reprodución), **Pendente** (sen código).

| Etapa | Estado |
|---|---|
| A — Inspección e planificación | Completada |
| B — Dominio e persistencia (+ B′) | **Pechada** (2026-11-27, `b2595af`) |
| C — Datos sintéticos e provedor de reprodución | **En curso.** C1 pechada (`2828def`, `I-1_C1_ARCHITECTURE_GUARDS.md`); C2 pechada (`f04a048`, `I-1_C2_APPLICATION_CONTRACTS.md`); C3 pechada (`1ee2cca`, `I-1_C3_REPLAY_PROVIDER.md`); C4 pechada (`fc541d9`, `I-1_C4_CLASSIFICATION.md`). C5 en curso: C5a completada (`25818e2`, `I-1_C2_APPLICATION_CONTRACTS.md` §11); C5b completada (`576c001`, `I-1_C5B.md`); C5c, C5d e C5e pendentes de autorización. C6 sen comezar |
| D — API e UI | Pendente |
| E — Validación final de I-1 | Pendente |

| Elemento | Estado | Evidencia |
|---|---|---|
| Modelo de dominio de I-1 (B5 + B5.10), modelo de contido I1-B2 | Implementado, probado. I1-B2 segue conxelado desde C5b: forma canónica e golden sen cambios | `src/backend/ibmi-domain`, 166 tests (116 ata C5a, 50 de C5b) |
| Modelo de contido I1-B3 (C5b): entrega declarada dos pasos (`DeliveryReport`, `attemptedText`), interrupción da execución (`RunInterruption`), PD-12 estendida, resolución determinista de supostos (`C5-ASSUMPTIONS-V1`, DB-4) e agregado con interrupción | Implementado, probado, **simulado**. Só se crea a petición explícita; aínda non se pode gardar nin cargar (C5c). Forma canónica comprobada con golden e con Node | `C5bModelTest`, `C5bInterruptionContractTest`, `C5bCanonicalGoldenTest`, `C5bNodeIndependentCanonTest`; `tests/golden/stage-c5b/` |
| Garda de identidade (A1.2.2; G-3: UNCONFIRMED bloquea) | Implementado, probado con identidades sintéticas | `IdentityGuardTest`, `SnapshotInvariantsTest` |
| Cobertura, derivación D-3, tipos pedidos (G-4), agregado verificado (PD-3) | Implementado, probado | `CoverageDerivationTest`, `SnapshotInvariantsTest` |
| Consultas de ausencia (INV-COV-5, G-4, PD-5, PD-10) | Implementado, probado | `InventoryQueryTest` |
| Snapshot inmutable, content_hash e manifest_hash (D-4); validación independente con Node | Implementado, probado | `SnapshotImmutabilityAndHashTest`, `ReproducibilityTest`, `CanonicalContentGoldenTest`, `NodeIndependentCanonTest` |
| SQLite: creación, migracións V001–V003, gardado, carga, integridade, rollback | Implementado, probado | `src/backend/ibmi-persistence-sqlite`, 91 tests (84 ata C5a, 7 de C5b) |
| Garda de modelo de contido no gardado (I-PERS-MODEL, C5b): antes da transacción, `save` verifica o esquema con `MigrationRunner.verify` e só escribe os modelos que admite a versión aplicada (V003: só I1-B2); o trigger de V003 é a segunda barreira | Implementado, probado. Un I1-B3 non se pode gardar baixo V003. `load()` e `IntegrityChecker` seguen só con I1-B2 | `ContentModelGuardTest` |
| Protección contra REPLACE (G-1, G-2) | Implementado, probado con SQL ordinario | `ReplaceProtectionTest` |
| Actualización desde unha base de datos da Etapa B | Implementado, probado cun fixture sintético | `LegacyUpgradeTest` |
| Separación de orixes (D-5) | Implementado, probado | `DataOriginSeparationTest`, `ReplaceProtectionTest` |
| Detección de snapshots persistidos en WRITING (E15, achado `INCOMPLETE_SNAPSHOT`) | Implementado, probado (C1-B). Só informa; non borra nin repara. Segue sendo unha limitación coñecida que poidan existir | `IncompleteSnapshotScanTest` |
| Contratos de aplicación: operacións de catálogo tipadas, respostas, manifesto do provedor e gateway (C2) | Implementado, probado | `src/backend/ibmi-application` (132 tests: 88 de C2 e C3-D3, 38 de C4, 6 de C5a) |
| Excepcións do provedor no gateway (C5a): `ProviderInvocationException` e `ProviderCannotServeOperation` (que `RecordingNotFound` estende) | Implementado, probado. O tratamento no orquestrador é de C5d; a representación no snapshot está definida en C5b (`I-1_C5B.md` §4.2) | `ProviderInvocationContractTest`; `I-1_C2_APPLICATION_CONTRACTS.md` §11 |
| Allowlist de operacións (D-9, parte de operacións), preflight do plan e elementos autorizados de uso único (C2) | Implementado, probado. `STRICT_READ_ONLY` non permite ningunha das catro operacións (clasificación E0 Inferido) | `OperationAllowlistTest`, `PlanPreflightTest`, `AuthorizedOperationTest`, `CatalogGatewayTest` |
| Supostos `PV-` da fonte en `ResponseOrigin` (C3-D3) | Implementado, probado. C4 cópiaos a `ExtractionStep.assumptionIds`; a súa incorporación ao snapshot é de C5 | `ProviderResponseTest`, `DomainIntegrationTest`, `ClassifySynV1Test` |
| Provedor de reprodución (`REPLAY-REC-V1`, `SYN-RESULT-V1`, pegada `REPLAY-FP-V1`) e conxuntos sintéticos (C3; `replay-c4` en C4) | Implementado, probado, **simulado**. `replay-c3`: 10 gravacións; `replay-c4`: 9 gravacións con columnas `SYN_*`, xeradas por `scripts/generate-replay-c4.js` (con `--check`). Non valida IBM i | `src/backend/ibmi-replay`, 96 tests desde C5a (1 omitido por privilexios de Windows); `tests/fixtures/synthetic/replay-c3/`, `tests/fixtures/synthetic/replay-c4/` |
| Clasificación determinista do resultado do paso (`CLASSIFY-SYN-V1`, T1–R10, abstencións `NotRepresentable`) (C4) | Implementado, probado, **simulado**. Códigos e convencións sintéticos con supostos `PV-C4-*` | `ClassifySynV1Test`, `C4ReplayIntegrationTest` |
| Correspondencia estrita de columnas sintéticas (`MAP-SYN-V1`, todo ou nada): evidencias de fila, observacións, identificadores e perfil (C4) | Implementado, probado, **simulado**. Sen normalización (F-6 adiada); columnas `SYN_*` non validadas contra IBM i (P0) | `MapSynV1Test`, `C4ReplayIntegrationTest` |
| Identificación do ASP das bibliotecas enumeradas (`ASP-SYN-V1`; PD-8): `*SYSBAS`, IASP con nome ou `*ASP_UNDETERMINED`, sen asumir \*SYSBAS | Implementado, probado, **simulado** (C4). Só identifica namespace e listabilidade; a coherencia da cobertura e do agregado das bibliotecas non listables é **pendente** (C5) | `AspSynV1Test`, `C4ReplayIntegrationTest` |
| Capacidades do provedor e do sistema | **Pendente** (C4 non produce capacidades, D-C4-6) | — |
| Corpus de escenarios sintéticos S01–S14 | **Pendente** (C6) | — |
| Persistencia completa de I1-B3 (V004, gardado, carga e `IntegrityChecker`) | **Pendente** (C5c, sen autorizar) | — |
| Orquestrador e servizo de snapshots | **Pendente** (C5d, sen autorizar) | — |
| Comprobación automática de ausencia de conexión a IBM i | Implementado, probado (C1-A, ampliado en C2, C3 e C4): dependencias prohibidas e lista de permitidas (enforcer) e verificador de bytecode dos módulos de produción. **Non é un illamento absoluto** da rede nin do sistema operativo | `EnforcerFixtureTest`, `BytecodeScannerTest`, `ProductionModulesScanTest`, `ApplicationAccessGuardTest`, `ReplayDependencyGuardTest`, `ClassificationDeterminismGuardTest` (arch-tests, 51 tests) |
| Determinismo da clasificación (C4) | Implementado, probado. Garda de bytecode cunha lista pechada de fontes non deterministas; **non** detecta todos os mecanismos indirectos (`I-1_C4_CLASSIFICATION.md` §10) | `ClassificationDeterminismGuardTest` |
| Build sen pasos silenciosos con 0 tests (`failIfNoTests`, C3-R09) | Implementado; comprobado nun proxecto illado | `src/backend/pom.xml`; `I-1_C3_REPLAY_PROVIDER.md` §13 |
| API local | **Pendente** (Etapa D) | — |
| UI | **Pendente** (Etapa D) | — |
| Verificación real (G-1..G-4 de B9) | **Pendente**, fóra da pista L | — |

## Peche de C4 (`fc541d9`)

- Implementación C4a–C4e en `ibmi.intelligence.application.classification` (`ibmi-application`): `CLASSIFY-SYN-V1`,
  `MAP-SYN-V1`, `ASP-SYN-V1` e integración de extremo a extremo, só en test, co provedor de reprodución sintético.
- Commit `fc541d9` (pai `e76fbfd`): 36 ficheiros novos, ningún modificado; 45 tests novos (application 38, replay 5,
  arch-tests 2).
- Validación: dúas `./mvnw -B clean verify` completas e consecutivas con JDK 21.0.12.1 e `failIfNoTests`, sen cambios
  entre elas: domain 116, application 126, replay 95 (1 omitido), persistence 84, arch-tests 51. A única
  omisión é o test de ligazóns simbólicas de C3 (privilexios de Windows). Detalle en `I-1_C4_CLASSIFICATION.md` §11.
- Revisión independente: apta para peche, sen BLOCKER nin MAJOR. Os achados m2, m3 e m5 documentáronse en
  `I-1_C4_CLASSIFICATION.md` (§6 e §10); m4 (tests automáticos dos casos negativos do xerador) é opcional e non se
  aplicou.
- Sen ningunha conexión real a IBM i.

## C5a (`25818e2`)

- Contratos de excepcións do provedor en C2 e o seu uso en C3 (`I-1_C2_APPLICATION_CONTRACTS.md` §11 e
  `I-1_C3_REPLAY_PROVIDER.md`): commit `25818e2` (pai `fc541d9`), 12 ficheiros.
- Validación segundo os informes gardados: dúas `./mvnw -B clean verify` consecutivas con JDK 21.0.12.1 e
  `failIfNoTests`: domain 116, application 132, replay 96 (1 omitido), persistence 84, arch-tests 51.

## C5b (`576c001`): completada e comprometida en Git

- Commit `576c00131f7be1d9556e040afd5e9bbd109fe090`, "I-1 Etapa C5b completada — modelo de dominio I1-B3" (pai: C5a,
  `25818e2`); 25 ficheiros (dominio, tests, persistencia, `I-1_C5B.md` e 6 golden).
- Modelo de dominio I1-B3 implementado:
  - entrega declarada dos pasos (`DeliveryReport`, `attemptedText`);
  - interrupción da execución (`RunInterruption`), como moito unha, con execución ABORTED;
  - PD-12 estendida e resolución determinista de supostos (`C5-ASSUMPTIONS-V1`, DB-4).

  Detalle en `I-1_C5B.md`.
- Compatibilidade I1-B2 preservada: construtores antigos, forma canónica e os seis golden de `tests/golden/stage-b/`
  sen cambios.
- Garda de persistencia (I-PERS-MODEL): un I1-B3 non se pode gardar baixo V003. Rexéitase con `MODEL` antes de abrir a
  transacción, e o trigger de V003 é a segunda barreira. Non se modificaron migracións, `MigrationRunner`, `load()`
  nin `IntegrityChecker`.
- Golden e canonicalización I1-B3 incorporados en `tests/golden/stage-c5b/`, comprobados con Java e cun contrato de
  serialización independente en Node.
- Validación (evidencia histórica dos informes gardados; non se reproduciu nesta actualización):
  - dúas `./mvnw -B clean verify` consecutivas e satisfactorias con JDK 21.0.12.1 e `failIfNoTests`: domain 166,
    application 132, replay 96 (1 omitido), persistence 91, arch-tests 51;
  - a única omisión é o test de ligazóns simbólicas de C3 (privilexios de Windows);
  - `node scripts/generate-replay-c4.js --check`: `CHECK OK 17 ficheiros`.
- Auditoría final e corrección documental completadas. Sen BLOCKER, MAJOR nin MINOR pendentes; quedan só NIT non
  bloqueantes e as limitacións aceptadas (abaixo).
- Sen ningunha conexión real a IBM i.

## Punto de partida tras C5b (`576c001`)

- Rama `stage-b-closed`: `b2595af` (B) → `2828def` (C1) → `f04a048` (C2) → `1ee2cca` (C3) → `e76fbfd` (punto de
  control documental tras C3) → `fc541d9` (C4) → `25818e2` (C5a) → `576c001` (C5b). `main` segue en `8370bad`.
- Reactor: `ibmi-domain`, `ibmi-application`, `ibmi-replay`, `ibmi-persistence-sqlite`, `ibmi-arch-tests`.
- Última validación: a de C5b (anterior). A de C4 está na sección de peche de C4, e a de C3 (R1 e R2: domain 116,
  application 88, replay 90, persistence 84, arch-tests 49) en `I-1_C3_REPLAY_PROVIDER.md` §13.
- Dependencias de produción permitidas: `ibmi.intelligence:*` e `org.xerial:sqlite-jdbc` en todo o reactor; ademais,
  `com.fasterxml.jackson.core:jackson-core:2.21.8` **só** en `ibmi-replay` (C3-D1, sen Databind). Nin C4 nin C5a nin
  C5b engadiron ningunha.
- **Etapas seguintes, ningunha iniciada nin aprobada.** Cada unha debe comezar cunha proposta delimitada, revisada e
  autorizada antes de calquera implementación:
  - **C5c:** persistencia completa de I1-B3 (V004, gardado, carga e `IntegrityChecker`). Pendente de autorización;
  - **C5d:** planificador e orquestrador, incluídas PS-1 e PS-2. Pendente de autorización; **D6** (quen constrúe o
    paso dunha abstención T1) segue aberta;
  - **C5e:** integración co provedor de reprodución. Pendente de autorización.
- Pendentes que recibe C5 (C5c–C5e):
  - Integración das abstencións (`NotRepresentable`) no snapshot, incluídas as colisións de identificadores dos seus
    diagnósticos (ordinal nulo), preservando a trazabilidade co paso de orixe (`I-1_C4_CLASSIFICATION.md` §6 e §10,
    m2). C5b fixou a representación de cada resultado de C4 (`I-1_C5B.md` §4.2 e §4.3); falta aplicala (C5d).
  - Tensión entre `DeliveryState.NOT_SENT` (e UNDETERMINED) e o `StepExecution.Executed.sentText` obrigatorio:
    resolta no dominio por C5b (`DeliveryReport`, `attemptedText`). Falta construír o paso dunha abstención T1, que é
    a decisión D6 de C5d.
  - Coherencia da cobertura e do agregado das bibliotecas non listables (IASP e ASP indeterminado), sen converter a
    falta de listaxe en ausencia de obxectos; C4 non comproba que o plan respecte a listabilidade
    (`I-1_C4_CLASSIFICATION.md` §4).
  - Orixe das capacidades reais do provedor e do sistema (D-C4-6).
  - Tratamento das excepcións do provedor, incluída `RecordingNotFound` (C3-D2): o gateway (C5a) e a representación
    no snapshot (C5b) están feitos; falta o tratamento no orquestrador (C5d).
  - Incorporación ao snapshot dos supostos, dos diagnósticos (incluído o `LocalFailureReport` como TOOL) e das
    observacións que produce C4.
  - Persistencia da versión da allowlist (C2-D13) e, se se decide, da gravación ou da pegada do conxunto (C3 §12).
  - Comprobación de que `profile.providerId` está en `run.providers` (C2 §7).
  - Patrón de fixtures históricos que non se debe repetir para fallos de transporte (C2 §6).
  - F-6 (normalización rexistrada) adiada ata que exista unha normalización real e se propoña o cambio de modelo.
  - Observacións non bloqueantes sen aplicar: C3-R04…R08 e R10 (revisión de C3) e m4 (revisión de C4).

**Incidencias e limitacións abertas:**
- INC-B-01: non resolta, aberta e non bloqueante. Sen causa atribuída; consérvanse os rexistros completos das execucións.
  Hai tres síntomas do mesmo tipo no directorio de OneDrive co IDE activo: B (recursos non atopados), C2 (clase non
  atopada; `I-1_C2_APPLICATION_CONTRACTS.md` §9.1) e C3 (ningún test executado; `I-1_C3_REPLAY_PROVIDER.md` §13.1).
  Desde C3, `failIfNoTests` fai que o último tipo falle en vez de pasar en silencio; non resolve a causa. Non se
  repetiu nas execucións de C4.
- E15: limitación coñecida; a detección xa está implementada (C1-B).
- Decisións de C1: C1-D1 e C1-D3 aprobadas; C1-D2, C1-D4 e C1-D5 resoltas nas correccións finais de C1 (`I-1_C1_ARCHITECTURE_GUARDS.md` §4). Jackson: só `jackson-core` 2.21.8 en `ibmi-replay` (C3-D1); Databind e o resto de módulos de Jackson non están autorizados.
- Distribución de Maven descargada en `~/.m2/wrapper/dists/apache-maven-3.9.9/8e74…` por unha versión intermedia do test do wrapper: consérvase; borrala ou non é decisión da usuaria (`I-1_C1_ARCHITECTURE_GUARDS.md` §1).
- QC-1 (debilidade de `StoredImmutabilityTest` na inserción en `step_object_type`): **resolta técnica e documentalmente**, despois do peche da Etapa B e sen alteralo. O test `stepObjectTypeRowsAreProtectedByTheImmutabilityTrigger` comproba que o rexeitamento o produce o trigger de inmutabilidade (B5.4), non G-4 nin G-1. Verificación local con datos sintéticos; non é validación en IBM i. Detalle en §9 das decisións.
- Limitacións de C3: o confinamento de rutas non é unha fronteira de seguridade; ligazóns simbólicas sen test neste Windows (as junctions si); `PATH_NOT_REGULAR` e `PATH_IO` sen test automatizado (`I-1_C3_REPLAY_PROVIDER.md` §10–§11).
- Limitacións de C4: todo é sintético (`00000`, `01…`, `01548`, `SYN-AUTH-01` e `SYN-UNAV-01` son convencións con
  suposto); a trazabilidade do perfil é por perfil, non por grupo de PTF; a garda de determinismo usa unha lista
  pechada (`I-1_C4_CLASSIFICATION.md` §10).
- Limitacións aceptadas de C5b (`I-1_C5B.md` §11):
  - o dominio segue permitindo interrupcións UNREPRESENTABLE_RESPONSE con NOT_SENT ou UNDETERMINED; C5d deberá
    impedir que o fluxo C4–C5d as produza (obriga do contrato de integración, non invariante do dominio);
  - cobertura: só a listaxe de obxectos dun fillo esperado do agregado deixa rastro (SCOPE_FAILED ou SCOPE_PARTIAL
    con nota). As demais interrupcións non cambian a cobertura nin crean rexistros ficticios, e a consulta queda en
    UNKNOWN (§4.2 e §8);
  - DB-4 (bytes sintéticos sen suposto citable non conservados), DB-5 (o conflito interno de C4 non se identifica) e
    o validador non recalcula `C5-ASSUMPTIONS-V1`.
- Artefactos locais de `~/.m2`: un `install` durante o desenvolvemento de C5b deixou en
  `~/.m2/repository/ibmi/intelligence/ibmi-domain/0.1.0-SNAPSHOT/` uns jar (principal e de tests) que non
  corresponden a ningún commit. `clean verify` desde a raíz non os usa. Para builds futuros: compilar sempre desde a
  raíz do reactor ou con `-pl <módulo> -am`; non usar `install` sen autorización.

Detalle: `docs/decisions/I-1_IMPLEMENTATION_DECISIONS.md` (§5.1, §7 e §9). O documento de decisións **non** se actualizou
con C1–C5b (non estaba autorizado); os datos novos de INC-B-01 e as decisións de cada etapa están nos documentos de
implementación correspondentes.
