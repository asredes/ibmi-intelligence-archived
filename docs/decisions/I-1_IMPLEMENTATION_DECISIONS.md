# Decisións de implementación de I-1 (pista L)

| Campo | Valor |
|---|---|
| Ámbito | Incremento I-1, pista local L (ARCHITECTURE_PHASE_A_B v0.3, B4.12 e B9.1) |
| Estado | Documento vivo. **Etapa B pechada** (2026-11-27, aprobación da usuaria; inclúe a corrección B′). Etapas C–E pendentes |
| Non modifica | `docs/research/`, `docs/architecture/`, `docs/testing/F1-01/`, `docs/specification/`, `docs/decisions/DECISIONS_AND_OPEN_QUESTIONS.md` |
| Etiquetas | **Aprobada** (pola usuaria), **Proposta** (pendente de aprobación), **Pendente** (sen decidir), **Rexeitada** |

Este documento rexistra as decisións de implementación. Non substitúe nin contradí a arquitectura v0.3, GOLD-FULL v0.1.3 nin a Investigación 6.8.1.

## 0. Procedencia documental (C-1)

- **Pendente.** Non está confirmada a autenticidade de `GOLD-FULL_v0.1.3.md` nin de `Investigacion_6.8.1_rev_MBR-LAB-01_Fase1.md`. Existen no repositorio e o seu contido parece completo, pero iso non se considera confirmación.
- `docs/IMPORT_STATUS.md` **non se modificou** e seguirá así ata verificar a procedencia.
- Consecuencia para o código: as referencias a GOLD-FULL e a Inv. 6.8.1 nos comentarios son trazabilidade cara a eses ficheiros tal como están. Se a procedencia non se confirma, hai que revisalas.

## 1. Decisións da arquitectura v0.3 aprobadas para I-1

| # | Decisión v0.3 | Estado | Alcance aplicado |
|---|---|---|---|
| 1 | B5 + B5.10 como base do modelo, como extensión de GOLD-FULL e Inv. 6.8.1 | **Aprobada** | Entidades de I-1 (ver §3) |
| 2 | Pista L: desenvolvemento local sen conexión real | **Aprobada** | Todo I-1 |
| 3 | Incrementos I-1..I-6 | **Aprobada** | Só I-1 |
| 4 | Seguridade en tres capas e autorización por método | **Aprobada, só o necesario para I-1** | O modo vai no perfil; regra de bibliotecas permitidas |
| 5 | Regras de identidade de A1.2.2 | **Aprobada, só o necesario para I-1** | Garda de identidade con identidades sintéticas |

## 2. Decisións D-3..D-12

| # | Decisión | Estado | Implementación |
|---|---|---|---|
| D-3 | Distinguir pasos non iniciados e executados | **Aprobada** | `StepExecution.NotAttempted` / `StepExecution.Executed`. Un paso executado ten canle, texto enviado, resultado clasificado, inicio, duración e RawArtifact; un non iniciado non ten ningún deses datos. Tamén se comproba en SQLite (CHECK de `extraction_step`, test `SchemaInvariantsTest`, que chega á restrición). Cobertura: `POLICY` → `SCOPE_UNAVAILABLE_BY_POLICY`; outros motivos → `SCOPE_NOT_ATTEMPTED`; executado → segundo o resultado (`CoverageRecord.fromStep`) |
| D-4 | `content_hash` e `manifest_hash`; CANON-V1 | **Aprobada con condicións** | Ver §4. CANON-V1 e MANIFEST-V1 son **propostas novas**, non regras validadas pola investigación. Os valores esperados calculáronse fóra do código Java (FIPS 180-2, `sha256sum` e unha implementación independente en Node). Na Etapa B′, a comprobación con Node intégrase na suite (`NodeIndependentCanonTest`) |
| D-5 | Orixe SYNTHETIC/REAL inmutable; bases de datos separadas; non mesturar | **Aprobada** | `DataOrigin` na execución; `database_info.data_origin` fíxase ao crear a BD; `SqliteDatabase.open` rexeita outra orixe; o repositorio e un trigger rexeitan snapshots doutra orixe; `create` non reutiliza un ficheiro existente. Etapa B′: protección contra `INSERT OR REPLACE` (G-2) |
| D-6 | H-SOURCE-BYTES adiado a I-5 | **Aprobada** | Non implementado. Non hai código de captura de fontes |
| D-7 | Maven multi-módulo, wrapper, Java 21, SQLite, Jackson, JUnit 5, HTTP do JDK; sen Spring Boot | **Aprobada** | Maven 3.9.9 (wrapper `only-script`), Java 21 (enforcer `[21,22)`), sqlite-jdbc 3.47.1.0, JUnit 5.11.3. Jackson e o servidor HTTP do JDK entrarán nas etapas C e D |
| D-8 | Diagnóstico mínimo, sen catálogo de códigos | **Aprobada** | `Diagnostic` (gravidade, `CodeKind` + código literal, mensaxe literal, paso, evidencia, regra) |
| D-9 | Validador de nomes conservador e provisional | **Aprobada con condicións** | Etapa B′: `IbmiNameRule` (`NAME-RULE-PROVISIONAL-1`), usado só nas consultas de ausencia (PD-10). **Non é documentación IBM**: é unha regra inferida e máis estrita que a real; un nome que non a cumpra nunca produce ABSENT. A allowlist de operacións segue pendente (Etapa C) |
| D-10 | Tests en cada módulo; fixtures en `tests/fixtures/synthetic/`; golden en `tests/golden/` | **Aprobada** | Tests en `src/test/java`; golden de dominio en `tests/golden/stage-b/` |
| D-11 | RawArtifact como BLOB en SQLite | **Aprobada** | `raw_artifact.bytes`, con `CHECK (length(bytes) = size)` |
| D-12 | Paquete `ibmi.intelligence` | **Aprobada** | groupId `ibmi.intelligence` |

## 3. Entidades implementadas e orixe

| Entidade (Java) | Orixe | Observacións |
|---|---|---|
| `SystemId` | B5.1 | Formato `[A-Z0-9][A-Z0-9-]{0,63}`: **convención nosa** (PD-11) |
| `ObservedSystemIdentity`, `ObservedIdentifier`, `IdentifierType` | B5.1, A1.2.1 | Valores literais con canle e fonte. Etapa B′: supostos PV- (PD-12) |
| `ExpectedIdentity`, `ExpectedIdentifier`, `IdentifierRole` | A1.2.2, regra 3 | Polo menos un identificador obrigatorio |
| `IdentityGuard`, `IdentityCheckResult`, `IdentityCheckStatus`, `IdentityFinding` | A1.2.2 | Regras 1, 2, 3, 5 e 6; regra 4 en `checkSeparation`. Etapa B′: estado `UNCONFIRMED` (G-3) |
| `ConnectionProfile`, `ProfileMode`, `PolicyRule` | B2.1, B2.2 | Subconxunto sen credenciais nin transportes |
| `SystemProfile`, `PtfGroupObservation` | B5.1 | Valores literais; nulo = non observado |
| `Capability`, `CapabilityState` | B5.1 | Etapa B′: sen regra de política (PD-9 rexeitada); supostos PV- (PD-12) |
| `ExtractionRun`, `ExtractionStep`, `StepExecution`, `StepWarning`, `ProviderDescriptor` | B5.4, B3.5, D-3 | Etapa B′: tipos pedidos (G-4) e coherencia SQLSTATE/aviso (E9) |
| `Snapshot`, `SnapshotData`, `SnapshotBuilder`, `RawArtifact`, `Assumption` | B5.4, B4.12 | |
| `Evidence`, `EvidenceKind`, `Preservation`, `EvidenceLocator`, `ProducedBy` | B5.5, B5.10.4 | Só os tipos de I-1. Etapa B′: declarante e data nas declaracións (PD-7) |
| `CoverageRecord`, `CoverageState` (`SCOPE_*`), `CoverageScope`, `ScopeKind`, `ObjectTypeSelection` | B5.7, B5.10.3, B4.10 | Ámbitos SYSTEM e LIBRARY. Etapa B′: tipos cubertos (G-4) e agregado verificado (PD-3) |
| `ObjectKey`, `ObjectIncarnation`, `ObjectObservation`, `ObservedValue` | B5.2, B5.10.1 | Unha biblioteca é un `ObjectKey` de tipo `*LIB` en `QSYS`. Etapa B′: namespace sempre explícito (PD-8) e columna da data de creación (INV-OI-4) |
| `Diagnostic`, `DiagnosticSeverity`, `CodeKind` | D-8 | |
| `InventoryQuery`, `InventoryAnswer`, `AbsenceAnswer`, `IbmiNameRule` | INV-COV-5, GOLD-FULL 3.4, G-4, PD-10 | |

**Non implementado (incrementos posteriores):** `UnitId`, `UnitVersionId`, `SourceCapture`, `MemberObservation`, `CaptureMethodValidation`, `SourceObjectCorrespondence`, `Dependency`, `AnalysisRun`, `FactProduction`, `MemberReadProvider` e `CompiledReferenceProvider`.

### 3.1 Invariantes, onde se comproban e diferenzas Java/SQLite

| Invariante | Java | SQLite (V001 + V003) | Tests |
|---|---|---|---|
| INV-OI-1..3 | `ObjectIncarnation`, `ObjectObservation` | — (non aplica a filas soltas) | `ObjectIncarnationTest` |
| INV-OI-4 | `ObjectObservation`: KNOWN ⇔ columna de data PRESENT co mesmo valor; UNKNOWN non ignora unha data presente | CHECK KNOWN ⇔ `created_raw`; triggers: KNOWN require `creation_attribute`; o atributo da data debe corresponder ao estado | `ObjectIncarnationTest`, `SchemaInvariantsTest`, `IntegrityTamperTest` |
| INV-OI-5 | Unha observación leva a súa encarnación e a súa execución | — | `SnapshotInvariantsTest` (B4.2) |
| INV-OI-6 | **Non aplicable en I-1** | — | — |
| INV-COV-1 | Derivación automática e recálculo (inclúe os tipos) | Índice único parcial `ux_coverage_record_step` e trigger contra REPLACE | `SnapshotInvariantsTest`, `SchemaInvariantsTest` |
| INV-COV-2 | Agregado con fillos derivados da enumeración e do ámbito; enumeración LIBRARY_INVENTORY | Índice único parcial `ux_coverage_record_aggregate` | `CoverageDerivationTest`, `SnapshotInvariantsTest` |
| INV-COV-3 | COMPLETED sen avisos; calquera aviso → PARTIAL; E9 | Trigger: sen avisos en pasos COMPLETED; E9 | `CoverageDerivationTest`, `SchemaInvariantsTest` |
| INV-COV-4 | POLICY só se o perfil exclúe a biblioteca; E10 | Triggers `policy_real` e `library_allowed` | `SnapshotInvariantsTest`, `SchemaInvariantsTest` |
| INV-COV-5 | `InventoryQuery`: nomes validados, tipos cubertos, todos os rexistros completos | — (as consultas de ausencia fanse no dominio) | `InventoryQueryTest`, `PersistenceRoundTripTest` |
| INV-COV-6 | **Non aplicable en I-1** | — | — |
| INV-EV-1 | `Evidence` e validador | CHECK DECLARED ⇔ sen artefacto; trigger: DECLARED só para HUMAN_DECLARATION | `EvidenceInvariantsTest`, `SchemaInvariantsTest` |
| INV-EV-2 | Inmutabilidade; preservación no identificador; derivada ≤ orixe | Triggers de inmutabilidade | `EvidenceInvariantsTest`, `SnapshotInvariantsTest` |
| INV-EV-3, INV-EV-4 | **Non aplicables en I-1** | — | — |
| INV-EV-5 | Validador | — | `SnapshotInvariantsTest` |
| INV-EV-6 | DERIVED con orixes e regra; localizador nun paso executado; trazabilidade ata a fila | Trigger `evidence_locator` (paso executado co mesmo artefacto); FK `evidence_source` | `EvidenceInvariantsTest`, `SnapshotInvariantsTest`, `SchemaInvariantsTest` |
| D-3 | `StepExecution` | CHECK de `extraction_step` | `CoverageDerivationTest`, `SchemaInvariantsTest` |
| G-4 | Paso e cobertura con tipos; observación só de tipos pedidos | Triggers `extraction_step_types`, `coverage_record_types`, listas só con LIST | `CoverageDerivationTest`, `SnapshotInvariantsTest`, `InventoryQueryTest`, `SchemaInvariantsTest` |
| PD-7 | Declarante e data obrigatorios nas declaracións | Trigger `evidence_declaration` | `EvidenceInvariantsTest`, `SchemaInvariantsTest` |
| PD-9 | Capacidade nunca UNAVAILABLE_BY_POLICY | Trigger `capability_no_policy` | `IdentityGuardTest`, `SchemaInvariantsTest` |
| B4.12 / PD-12 | Supostos declarados; obrigatorios en pasos executados, capacidades e identificadores sintéticos | Prefixo `PV-` sensible a maiúsculas (GLOB) | `SnapshotInvariantsTest`, `SchemaInvariantsTest` |
| B5.4 / G-1 | Construtor pechado, coleccións inmutables, hashes recalculados | Triggers de inmutabilidade e contra REPLACE | `SnapshotImmutabilityAndHashTest`, `StoredImmutabilityTest`, `ReplaceProtectionTest` |
| D-5 / G-2 | Orixe na execución; repositorio | Orixe única en `database_info`, protexida contra REPLACE | `DataOriginSeparationTest`, `ReplaceProtectionTest` |
| B2.2, regras 2–5 | Validador (G-3: UNCONFIRMED e MISMATCH bloquean) | — | `SnapshotInvariantsTest` |

**Diferenzas Java/SQLite que quedan, con xustificación:**
- As invariantes que dependen de varias filas inseridas despois (por exemplo, que un paso COMPLETED_WITH_WARNINGS teña avisos, que o agregado coincida co recalculado, que a encarnación coñecida teña a súa fila de atributo) compróbaas Java na carga. SQLite non pode comprobalas no momento da inserción sen triggers diferidos, que non existen.
- `coverage_record.step_ordinal` é o paso do rexistro (STEP) ou o paso de enumeración (AGGREGATE). É o mesmo significado que en `CoverageRecord.stepOrdinal`, documentado en ambos.
- As restricións novas de V003 son triggers de inserción, non CHECK, para non invalidar as filas existentes do modelo I1-B1. Como as filas existentes están FINALIZED e non admiten cambios, as regras novas aplícanse a todas as filas que se poden escribir.

## 4. Hashes e formas canónicas (D-4)

**Regras propostas (Proposta nova, non validada pola investigación):**

| Regra | Entrada do hash | Uso |
|---|---|---|
| Hash de RawArtifact | SHA-256 dos bytes íntegros | Integridade da evidencia (análogo a H-HEXDUMP de Inv. 6.8.1 §26.5; **non** é identidade do fonte) |
| `CANON-V1` (content_hash) | `"CANON-V1"` + X'0A' + JSON CANON-V1 do contido | Igualdade de contido entre execucións |
| `MANIFEST-V1` (manifest_hash) | `"MANIFEST-V1"` + X'0A' + JSON CANON-V1 do manifesto | Identidade dunha execución concreta |
| `EVIDENCE-ID-V1`, `DIAGNOSTIC-ID-V1`, `INCARNATION-ID-V1` | Etiqueta + X'0A' + JSON CANON-V1 do contido da entidade | Identificadores deterministas, derivados do contido |

- **Etiqueta da regra antes da entrada:** é a práctica de Inv. 6.8.1 §26.5.1 para H-SOURCE-BYTES. Aplícase aquí por analoxía, como decisión nosa.
- **JSON CANON-V1:** claves ASCII ordenadas e sen espazos; só enteiros; escapes definidos en `CanonicalJson`; rexéitanse os substitutos UTF-16 desemparellados; UTF-8. **O algoritmo non cambiou na Etapa B′.**
- **Modelo de contido (Etapa B′).** O contido canonicalizado leva `contentModel`. `I1-B1` é o da Etapa B. `I1-B2` é o da Etapa B′, que engade tipos pedidos e cubertos, declarante e data, supostos en capacidades e identificadores, e columna da data de creación, e retira a regra de política das capacidades. Os hashes de modelos distintos non se comparan entre si. Un snapshot I1-B1 consérvase intacto, pero non se recarga como verificado: dá un erro `MODEL` explícito.
- **Campos volátiles do contido:** snapshotId, runId e todos os instantes e duracións substitúense por `<volatile>`, como na representación de comparación de Inv. 6.8.1 §7.2.1. Os valores orixinais van no manifesto.
- **Versión da ferramenta e provedores fóra do content_hash: decisión de deseño aprobada para I-1 (Etapa B′).** Non son datos non deterministas: son metadatos do ambiente, separados como en §7.2.1. Van no manifesto e, por tanto, no manifest_hash. Consecuencia: dúas execucións co mesmo contido e distinta versión da ferramenta teñen o mesmo content_hash.
- **Igualdade de contido non é identidade de execución:** dúas execucións equivalentes teñen o mesmo content_hash e distinto manifest_hash (`ReproducibilityTest`, `PersistenceRoundTripTest`).
- **Validación independente.** `scripts/canon-v1-independent.js` (Node) recanonicaliza o contido e o manifesto producidos por Java, calcula os hashes e recalcula os identificadores de evidencias, diagnósticos e encarnacións. `NodeIndependentCanonTest` executao en cada execución da suite sobre tres fixtures. Comparte coa implementación Java a especificación, non o código. Un erro de especificación, como omitir un campo, non o detectarían ningunha das dúas.
- **Golden** (`tests/golden/stage-b/`): contido e manifesto dos fixtures estándar, ampliado (UNAVAILABLE, paso fallido, sen perfil do sistema, listaxe só de \*PGM, COLUMN_ABSENT, TRANSCRIBED, UNAUTHORIZED, PRIOR_FAILURE, CAPABILITY_UNAVAILABLE, agregado parcial) e de identidade non confirmada (RUN_ABORTED). Os golden da Etapa B rexeneráronse intencionadamente polo cambio de modelo.

## 5. Decisións menores PD-1..PD-12

### 5.1 Resolución (Etapa B′)

| # | Resolución da usuaria | Implementación na Etapa B′ | Tests |
|---|---|---|---|
| PD-1 | **Modificada.** Se ningún identificador obrigatorio está confirmado, detense a extracción. Non se confunde identidade non confirmada con debilitada | Estados MATCH (confirmada), WEAKENED (debilitada con polo menos un obrigatorio confirmado), UNCONFIRMED (ningún obrigatorio confirmado; bloquea) e MISMATCH (incompatible; bloquea). Unha discrepancia informativa rexístrase sen deter (parte aprobada da proposta) | `IdentityGuardTest` (E6, E6c), `SnapshotInvariantsTest` (E6b), `PersistenceRoundTripTest` |
| PD-2 | **Aprobada** | Sen cambios; test engadido para ID-SYS ausente | `IdentityGuardTest.pd2MissingIdSysInEitherProfileRequiresHumanDecision` |
| PD-3 | **Modificada.** Fillos esperados verificados a partir da enumeración e do ámbito; enumeración de LIBRARY_INVENTORY | `SnapshotBuilder.aggregateObjectInventory(paso)`: quen chama xa non pasa os fillos. O validador derívaos (bibliotecas observadas pola enumeración ∩ bibliotecas permitidas) e compáraos. Un fillo completo só para algúns tipos cóntase como PARTIAL | `CoverageDerivationTest`, `SnapshotInvariantsTest` (E8a, E8b) |
| PD-4 | **Aprobada** a regra conservadora, coa comprobación de SQLSTATE clase 01 (E9) | Sen cambios na regra; E9 en `StepExecution.Executed` e en SQLite | `CoverageDerivationTest`, `SchemaInvariantsTest` |
| PD-5 | **Aprobada para I-1.** Semántica avanzada de reintentos adiada | Sen cambios; test engadido (E13) | `InventoryQueryTest.e13RetryAfterFailureStaysUnknown` |
| PD-6 | **Aprobada provisionalmente** | Sen cambios | `ObjectIncarnationTest` |
| PD-7 | **Modificada.** As HUMAN_DECLARATION conservan declarante e data | `Evidence.declaredBy`, `Evidence.declaredAt`, parte do contido e do identificador | `EvidenceInvariantsTest` (E11), `SchemaInvariantsTest` |
| PD-8 | **Aprobada provisionalmente.** As bibliotecas en IASP deben quedar como UNSUPPORTED, non atribuídas en silencio a \*SYSBAS. **Traslado á Etapa C aprobado** (peche da Etapa B) | Etapa B′: eliminado o valor por defecto; `ObjectKey.library(sistema, namespace, nome)` require o namespace. **Requisitos para a Etapa C (pendentes):** (1) probar a obtención do ASP; (2) probar a clasificación UNSUPPORTED das bibliotecas en IASP; (3) se non se pode determinar o ASP, **non se asume \*SYSBAS** | `ObjectIncarnationTest.libraryIsAnObjectOfTypeLibInQsysWithExplicitNamespace` (só a parte da Etapa B′) |
| PD-9 | **Rexeitada** a política baseada só no prefixo `profile:` | En I-1 non existe ningunha política formal de capacidades: `UNAVAILABLE_BY_POLICY` non é asignable a unha capacidade (Java e SQLite). Retirado o campo `policyRule` de `Capability` | `IdentityGuardTest.pd9…`, `SchemaInvariantsTest.pd9…` |
| PD-10 | **Modificada.** Validar os nomes antes de responder ABSENT | `IbmiNameRule` (provisional, D-9): un nome, biblioteca ou tipo que non a cumpra dá UNKNOWN `NAME_NOT_VALIDATED`, nunca ABSENT; unha coincidencia literal segue dando PRESENT | `InventoryQueryTest` (E12) |
| PD-11 | **Aprobada** | Sen cambios | `IdentityGuardTest.systemIdIsLogicalAndValidated` |
| PD-12 | **Aprobada, ampliada** ás capacidades e á identidade | `Capability.assumptionIds` e `ObservedIdentifier.assumptionIds`; obrigatorios en snapshots sintéticos | `SnapshotInvariantsTest.pd12…` |
| E9 | **Aprobada.** Un SQLSTATE de clase 01 corresponde a un aviso rexistrado | `StepExecution.Executed` rexeita SQLSTATE `01…` sen avisos; SQLite rexeita SQLSTATE `01…` con COMPLETED. A clasificación da clase 01 como aviso segue a convención estándar de SQLSTATE; **pendente de cita primaria IBM** | `CoverageDerivationTest`, `SchemaInvariantsTest` |
| E10 | **Aprobada.** Unha biblioteca non permitida non pode recibir PRIOR_FAILURE | Validador e trigger: unha biblioteca non permitida só pode quedar sen intentar por POLICY | `SnapshotInvariantsTest`, `SchemaInvariantsTest` |

### 5.2 Historial: propostas orixinais da Etapa B (conservadas sen cambios)

| # | Proposta orixinal | Motivo | Alternativa |
|---|---|---|---|
| PD-1 | Garda de identidade: un identificador **informativo** distinto do esperado rexístrase (`INFORMATIVE_VALUE_DIFFERS`) sen deter. Un identificador requirido que non aparece na observación trátase como debilitado (`REQUIRED_IDENTIFIER_NOT_OBSERVED`), igual que UNAVAILABLE | A1.2.2 só ordena deter por cambios de identificadores obrigatorios (regra 6) | Deter tamén por discrepancias informativas |
| PD-2 | Regra 4 (separación de perfís): se ID-SYS coincide ou falta nalgún perfil, **sempre** se require decisión humana, aínda que outro discriminador difira | Interpretación conservadora de "deben diferir polo menos en ID-SYS" | Aceptar outro discriminador distinto |
| PD-3 | Agregación de cobertura (INV-COV-2): un fillo esperado sen rexistro cóntase como `SCOPE_NOT_ATTEMPTED`; se todos os estados considerados coinciden, o pai toma ese estado; noutro caso, `SCOPE_PARTIAL` | B5.10.3 só fixa cando o pai pode ser COMPLETE | Outro estado para combinacións mixtas |
| PD-4 | **Calquera** aviso, non só os de autorización, fai a cobertura `SCOPE_PARTIAL` | Non existe ningunha regra versionada que permita ignorar un aviso (INV-COV-3) | Regra versionada de avisos ignorables (futura) |
| PD-5 | Se hai varios rexistros STEP para o mesmo ámbito e capacidade (por exemplo, un reintento), só se responde ABSENT se **todos** son COMPLETE | Conservador | Usar o último intento |
| PD-6 | As datas de creación das encarnacións compáranse como **texto literal** entregado pola canle | Non hai regra de normalización temporal en I-1 | Normalización temporal versionada (futura) |
| PD-7 | Identificadores derivados do contido (`ev:`, `dg:`, `inc:`) | Reproducibilidade da forma canónica | Identificadores aleatorios renumerados na comparación |
| PD-8 | `ObjectKey.namespace = "*SYSBAS"` para todos os obxectos de I-1 | B4.1 deixa as IASP fóra do primeiro inventario | — |
| PD-9 | `Capability` en `UNAVAILABLE_BY_POLICY` require unha regra con prefixo `profile:`. Non hai ningunha regra de capacidade concreta en I-1 | Paralelo a INV-COV-4 | Catálogo de regras de política por capacidade |
| PD-10 | Os nomes de obxecto e biblioteca compáranse **literalmente** (sen normalizar maiúsculas) nas consultas | Non converter unha diferenza de escritura nunha ausencia falsa sen regra documentada | Normalización documentada (D-9) |
| PD-11 | Formato de `SystemId`: `[A-Z0-9][A-Z0-9-]{0,63}` | Convención nosa para identificadores lóxicos | — |
| PD-12 | Nun snapshot SYNTHETIC, todo paso **executado** debe citar polo menos un suposto `PV-` | B4.12: que un test verde non se lea como validación | — |

## 6. Persistencia: migracións e protección de SQLite (Etapa B′)

| Migración | Contido | Estado |
|---|---|---|
| V001 | Esquema relacional | Sen cambios desde a Etapa B (checksum verificado contra a base de datos da Etapa B) |
| V002 | Triggers de inmutabilidade e orixe | Sen cambios desde a Etapa B; os seus triggers substitúeos V003 |
| V003 `b_prime_hardening` | Reconstrución de `snapshot` (estado UNCONFIRMED e `content_model`, cos datos copiados), columnas e táboas novas, índices únicos de cobertura, conxunto completo de triggers (inmutabilidade, contra REPLACE e invariantes) | Nova. Xerada por `scripts/generate-v003-hardening.js` |

- **G-1/G-2.** A eliminación que fai `REPLACE` non dispara os triggers de DELETE se `recursive_triggers` está desactivado (valor por defecto). Por iso a protección non depende diso: cada clave primaria e única ten un trigger `BEFORE INSERT` que aborta se a fila xa existe, antes de que SQLite resolva o conflito. Probado coa conexión da aplicación e cunha conexión JDBC normal, con claves foráneas activadas e desactivadas.
- **Reconstrución de táboas.** As migracións marcadas `-- @foreign-keys-off` execútanse coas claves foráneas desactivadas, seguindo o procedemento documentado de SQLite. `PRAGMA foreign_key_check` é obrigatorio antes do commit e, se falla, faise rollback. O estado das claves foráneas restáurase ao rematar.
- **Bases de datos existentes.** Non se borran nin se reconstrúen automaticamente. V003 aplícase ao abrilas e consérvanse todas as filas e bytes (`LegacyUpgradeTest`, cunha base de datos sintética creada co código da Etapa B).
- **Límites da garantía.** As proteccións impiden modificacións por SQL ordinario. **Non protexen** fronte a quen modifique deliberadamente o esquema (`DROP TRIGGER`, `PRAGMA writable_schema`) nin fronte a quen edite o ficheiro directamente. Nese caso, a verificación de integridade detecta o cambio polos hashes e as invariantes (`IntegrityTamperTest`), pero non o impide.

## 7. Incidencias abertas

- **INC-B-01: non resolta, aberta e non bloqueante** (resolución do peche da Etapa B). Non se lle atribúe ningunha causa sen evidencia. Consérvanse os rexistros completos de todas as execucións seguintes da suite. Na primeira execución completa da Etapa B, todos os tests de persistencia fallaron con "migración non atopada" mentres os recursos existían en `target/classes`.
  - Non se reproduciu en 3 execucións posteriores no mesmo directorio nin en 3 compilacións limpas nunha copia fóra de OneDrive.
  - Os informes de surefire desa execución sobrescribíronse e a saída capturada estaba filtrada, así que non hai información suficiente para identificar a causa.
  - Dato novo (Etapa B′), sen confirmar relación: durante a edición apareceron diagnósticos do servidor de linguaxe Java do IDE (códigos de problema de Eclipse JDT) sobre os ficheiros do proxecto. Iso indica que un proceso do IDE analiza o workspace, pero non demostra que escriba en `target/`.
  - Hipóteses abertas e sen confirmar: sincronización de OneDrive; compilación simultánea do IDE; un problema de tempos.
  - Medida desde a Etapa B′: as execucións da suite gardan o rexistro completo nun ficheiro.
- **E15 (snapshot persistido en WRITING): aceptado como limitación coñecida de I-1** (resolución do peche da Etapa B). Unha fila `snapshot` en WRITING inserida fóra do repositorio non aparece nas listaxes, non se pode borrar e admite filas fillas. O repositorio sempre escribe dentro dunha transacción, polo que non o produce.
  - **Requisito aprobado, pendente de implementación** (aínda non hai código; non se implementa nesta actualización documental): o verificador de integridade debe detectar e informar de todo snapshot persistido en WRITING cun diagnóstico explícito (`INCOMPLETE_SNAPSHOT` ou equivalente).
  - O diagnóstico só indica que o snapshot **non se finalizou**; non afirma que se abandonase.
  - O verificador **non** debe borralos nin reparalos automaticamente, e **non** debe tratalos como snapshots finalizados.
  - Hoxe, `IntegrityChecker.verify` sobre un snapshot en WRITING dá o achado `STATE` ("non está finalizado"), pero só se se pide ese snapshot concreto: non os busca nin os informa por iniciativa propia.

## 8. Limitacións coñecidas

- A verificación é **local con datos sintéticos**. Non valida o comportamento de IBM i (B4.12) nin substitúe a verificación real de I-1 (G-1..G-4 de B9).
- As probas de manipulación da BD borran primeiro os triggers afectados: así simulan unha edición externa do ficheiro. A defensa final é o recálculo de hashes e invariantes.
- `IbmiNameRule` é provisional e inferida (D-9): rexeita nomes válidos pouco habituais (entre comiñas, con punto ou minúsculas). Para eses nomes a resposta é UNKNOWN, nunca ABSENT.
- PD-8: a detección de bibliotecas en IASP e a marca UNSUPPORTED quedan para a Etapa C.
- `NodeIndependentCanonTest` require Node.js no PC. Se non está, o test falla; só se omite explicitamente con `-Dcanon.node.skip=true`.
- E15: os snapshots persistidos en WRITING son unha limitación aceptada; a súa detección no verificador está pendente (§7).

## 9. Peche da Etapa B

| Campo | Valor |
|---|---|
| Data | 2026-11-27 |
| Decisión | **Etapa B pechada** por aprobación da usuaria, tras a auditoría e a corrección B′ |
| Última verificación | `mvnw clean verify` desde cero dúas veces con JDK 21: `ibmi-domain` 116 tests e `ibmi-persistence-sqlite` 78 tests, sen fallos nin omisións. Sen commit |
| Alcance pechado | Dominio e persistencia de I-1 con datos sintéticos. **Non** é unha validación en IBM i nin o peche de I-1 |

**Resolucións do peche:**
1. E15: limitación coñecida; detección no verificador aprobada e pendente (§7).
2. PD-8: validación de IASP trasladada á Etapa C, cos requisitos de §5.1.
3. INC-B-01: aberta e non bloqueante; rexistros completos conservados (§7).

**Comprobacións de calidade permanentes** (aplícanse ás etapas seguintes):
- **QC-1.** Cando un test se modifique despois dun fallo, revísase que segue verificando o comportamento que pretende probar, e non só que pasa.
- **QC-2.** Non se atribúen causas a INC-B-01, nin a ningunha outra incidencia, sen evidencia.

**Resultado da QC-1 sobre os tests modificados tras os catro fallos da Etapa B′** (revisión de lectura, sen cambios de código):

| Test | Cambio | Segue verificando o que pretende? |
|---|---|---|
| `IntegrityTamperTest.alteredObservationAttributeIsDetectedByTheContentHash` | Altera `OBJNAME` en vez de `OBJCREATED` | **Si.** `OBJNAME` non o vixía ningunha invariante, así que só o `content_hash` pode detectar o cambio, que é o que se quere probar. O caso orixinal (`OBJCREATED`) conservouse nun test novo, `alteredCreationDateIsDetectedByInvOi4`, que proba a detección máis forte por INV-OI-4 |
| `ReplaceProtectionTest.replaceOfChildRowsOfAFinalizedSnapshotIsRejected` | Acepta B5.4 ou G-1 | **Si.** O que se quere probar é que o REPLACE se rexeita e que os datos quedan intactos. Os dous triggers rexeitan a sentenza, e `assertIntact` verifica despois a integridade e a igualdade do snapshot |
| `StoredImmutabilityTest.rowsCannotBeAddedToAFinalizedSnapshot` | Acepta B5.4 ou G-4 na inserción en `step_object_type` | **Parcialmente** (na revisión inicial). Para esa táboa o rexeitamento producíao a regra G-4 (o paso 4 pide todos os tipos), non o trigger de inmutabilidade. **Resolto: ver "Resolución da debilidade QC-1" a continuación** |
| `SqlFixtures.assertRejected` (varios textos aceptados) | Un rexeitamento correcto pode citar calquera das regras indicadas | **Si**, sempre que cada test só enumere regras que sexan rexeitamentos correctos para esa sentenza. Os tests que indican un só texto non cambiaron |

**Resolución da debilidade QC-1 (posterior ao peche; resolta técnica e documentalmente).** É unha corrección acoutada dun test, autorizada pola usuaria. Non cambia código de produción, migracións nin esquema, nin altera o peche formal da Etapa B. É unha verificación local con datos sintéticos, non unha validación en IBM i nin un peche de I-1.
- Retirouse de `rowsCannotBeAddedToAFinalizedSnapshot` a inserción en `step_object_type` que aceptaba B5.4 ou G-4.
- Novo test `StoredImmutabilityTest.stepObjectTypeRowsAreProtectedByTheImmutabilityTrigger`:
  - Garda e finaliza o fixture ampliado, cuxo paso 4 pide explicitamente `*PGM` (selección LIST).
  - A inserción `('snap-e', 4, '*SRVPGM')` no snapshot finalizado é rexeitada por `trg_step_object_type_insert_only_writing` (mensaxe B5.4). O test comproba que a mensaxe non contén G-4 nin G-1.
  - Control: a mesma inserción nun snapshot en WRITING cun paso LIST acéptase.
  - Os datos quedan intactos: os tipos do paso seguen sendo só `*PGM`, o snapshot cargado é igual ao orixinal e o verificador de integridade non dá achados.
- Comprobación de sensibilidade: nunha base temporal fóra do repositorio, retirar só ese trigger permite a inserción. O test detecta, por tanto, a ausencia da protección.
- Execucións: dúas `mvnw clean verify` completas desde cero con JDK 21, con 116 tests de dominio e 79 de persistencia, sen fallos nin omisións. Rexistros completos conservados (INC-B-01).

**Pendentes que pasan ás etapas seguintes:** detección E15 no verificador; requisitos IASP (PD-8); INC-B-01; allowlist de operacións (D-9); comprobación automática de ausencia de conexión a IBM i; cita primaria IBM para E9.
