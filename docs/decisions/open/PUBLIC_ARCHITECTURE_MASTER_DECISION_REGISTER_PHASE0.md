# Rexistro mestre de decisións — arquitectura pública v0.3 — copia Phase 0 (saneamento estrutural)

**Obxecto:** `docs/architecture/ARCHITECTURE_PHASE_A_B_v0.3_PUBLIC.md` (git hash-object `5f75f523…`).

**Orixe desta copia:**
- Deriva de `PUBLIC_ARCHITECTURE_MASTER_DECISION_REGISTER.md` (SHA-256 `4a33972364e9ffd9…`), que **non se modifica**.
- Aplica só as correccións estruturais de `PUBLIC_ARCHITECTURE_REGISTER_CONSISTENCY_AUDIT.md` e as que se verificaron de novo nesta fase.
- Cada cambio figura en `PUBLIC_ARCHITECTURE_PHASE0_CHANGELOG.md`, co seu estado: aplicado á copia, proposto, pendente de autorización, de fonte ou diferido.

**Natureza do documento:**
- Rexistro de análise. **Non aproba, non resolve e non aplica ningunha decisión.**
- Ningunha entrada ten estado `APPROVED`, `RESOLVED` nin equivalente.
- **Estados e categorías:** son os mesmos ca no mestre. Nesta fase non se cambiou ningún. As propostas K-0..K-13 figuran como notas `PROPOSED_NOT_APPLIED`.
- **IDs:** non se creou ningún ID definitivo novo. Os identificadores provisionais da §3.7 (PROPOSAL-A, PROPOSAL-B, F-X6a(a), F-X6a(b), DN-6·H e CAND-1..CAND-3) **non están incorporados nin contabilizados**.
- `READY_FOR_APPROVAL` só significa que as fontes dispoñibles bastan para decidir e que non hai ningunha dependencia pendente fóra do bloque. A decisión segue correspondendo á persoa responsable.

**Documentos complementarios desta fase:**
- `PUBLIC_ARCHITECTURE_DECISION_DEPENDENCY_GRAPH_PHASE0.md`: grafo, ciclos e orde de resolución.
- `PUBLIC_ARCHITECTURE_REGISTER_RECONCILIATION_PHASE0.md`: correspondencia, recuperacións, roles e erros históricos.
- `PUBLIC_ARCHITECTURE_PHASE0_CHANGELOG.md`: rexistro de cambios.

**Abreviaturas:**
- Arq. = arquitectura pública v0.3.
- Inv. = Investigación 6.8.1.
- GOLD = GOLD-FULL v0.1.3.
- RB = RESEARCH_BASELINE.
- VTP = VALIDATION_AND_TEST_PLAN.
- BOR = borrador reducido INV-6.8.1-R (non aprobado).
- Lnnn = liña da Arq.
- EV-xx = evidencia da §3 de `PUBLIC_ARCHITECTURE_EVIDENCE_REVIEW.md`.
- PR-xx = propostas da §9 dese informe.
- K-x, PC-x, O-x, ID-Dx, S-x = achados e propostas da auditoría de consistencia e da auditoría de IDs.

Os valores de laboratorio non se reproducen.

---

## 0. Convencións

### 0.1 Estados

Sen cambios respecto do mestre.

| Estado | Significado neste rexistro |
|---|---|
| `READY_FOR_APPROVAL` | As fontes dispoñibles bastan para formular as alternativas. Non hai dependencias pendentes fóra do propio bloque de resolución. Falta só a escolla expresa |
| `OPEN` | As alternativas están formuladas e a decisión pode tomarse dentro do seu bloque. As dependencias internas do bloque resólvense conxuntamente |
| `BLOCKED` | Depende dunha decisión doutro bloque que aínda non se tomou, ou dunha entrada `BLOCKED` ou `NEEDS_SOURCE` |
| `NEEDS_SOURCE` | Depende dunha fonte ausente ou da confirmación dun feito por unha persoa (autora ou titular). O feito non se reconstrúe |
| `DEFERRED` | Pode esperar a unha etapa posterior (I-5 ou peche) sen crear contradicións no texto actual |

### 0.2 Categorías

Sen cambios respecto do mestre.

| Categoría | Criterio |
|---|---|
| `EDITORIAL` | Corrixe redacción, citas ou procedencia sen cambiar o significado dunha regra |
| `NORMATIVE` | Cambia o significado, o alcance ou o nivel de evidencia declarado dunha regra ou etiqueta da Arq. |
| `TECHNICAL` | Identidade, hashes, cobertura, temporalidade ou validación |
| `PUBLICATION` | Titularidade, procedencia ou distribución pública |
| `MIXED` | Combina dúas categorías de xeito inseparable. A entrada indica cales |

### 0.3 Roles e campos novos

| Rol | Ámbito |
|---|---|
| RP | Persoa responsable do proxecto |
| RT | Persoa responsable técnica |
| AU | Persoa autora do documento afectado |
| TD | Titular dos dereitos e proceso de distribución |

**Campos engadidos na Fase 0:**

| Campo | Contido |
|---|---|
| `APPROVING_ROLE` | Quen **aproba** a escolla. Sae literalmente das fontes anteriores. **Non se deduce do tema da entrada.** |
| `ROLE_STATUS` | `VERIFIED`: un rol aprobador consta nunha fonte. `SHARED`: a fonte nomea máis dun rol aprobador, en conxunto, en secuencia ou de forma condicional. `NEEDS_ROLE_CONFIRMATION`: ningunha fonte o indica, ou as fontes contradinse. Entre parénteses vai a fonte e, se existe, a discrepancia |
| `EVIDENCE_PROVIDER` | Quen **achega evidencia ou confirma un feito**, cando consta e é distinto de quen aproba. Achegar evidencia non é aprobar |
| `ORIGINAL_FORMULATIONS` | Nas entradas fusionadas: a pregunta orixinal de cada ID |
| `DEPENDENCY_NOTES` | Notas e xustificacións das dependencias. Desde esta fase, o campo `DEPENDENCIES` contén só dependencias (S-2) |
| `PHASE0_NOTES` | Observacións da Fase 0 e propostas non aplicadas |

**Quen propón:** as alternativas proceden dos informes de análise, que non teñen rol aprobador. Propoñer non é aprobar.

**Autoría técnica, responsabilidade e titularidade** son cousas distintas:
- redactar un texto (autoría técnica) non dá dereitos sobre el;
- RP e RT responden do proxecto e da técnica, non da titularidade;
- TD é un rol de titularidade e distribución. Por iso non pode resolver por si mesmo as entradas que preguntan quen é titular (TR-12, TR-14).

**Discrepancia documental DR-1.**
- A cabeceira de `DECISION_MATRIX_D1_D11.md` di que «todas as alternativas e recomendacións quedan pendentes da aprobación da responsable do proxecto» (RP).
- O rexistro anterior asigna RT ás entradas técnicas derivadas da matriz: F-X1a–e, F-X2, F-X3a–c, F-X4, F-X5 e F-X6a–c.
- A Fase 0 conserva o rol do rexistro anterior, que é a fonte específica e posterior, e marca a discrepancia en `ROLE_STATUS`. **Non a resolve.**

### 0.4 IDs

- **Conservados sen cambios:** F-E*, F-X*, F-D*, F-T*, BE-C*, DN-2..DN-10 e TR-11d..TR-15.
- **Fusións.** Conservan os dous IDs:
  - **F-D1 / DN-1**;
  - **F-X8 / DN-4**. As alternativas sepáranse por procedencia (PC-8).
- **Subidentificadores existentes:** DN-6a, DN-6b, DN-8a e DN-8b.
- **Números sen asignar:** F-E19, F-E20 e F-X15.
- **Provisionais (§3.7):** non son IDs do rexistro. Requiren autorización para incorporarse.

### 0.5 Dependencias: marcas

| Marca en `DEPENDENCIES` | Significado | Ciclos e orde | Cálculo de estado |
|---|---|---|---|
| (sen marca) | **Forte:** a decisión non se pode formular sen a outra | Conta | Conta |
| `*(débil)*` | **Débil xustificada:** só afecta ao modo de documentar. A xustificación figura en `DEPENDENCY_NOTES` | Non conta | Non conta |
| `*(débil sen xustificar)*` | Relación que o mestre retirou ou debilitou **sen fonte nin documentación**. A Fase 0 restáuraa, pero o seu tipo está **pendente de confirmación** | **Conta como forte** (criterio conservador) | **Non se recalcula o estado**: nesta fase non se cambian estados. As consecuencias de confirmala forte figuran en `PHASE0_NOTES` |
| `*(condicional: …)*` | Forte se se dá a condición | Conta como forte | Conta só se se dá a condición |

**Regra da Fase 0 para os cambios non documentados do mestre:**
- se unha fonte documental xustifica a versión do mestre, consérvase e cítase a fonte;
- se non, restáurase a relación anterior. **Non se elimina nin se debilita ningunha dependencia só para evitar un ciclo.**

### 0.6 Regra de bloques (K-0) — ambigua, non resolta

- A regra de estados (§0.1) fala de «bloque», pero non di se os subbloques (B2.1, B5.1, B3-V…) contan como bloques distintos.
- O grafo (§1) define cinco bloques (B1–B5), con subbloques, sen fixar ese punto.
- **Efecto:** F-E22 (BLOCKED por F-D1, mesmo subbloque B2.1) e F-T1 (BLOCKED por TR-14, B5.1, mesmo bloque B5) non se poden clasificar de forma uniforme. Ver K-1 e K-2.
- A análise automática da regra coas dúas lecturas está no grafo Phase 0, §6.
- **Non se cambia ningún estado ata que RP aclare a regra.**

### 0.7 Estados dos cambios da Fase 0

Úsanse só no rexistro de cambios. Describen a copia de traballo, non a aprobación normativa:
- `APPLIED_TO_PHASE0_COPY`;
- `PROPOSED_NOT_APPLIED`;
- `NEEDS_AUTHORIZATION`;
- `NEEDS_SOURCE`;
- `DEFERRED`.

---

## 1. Índice por estado

| Estado | N.º | Entradas |
|---|---|---|
| READY_FOR_APPROVAL | 20 | F-E3, F-E7a, F-E9b, F-E9c, F-E11, F-E13, F-E15, F-E16, F-E25, BE-C1..BE-C8, DN-9, DN-10, TR-11d |
| OPEN | 28 | F-E9a, F-E12, F-X1a, F-X1b, F-X1d, F-X2, F-X3a, F-X3b, F-X3c, F-X4, F-X5, F-X6a, F-X7, F-X8/DN-4, F-X11, F-X13, F-X17, F-D1/DN-1, F-D2, F-T3a, F-T3b, F-T5, DN-3, DN-6b, TR-12, TR-13, TR-14, TR-15 |
| BLOCKED | 40 | F-E1a, F-E1b, F-E1c, F-E2, F-E4a, F-E4b, F-E5a, F-E5b, F-E6.0, F-E6a..F-E6f, F-E7b, F-E7c, F-E7d, F-E8, F-E10, F-E17, F-E18, F-E21, F-E22, F-E23, F-E24, F-X6b, F-X6c, F-X9, F-X10, F-X12, F-X14, F-X16, F-D3, F-D4, F-T1, F-T2, F-T4, DN-2, DN-5 |
| NEEDS_SOURCE | 5 | F-D5, DN-6a, DN-7, DN-8a, DN-8b |
| DEFERRED | 4 | F-E14, F-X1c, F-X1e, F-T3c |
| **Total** | **97** | |

## 2. Achados críticos A–F da revisión de evidencia

Ningún achado está pechado.

| Achado | Entradas | Estado das entradas |
|---|---|---|
| A. B9 da v0.1 ausente; tres alternativas | F-D1/DN-1, F-E22 | OPEN, BLOCKED |
| B. L22, «indican procedencia» | F-E13 | READY_FOR_APPROVAL (non resolto) |
| C. L559, atribución a GOLD dos cinco termos | F-E15 | READY_FOR_APPROVAL (non resolto) |
| D. Omisións nas fórmulas «sen cambios» (L437, L464, L603, L610, L781, L852) e no alcance do PASS (L79) | F-X9, DN-2, F-E1a, F-E17, F-X13 | BLOCKED, BLOCKED, BLOCKED, BLOCKED, OPEN |
| E. `ESTABLISHED_BY_PROTOCOL` incompleto (L563) | F-E18, DN-5 | BLOCKED, BLOCKED |
| F. INV-EV-3 (L648) sen interpretación fixada | F-X8/DN-4 | OPEN |

---

## 3. Entradas

### 3.1 Editoriais e normativas de redacción (F-E)

#### F-E1a — Alcance do PASS de C-1/C-4 (R-01, L79)
- **ID:** F-E1a (fillo de F-E1)
- **STATUS:** BLOCKED
- **CATEGORY:** NORMATIVE. Ao completar o alcance, a regra queda máis restritiva ca o texto actual.
- **APPROVING_ROLE:** RP (TD decide a dependencia F-T4, non esta entrada)
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «RP. TD por F-T4»)
- **PROBLEM:** L79 resume o alcance dun PASS como «ese sistema e CCSID» e remite á Inv. A proposta anterior (a) tampouco recollía os **patróns probados**.
- **ARCHITECTURE_LOCATIONS:** L79 (tamén L168 e L484, vía F-E1b e F-E1c).
- **PRIMARY_SOURCES:** Inv. §26.4 («Alcance dun PASS»), §26.4.5.
- **SOURCE_EVIDENCE:**
  - EV-05: CE só da concordancia entre dúas interfaces, limitada a ruta, ficheiro, CCSID, sistema e nivel de PTF, e patróns probados (valores de byte presentes e situacións de orde creadas). Non se xeneraliza.
  - EV-07: PARTIALLY_CHECKED mantén o estado.
- **INTERPRETATION:** calquera texto autónomo que omita «patróns probados» amplía o alcance respecto da fonte. **Corrección ao rexistro anterior:** a alternativa (a) debe incluílo. Non se propón ningún texto novo distinto de PR-D6.
- **ALTERNATIVES:**
  - (a) texto autónomo completo: ruta, ficheiro, CCSID, sistema e PTF, patróns probados, definicións de C-1 e C-4 e efecto do parcial;
  - (a′) só completar o alcance en L79 (PR-D6), mantendo a remisión para o resto;
  - (b) manter a remisión;
  - (c) remitir á Inv. reducida (F-T4).
- **CONSEQUENCES:**
  - (a) pecha R-01;
  - (a′) corrixe a omisión sen autonomizar;
  - (b) mantén a dependencia e a omisión;
  - (c) despraza a dependencia a un documento non aprobado.
- **DEPENDENCIES:** F-E21; F-T4; F-X4
- **DEPENDENCY_NOTES:** F-X4 condiciona só a frase sobre os resultados parciais (rexistro anterior: «A frase sobre parciais depende de F-X4»). Ciclo U1 con F-E21 (grafo Phase 0, §3).
- **BLOCKED_CLAIMS:** L79 como regra autónoma; C-12 (L77–81) na súa formulación pública.
- **RECOMMENDED_RESOLUTION_ORDER:** B2.3, despois de F-X4 e F-T4. A (a′) non depende de F-T4 e podería separarse como corrección factual se RP o decide.

#### F-E1b — Reformular C-12 na táboa A2 (R-02, L168)
- **ID:** F-E1b
- **STATUS:** BLOCKED
- **CATEGORY:** EDITORIAL
- **APPROVING_ROLE:** RP
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RP»)
- **PROBLEM:** remitir ao alcance descrito en 0.3, coa procedencia marcada.
- **ARCHITECTURE_LOCATIONS:** L168.
- **PRIMARY_SOURCES:** as de F-E1a.
- **SOURCE_EVIDENCE:** EV-05.
- **INTERPRETATION:** forma; só é coherente co resultado de F-E1a.
- **ALTERNATIVES:** (a) reformular; (b) manter.
- **CONSEQUENCES:** sen F-E1a, a remisión interna apuntaría a un texto incompleto.
- **DEPENDENCIES:** F-E1a.
- **BLOCKED_CLAIMS:** L168.
- **RECOMMENDED_RESOLUTION_ORDER:** B2.3, inmediatamente despois de F-E1a.
- **PHASE0_NOTES:** **K-11:** EDITORIAL dentro de B2.3 (ver F-E8).

#### F-E1c — Reformular a ligazón informativa de B5.3 (R-10, L484)
- **ID:** F-E1c
- **STATUS:** BLOCKED
- **CATEGORY:** EDITORIAL
- **APPROVING_ROLE:** RP
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RP»)
- **PROBLEM:** o mesmo que F-E1b, para L484.
- **ARCHITECTURE_LOCATIONS:** L484.
- **PRIMARY_SOURCES:** Inv. §26.4.
- **SOURCE_EVIDENCE:** EV-05.
- **INTERPRETATION:** R-10 pasaría de ND a PROV.
- **ALTERNATIVES:** (a) reformular; (b) manter.
- **CONSEQUENCES:** as de F-E1b.
- **DEPENDENCIES:** F-E1a.
- **BLOCKED_CLAIMS:** L484.
- **RECOMMENDED_RESOLUTION_ORDER:** B2.3, despois de F-E1a.
- **PHASE0_NOTES:** **K-11:** EDITORIAL dentro de B2.3 (ver F-E8).

#### F-E2 — Definición operativa de P0 (R-03, L180)
- **ID:** F-E2
- **STATUS:** BLOCKED
- **CATEGORY:** MIXED (EDITORIAL e PUBLICATION, pola vía de autonomía)
- **APPROVING_ROLE:** RP
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RP»)
- **PROBLEM:** decidir se P0 se autonomiza na Arq.
- **ARCHITECTURE_LOCATIONS:** L180 (L837).
- **PRIMARY_SOURCES:** Inv. §26.3, fila P0.
- **SOURCE_EVIDENCE:** a fila P0 tamén se fai para as columnas documentadas, rexistra o erro literal e ofrece unha alternativa 5250.
- **INTERPRETATION:** a alternativa 5250 é un recurso manual.
- **ALTERNATIVES:** (a) autonomizar sen a alternativa 5250; (b) autonomizar con ela; (c) manter a remisión.
- **CONSEQUENCES:** (b) introduce un recurso manual nun documento de ferramenta.
- **DEPENDENCIES:** F-T4.
- **BLOCKED_CLAIMS:** L180 como regra autónoma.
- **RECOMMENDED_RESOLUTION_ORDER:** B4.1.

#### F-E3 — Procedencia en M-ref (R-04, L261)
- **ID:** F-E3
- **STATUS:** READY_FOR_APPROVAL
- **CATEGORY:** EDITORIAL
- **APPROVING_ROLE:** RP
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RP»)
- **PROBLEM:** reformular como «proba de bytes coñecidos F1-01b (procedencia: …)».
- **ARCHITECTURE_LOCATIONS:** L261.
- **PRIMARY_SOURCES:** Inv. §26.4.
- **SOURCE_EVIDENCE:** interface de referencia DSPPFM (matriz M-18).
- **INTERPRETATION:** só forma.
- **ALTERNATIVES:** (a) reformular; (b) manter.
- **CONSEQUENCES:** ningunha normativa.
- **DEPENDENCIES:** F-E11
- **DEPENDENCY_NOTES:** S-2: retírase a nota «(mesmo bloque)» do campo; F-E11 está en B1.1 e F-E3 en B1.2.
- **BLOCKED_CLAIMS:** ningunha.
- **RECOMMENDED_RESOLUTION_ORDER:** B1.2.

#### F-E4a — Redacción de K-2 (R-05, L269)
- **ID:** F-E4a (fillo de F-E4)
- **STATUS:** BLOCKED
- **CATEGORY:** NORMATIVE
- **APPROVING_ROLE:** RP, despois de RT
- **ROLE_STATUS:** SHARED (fonte: rexistro anterior: «RP, despois de RT»)
- **PROBLEM:** que texto ten K-2 unha vez decidido D9.
- **ARCHITECTURE_LOCATIONS:** L269.
- **PRIMARY_SOURCES:** Inv. §26.4.3.
- **SOURCE_EVIDENCE:** EV-06: KB-1..KB-5; KB-3 usa o «mesmo método ca A6a»; se non se pode comprobar, C-1 e C-4 quedan NOT_CHECKED.
- **INTERPRETATION:** a aplicabilidade de KB a PoC-T non está na fonte.
- **ALTERNATIVES:**
  - (a) síntese de KB adaptada a PoC-T;
  - (b) remisión a F1-01b;
  - (c) criterio propio.
- **CONSEQUENCES:** dependen de F-X5.
- **DEPENDENCIES:** F-X5; F-X6c *(débil sen xustificar)*
- **DEPENDENCY_NOTES:** **ID-D11** (achado novo da Fase 0): no rexistro anterior era «F-X6c (A6a, por KB-3)», sen marca de debilidade. O mestre marcouna débil sen documentalo e sen fonte. A Fase 0 restaura a relación e trátaa como forte para ciclos e orde ata que se confirme o tipo.
- **BLOCKED_CLAIMS:** K-2 como porta obrigatoria.
- **RECOMMENDED_RESOLUTION_ORDER:** B2.3, despois de B3-V.

#### F-E4b — Redacción de K-4 (R-06, L271)
- **ID:** F-E4b
- **STATUS:** BLOCKED
- **CATEGORY:** NORMATIVE
- **APPROVING_ROLE:** RP, despois de RT
- **ROLE_STATUS:** SHARED (fonte: rexistro anterior: «RP, despois de RT»)
- **PROBLEM:** que texto ten K-4 unha vez decididos D3, D4, os vectores e F-X12.
- **ARCHITECTURE_LOCATIONS:** L271.
- **PRIMARY_SOURCES:** Inv. §26.5.1, §26.7.4.
- **SOURCE_EVIDENCE:** EV-08, EV-09.
- **INTERPRETATION:** **Corrección.** K-4 non pode presupor que A4 exixa A6a STABLE, porque R1′ permite PASS con NOT_CHECKED (ver F-X12).
- **ALTERNATIVES:** dependen de F-X1a–e, F-X2 e F-X12.
- **CONSEQUENCES:** sen esas decisións, K-4 non é aplicable.
- **DEPENDENCIES:** F-X1a–e, F-X2, F-X12.
- **BLOCKED_CLAIMS:** K-4 como porta obrigatoria.
- **RECOMMENDED_RESOLUTION_ORDER:** B2.3, despois de B3-H e B3-V, e de F-X1e (I-5).
- **PHASE0_NOTES:** **Orde (O-1):** depende de F-X1e (diferida a I-5). Na orde Phase 0 vai na fase de I-5, despois de F-X1e.

#### F-E5a — Definir `CAPTURE_METHOD_UNVALIDATED` (R-08, N-33)
- **ID:** F-E5a (fillo de F-E5)
- **STATUS:** BLOCKED
- **CATEGORY:** NORMATIVE
- **APPROVING_ROLE:** RP
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RP»)
- **PROBLEM:** a Arq. só recolle o nome do estado.
- **ARCHITECTURE_LOCATIONS:** L471.
- **PRIMARY_SOURCES:** Inv. §22.1.1 (condición 5), §26.4.5, §26.7.7.
- **SOURCE_EVIDENCE:**
  - EV-04;
  - EV-12: ACCEPTED crea a UnitVersionId con este estado.
- **INTERPRETATION:** a definición proposta no rexistro anterior é paráfrase.
- **ALTERNATIVES:** (a) engadir a definición; (b) manter só o nome.
- **CONSEQUENCES:** (a) pecha N-33.
- **DEPENDENCIES:** F-E1a; F-T4.
- **BLOCKED_CLAIMS:** L471 (significado do estado).
- **RECOMMENDED_RESOLUTION_ORDER:** B4.1.

#### F-E5b — Definir `ENCODING_UNVALIDATED` (R-08)
- **ID:** F-E5b
- **STATUS:** BLOCKED
- **CATEGORY:** NORMATIVE
- **APPROVING_ROLE:** RP
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RP»)
- **PROBLEM:** a Arq. só recolle o nome do estado.
- **ARCHITECTURE_LOCATIONS:** L471.
- **PRIMARY_SOURCES:** Inv. §26.5.1.
- **SOURCE_EVIDENCE:** EV-08: se os vectores non se executan ou fallan, `ENCODING_UNVALIDATED`.
- **INTERPRETATION:** mentres non haxa vectores, todo H-SOURCE-BYTES queda neste estado.
- **ALTERNATIVES:** (a) engadir a definición; (b) manter só o nome.
- **CONSEQUENCES:** reflicte a fonte.
- **DEPENDENCIES:** F-X1e; F-T4.
- **BLOCKED_CLAIMS:** L471.
- **RECOMMENDED_RESOLUTION_ORDER:** B4.1, despois de F-X1e (I-5).
- **PHASE0_NOTES:** **Orde (O-1):** depende de F-X1e (diferida a I-5). Na orde Phase 0 vai na fase de I-5, despois de F-X1e.

#### F-E6.0 — Glosario G0
- **ID:** F-E6.0 (fillo de F-E6)
- **STATUS:** BLOCKED
- **CATEGORY:** MIXED (EDITORIAL e PUBLICATION)
- **APPROVING_ROLE:** RP (TD decide a dependencia F-T1, non esta entrada)
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «RP. TD por F-T1»)
- **PROBLEM:** crear unha sección con resumos de conceptos de documentos non distribuídos.
- **ARCHITECTURE_LOCATIONS:** B5 (novo); 10 dependencias de GOLD.
- **PRIMARY_SOURCES:** GOLD §2.2, §3.1–3.2, §4.4, §10.1–10.2.
- **SOURCE_EVIDENCE:** EV-15, EV-17.
- **INTERPRETATION:** calquera resumo é paráfrase de GOLD.
- **ALTERNATIVES:** (a) glosario único; (b) definicións en liña; (c) non autonomizar.
- **CONSEQUENCES:** (c) mantén as 10 dependencias.
- **DEPENDENCIES:** F-T1.
- **BLOCKED_CLAIMS:** todas as remisións a GOLD de B5.
- **RECOMMENDED_RESOLUTION_ORDER:** B4.1.

#### F-E6a — G0: SourcePos (R-15, R-25)
- **ID:** F-E6a
- **STATUS:** BLOCKED
- **CATEGORY:** MIXED
- **APPROVING_ROLE:** RP e TD
- **ROLE_STATUS:** SHARED (fonte: rexistro anterior: «RP, TD»)
- **PROBLEM:** incluír a definición de SourcePos.
- **ARCHITECTURE_LOCATIONS:** INV-EV-4 (L649) e outras.
- **PRIMARY_SOURCES:** GOLD §2.2.
- **SOURCE_EVIDENCE:** EV-15.
- **INTERPRETATION:** a definición contén `UnitVersionId`, que depende de F-X2.
- **ALTERNATIVES:** (a) incluír; (b) non incluír.
- **CONSEQUENCES:** (a) fai aplicable INV-EV-4.
- **DEPENDENCIES:** F-E6.0; F-T1; F-X2
- **DEPENDENCY_NOTES:** **ID-D7:** F-X2 procede do campo «Consecuencias» do rexistro anterior («contén `UnitVersionId`, que está bloqueada (F-X2)»). O mestre engadiuna sen documentalo; a Fase 0 documéntaa.
- **BLOCKED_CLAIMS:** L649.
- **RECOMMENDED_RESOLUTION_ORDER:** B4.1.

#### F-E6b — G0: InstancePos, NodeLocator e SubjectLocator (R-17, N-43)
- **ID:** F-E6b
- **STATUS:** BLOCKED
- **CATEGORY:** MIXED
- **APPROVING_ROLE:** RP e TD
- **ROLE_STATUS:** SHARED (fonte: rexistro anterior: «RP, TD»)
- **PROBLEM:** incluír as tres definicións.
- **ARCHITECTURE_LOCATIONS:** B5.6 (capa 1), B5.9.
- **PRIMARY_SOURCES:** GOLD §2.2.
- **SOURCE_EVIDENCE:** EV-15.
- **INTERPRETATION:** paráfrase.
- **ALTERNATIVES:** (a) as tres; (b) só InstancePos; (c) ningunha.
- **CONSEQUENCES:** (a) fai interpretables B5.6 e B5.9.
- **DEPENDENCIES:** F-E6.0, F-T1.
- **BLOCKED_CLAIMS:** capa 1 de B5.6.
- **RECOMMENDED_RESOLUTION_ORDER:** B4.1.

#### F-E6c — G0: canles (R-22)
- **ID:** F-E6c
- **STATUS:** BLOCKED
- **CATEGORY:** MIXED
- **APPROVING_ROLE:** RP e TD
- **ROLE_STATUS:** SHARED (fonte: rexistro anterior: «RP, TD»)
- **PROBLEM:** incluír a definición das canles.
- **ARCHITECTURE_LOCATIONS:** L607.
- **PRIMARY_SOURCES:** GOLD §3.1.
- **SOURCE_EVIDENCE:** non reverificada na tarefa t (matriz M-62).
- **INTERPRETATION:** só aclara.
- **ALTERNATIVES:** (a) incluír; (b) non incluír.
- **CONSEQUENCES:** só aclara.
- **DEPENDENCIES:** F-E6.0, F-T1.
- **BLOCKED_CLAIMS:** L607 («sen crear canles novas»).
- **RECOMMENDED_RESOLUTION_ORDER:** B4.1.

#### F-E6d — G0: FactProduction e valoración E/R/U/C (R-22)
- **ID:** F-E6d
- **STATUS:** BLOCKED
- **CATEGORY:** MIXED
- **APPROVING_ROLE:** RP e TD
- **ROLE_STATUS:** SHARED (fonte: rexistro anterior: «RP, TD»)
- **PROBLEM:** incluír a definición, con ou sen as regras de §3.3.
- **ARCHITECTURE_LOCATIONS:** L607.
- **PRIMARY_SOURCES:** GOLD §3.2.
- **SOURCE_EVIDENCE:** non reverificada na tarefa t.
- **INTERPRETATION:** §3.3 contén regras que a Arq. non usa.
- **ALTERNATIVES:** (a) sen §3.3; (b) con §3.3; (c) non incluír.
- **CONSEQUENCES:** (b) incorpora regras alleas.
- **DEPENDENCIES:** F-E6.0, F-T1.
- **BLOCKED_CLAIMS:** L607.
- **RECOMMENDED_RESOLUTION_ORDER:** B4.1.

#### F-E6e — Cobertura do atributo (R-23)
- **ID:** F-E6e
- **STATUS:** BLOCKED
- **CATEGORY:** MIXED
- **APPROVING_ROLE:** RP; TD se se considera contido de GOLD
- **ROLE_STATUS:** SHARED (fonte: rexistro anterior: «RP. TD, se se considera contido de GOLD»)
- **PROBLEM:** completar a lista de valores de cobertura de GOLD 4.4.
- **ARCHITECTURE_LOCATIONS:** L608.
- **PRIMARY_SOURCES:** GOLD §4.4.
- **SOURCE_EVIDENCE:** non reverificada na tarefa t (M-63).
- **INTERPRETATION:** lista de nomes.
- **ALTERNATIVES:** (a) en G0; (b) en liña.
- **CONSEQUENCES:** só aclara.
- **DEPENDENCIES:** F-E8; F-T1 *(condicional: se se considera contido de GOLD)*
- **DEPENDENCY_NOTES:** **ID-D8:** a dependencia de F-T1 procede do campo «Aproba» do rexistro anterior («TD, se se considera contido de GOLD»). O mestre engadiuna sen documentalo; a Fase 0 documéntaa. Trátase como forte para ciclos.
- **BLOCKED_CLAIMS:** L608.
- **RECOMMENDED_RESOLUTION_ORDER:** B4.1.

#### F-E6f — G0: `SOURCE_VALIDITY`, EVIDENCED/ASSUMED e estratificación (R-14, R-18, R-21, R-24, N-46)
- **ID:** F-E6f
- **STATUS:** BLOCKED
- **CATEGORY:** MIXED
- **APPROVING_ROLE:** RP e TD
- **ROLE_STATUS:** SHARED (fonte: rexistro anterior: «RP, TD»)
- **PROBLEM:** incluír as definicións.
- **ARCHITECTURE_LOCATIONS:** L581, L609, L631.
- **PRIMARY_SOURCES:** GOLD §10.1–10.2; Inv. 6.3.1 (**ausente**).
- **SOURCE_EVIDENCE:** EV-17: EVIDENCED exixe as «dimensións D1–D5 da 6.3.1».
- **INTERPRETATION:** a definición pódese resumir desde GOLD, pero D1–D5 non se poden describir (DN-8b).
- **ALTERNATIVES:** (a) incluír; (b) non incluír.
- **CONSEQUENCES:** (a) pecha catro referencias ND, aínda que D1–D5 seguen sen describirse.
- **DEPENDENCIES:** F-E6.0; F-T1; DN-8b *(débil)*
- **DEPENDENCY_NOTES:** DN-8b débil: só afecta ao detalle D1–D5, que non se pode describir (documentado na reconciliación anterior).
- **BLOCKED_CLAIMS:** L581, INV-SOC-4.
- **RECOMMENDED_RESOLUTION_ORDER:** B4.1.

#### F-E7a — `produced_by` (R-16)
- **ID:** F-E7a (fillo de F-E7)
- **STATUS:** READY_FOR_APPROVAL
- **CATEGORY:** EDITORIAL
- **APPROVING_ROLE:** RP
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RP»)
- **PROBLEM:** marcar GOLD §3.2 como procedencia.
- **ARCHITECTURE_LOCATIONS:** R-16.
- **PRIMARY_SOURCES:** —
- **SOURCE_EVIDENCE:** —
- **INTERPRETATION:** só forma.
- **ALTERNATIVES:** (a) marcar; (b) manter.
- **CONSEQUENCES:** só forma.
- **DEPENDENCIES:** F-E11.
- **BLOCKED_CLAIMS:** ningunha.
- **RECOMMENDED_RESOLUTION_ORDER:** B1.2.

#### F-E7b — Capa 1 de B5.6 (R-17)
- **ID:** F-E7b
- **STATUS:** BLOCKED
- **CATEGORY:** EDITORIAL
- **APPROVING_ROLE:** RP
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RP»)
- **PROBLEM:** describir os tipos de feito con procedencia.
- **ARCHITECTURE_LOCATIONS:** B5.6.
- **PRIMARY_SOURCES:** GOLD (táboa de tipos de feito).
- **SOURCE_EVIDENCE:** —
- **INTERPRETATION:** forma.
- **ALTERNATIVES:** (a) describir; (b) manter.
- **CONSEQUENCES:** só forma.
- **DEPENDENCIES:** F-E6b.
- **BLOCKED_CLAIMS:** ningunha adicional.
- **RECOMMENDED_RESOLUTION_ORDER:** B4.1.

#### F-E7c — Analoxía de B5.6 (R-18)
- **ID:** F-E7c
- **STATUS:** BLOCKED
- **CATEGORY:** EDITORIAL
- **APPROVING_ROLE:** RP
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RP»)
- **PROBLEM:** enunciar primeiro a regra e despois a analoxía.
- **ARCHITECTURE_LOCATIONS:** B5.6.
- **PRIMARY_SOURCES:** —
- **SOURCE_EVIDENCE:** —
- **INTERPRETATION:** forma.
- **ALTERNATIVES:** (a) reordenar; (b) manter.
- **CONSEQUENCES:** só forma.
- **DEPENDENCIES:** F-E6f.
- **BLOCKED_CLAIMS:** ningunha adicional.
- **RECOMMENDED_RESOLUTION_ORDER:** B4.1.

#### F-E7d — Prefixo `SCOPE_` (R-19)
- **ID:** F-E7d
- **STATUS:** BLOCKED
- **CATEGORY:** EDITORIAL
- **APPROVING_ROLE:** RP
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RP»)
- **PROBLEM:** substituír «GOLD-FULL 4.4» por «vocabulario de cobertura do atributo (B5.10)».
- **ARCHITECTURE_LOCATIONS:** L608.
- **PRIMARY_SOURCES:** —
- **SOURCE_EVIDENCE:** —
- **INTERPRETATION:** forma.
- **ALTERNATIVES:** (a) substituír; (b) manter.
- **CONSEQUENCES:** só forma.
- **DEPENDENCIES:** F-E6e.
- **BLOCKED_CLAIMS:** ningunha adicional.
- **RECOMMENDED_RESOLUTION_ORDER:** B4.1.

#### F-E8 — «aliñado» en B5.7 (R-20, L547)
- **ID:** F-E8
- **STATUS:** BLOCKED
- **CATEGORY:** EDITORIAL
- **APPROVING_ROLE:** RP
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RP»)
- **PROBLEM:** «aliñado co vocabulario de cobertura de GOLD-FULL 4.4» é impreciso.
- **ARCHITECTURE_LOCATIONS:** L547.
- **PRIMARY_SOURCES:** GOLD §4.4; RB §2.4 (para a alternativa c).
- **SOURCE_EVIDENCE:** inventario R-20 (EXPLANATORY).
  - **Actualización Phase 0** (auditoría de consistencia §3, lectura directa de GOLD §4.4 e da Arq. L546–547 e L608): só coinciden 4 dos 7 nomes; a unidade de cobertura difire (produción fronte a ámbito); `PARTIAL` non leva intervalos na Arq.; L546 e L608 declaran os vocabularios separados.
  - **Alternativa (c) agora verificable:** `UNAUTHORIZED` e `UNAVAILABLE` coinciden en nome co modelo de capacidades de RB §2.4; `UNAVAILABLE_BY_POLICY` non está en ningunha fonte.
  - Reclasificación do inventario R-20 de EXPLANATORY a UNSUPPORTED (parcial): **PROPOSED_NOT_APPLIED** (o inventario non se modifica).
- **INTERPRETATION:** **Aclaración.** O R-20 que a revisión de evidencia «actualizou» (L445–446) é en realidade o elemento N-28. Esta entrada (L547) non se reverificou na tarefa t. Ver a reconciliación, §5. **Phase 0:** a entrada reverificouse despois, na auditoría de consistencia §3: atribución parcialmente sen soporte, sen contradición coa fonte nin dependencia normativa.
- **ALTERNATIVES:** (a) reformular; (b) manter; (c) explicitar a orixe dos valores engadidos.
- **CONSEQUENCES:** (a) elimina a imprecisión sen cambiar os estados.
- **DEPENDENCIES:** F-X7.
- **BLOCKED_CLAIMS:** L547.
- **RECOMMENDED_RESOLUTION_ORDER:** B2.3, despois de F-X7.
- **PHASE0_NOTES:** **R-20 reverificado** (auditoría de consistencia §3): ver SOURCE_EVIDENCE. **K-11 (PROPOSED_NOT_APPLIED):** é EDITORIAL dentro de B2.3, un bloque de nome normativo; propónse renomear B2.3.

#### F-E9a — Decisións pendentes de F1-01 (R-26, L298)
- **ID:** F-E9a (fillo de F-E9)
- **STATUS:** OPEN
- **CATEGORY:** EDITORIAL
- **APPROVING_ROLE:** RP
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RP»)
- **PROBLEM:** reformular con «rexistro preliminar F1-01-PRE» e `ALIAS-LAB-01`.
- **ARCHITECTURE_LOCATIONS:** L298.
- **PRIMARY_SOURCES:** B-16 §5 e §9; Inv. §26.6.
- **SOURCE_EVIDENCE:** Bloque E revisado, Anexo A: «Hai que comprobar que esas son as decisións pendentes a que se refire o texto».
- **INTERPRETATION:** falta esa comprobación, que se pode facer coas fontes dispoñibles.
- **ALTERNATIVES:** (a) reformular; (b) manter.
- **CONSEQUENCES:** só forma, unha vez comprobado.
- **DEPENDENCIES:** F-E11.
- **BLOCKED_CLAIMS:** ningunha.
- **RECOMMENDED_RESOLUTION_ORDER:** B1.3.

#### F-E9b — Paréntese de INV-EV-2 (R-28, L647)
- **ID:** F-E9b
- **STATUS:** READY_FOR_APPROVAL
- **CATEGORY:** EDITORIAL
- **APPROVING_ROLE:** RP
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RP»)
- **PROBLEM:** retirar «(como na Proposta B-16)».
- **ARCHITECTURE_LOCATIONS:** L647.
- **PRIMARY_SOURCES:** B-16 §4.
- **SOURCE_EVIDENCE:** EV-21.
- **INTERPRETATION:** a regra enténdese sen o exemplo.
- **ALTERNATIVES:** (a) retirar; (b) manter.
- **CONSEQUENCES:** ningunha normativa.
- **DEPENDENCIES:** —
- **BLOCKED_CLAIMS:** ningunha.
- **RECOMMENDED_RESOLUTION_ORDER:** B1.1.

#### F-E9c — G-3 (R-29, L830)
- **ID:** F-E9c
- **STATUS:** READY_FOR_APPROVAL
- **CATEGORY:** EDITORIAL
- **APPROVING_ROLE:** RP
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RP»)
- **PROBLEM:** «en parte dispoñible só como transcrición».
- **ARCHITECTURE_LOCATIONS:** L830.
- **PRIMARY_SOURCES:** —
- **SOURCE_EVIDENCE:** —
- **INTERPRETATION:** forma.
- **ALTERNATIVES:** (a) reformular; (b) manter.
- **CONSEQUENCES:** só forma.
- **DEPENDENCIES:** F-E11.
- **BLOCKED_CLAIMS:** ningunha.
- **RECOMMENDED_RESOLUTION_ORDER:** B1.2.

#### F-E10 — «interpretación I-2» e asignación RPGLE → `SOURCE_TYPE` (R-27, L345)
- **ID:** F-E10
- **STATUS:** BLOCKED
- **CATEGORY:** NORMATIVE (afecta ao nivel de evidencia declarado)
- **APPROVING_ROLE:** RP, despois da confirmación de AU
- **ROLE_STATUS:** SHARED (fonte: rexistro anterior: «RP, tras AU»)
- **EVIDENCE_PROVIDER:** AU, a través de F-D5
- **PROBLEM:** L345 declara «Probado (transcrito): MBR-LAB-01 = RPGLE (baixo a interpretación I-2 de B-16)».
- **ARCHITECTURE_LOCATIONS:** L345.
- **PRIMARY_SOURCES:** B-16 §5.1; Rexistro P0 §3.3.
- **SOURCE_EVIDENCE:**
  - «I-2» non aparece en ningunha fonte;
  - o Rexistro P0 **non asigna expresamente** `SOURCE_TYPE`;
  - B-16 §5.1 di que non se pode asignar con certeza cada valor á súa columna sen a saída orixinal (inventario §7.4).
- **INTERPRETATION:**
  - A asignación RPGLE → `SOURCE_TYPE` é unha **consecuencia implícita** da hipótese de desprazamento do Rexistro P0, **non unha regra autorizada pola fonte**.
  - Non se transforma en regra.
  - Esta entrada **non** trata o problema das capas (L514); iso vai en DN-3.
- **ALTERNATIVES:**
  - (a) reformular como asignación provisional pendente da saída orixinal;
  - (b) manter ata a confirmación;
  - (c) rebaixar a «Pendente de validación».
- **CONSEQUENCES:**
  - (a) reflicte as fontes;
  - (c) é máis prudente pero perde o dato transcrito;
  - (b) mantén unha atribución non verificable.
- **DEPENDENCIES:** F-D5.
- **BLOCKED_CLAIMS:** L345 (`SOURCE_TYPE` = RPGLE como Probado).
- **RECOMMENDED_RESOLUTION_ORDER:** B2.2, despois de F-D5.

#### F-E11 — Notación común de procedencia
- **ID:** F-E11
- **STATUS:** READY_FOR_APPROVAL
- **CATEGORY:** EDITORIAL
- **APPROVING_ROLE:** RP
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RP»)
- **PROBLEM:** adoptar «(procedencia: <documento> §x, documento non distribuído)».
- **ARCHITECTURE_LOCATIONS:** múltiples (EXPL e PROV).
- **PRIMARY_SOURCES:** —
- **SOURCE_EVIDENCE:** L13 (a táboa non autoriza distribución).
- **INTERPRETATION:** «non distribuído» describe o estado actual, non unha decisión de distribución.
- **ALTERNATIVES:** (a) adoptar; (b) outra forma; (c) sen notación.
- **CONSEQUENCES:** afecta a moitas liñas.
- **DEPENDENCIES:** —
- **BLOCKED_CLAIMS:** ningunha.
- **RECOMMENDED_RESOLUTION_ORDER:** B1.1 (primeira, porque desbloquea B1.2).

#### F-E12 — Cobertura da auditoría complementaria
- **ID:** F-E12
- **STATUS:** OPEN
- **CATEGORY:** EDITORIAL
- **APPROVING_ROLE:** RP
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RP»)
- **PROBLEM:** aceptar o inventario como PARTIAL ou encargar máis verificación.
- **ARCHITECTURE_LOCATIONS:** —
- **PRIMARY_SOURCES:** Inv. §7; RB; VTP.
- **SOURCE_EVIDENCE:**
  - **Actualización.** A tarefa t leu completas RB §2.4 e §4.1, VTP §5 e a Inv. §7 e §10–11.
  - Seguen sen ler, por ausencia, a Inv. 6.7 e a 6.3.1.
  - GOLD §3.1–3.3 e §4.4 non se reverificaron.
- **INTERPRETATION:** a alternativa (b) executouse en parte. Cambiaron clasificacións: N-28 (L460, L514) e F-D2.
- **ALTERNATIVES:**
  - (a) aceptar con PARTIAL;
  - (b) completar a verificación de GOLD §3–4 (as fontes 6.7 e 6.3.1 non se poden ler).
- **CONSEQUENCES:** (b) pode cambiar F-E6c–e.
- **DEPENDENCIES:** DN-8a; DN-8b
- **DEPENDENCY_NOTES:** Só para a parte da verificación que non se pode facer por ausencia das fontes.
- **BLOCKED_CLAIMS:** ningunha.
- **RECOMMENDED_RESOLUTION_ORDER:** B1.3.
- **PHASE0_NOTES:** **K-0a** (achado novo da Fase 0; PROPOSED_NOT_APPLIED): está OPEN, pero depende de DN-8a e DN-8b, que están NEEDS_SOURCE. Segundo §0.1 sería BLOCKED, salvo que esa dependencia parcial (só a parte imposible da verificación) se trate como condicional. Non se cambia.

#### F-E13 — L22: «indican procedencia» (N-05) — achado B
- **ID:** F-E13
- **STATUS:** READY_FOR_APPROVAL. **Non resolto.**
- **CATEGORY:** EDITORIAL
- **APPROVING_ROLE:** RP
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RP»)
- **PROBLEM:** a frase de L22 está contradita polo uso normativo das referencias á Inv.
- **ARCHITECTURE_LOCATIONS:** L22.
- **PRIMARY_SOURCES:** a propia Arq.; inventario N-05.
- **SOURCE_EVIDENCE:** as referencias á Inv. inclúen ND, UNS, CONTR e PTD (matriz M-01).
- **INTERPRETATION:** a frase é falsa no estado actual.
- **ALTERNATIVES:**
  - (a) reformular recoñecendo os tipos de referencia (texto PR-B), sen declarar autonomía;
  - (b) manter ata pechar todas as dependencias;
  - (c) retirar a frase.
- **CONSEQUENCES:** (b) mantén unha afirmación falsa mentres tanto.
- **DEPENDENCIES:** —
- **BLOCKED_CLAIMS:** L22.
- **RECOMMENDED_RESOLUTION_ORDER:** B1.1.

#### F-E14 — L13: «O detalle normativo segue nos documentos de orixe» (N-03)
- **ID:** F-E14
- **STATUS:** DEFERRED
- **CATEGORY:** EDITORIAL
- **APPROVING_ROLE:** RP
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RP»)
- **PROBLEM:** cando e como reformular L13.
- **ARCHITECTURE_LOCATIONS:** L13.
- **PRIMARY_SOURCES:** —
- **SOURCE_EVIDENCE:** matriz M-02 (FUND no estado actual).
- **INTERPRETATION:** a frase é **certa** mentres existan dependencias.
- **ALTERNATIVES:**
  - (a) mantela ata que non queden elementos ND, PTD, CONTR nin UNS;
  - (b) enumerar xa as dependencias restantes.
- **CONSEQUENCES:** (b) require mantemento.
- **DEPENDENCIES:** todas as entradas de B4.
- **BLOCKED_CLAIMS:** ningunha.
- **RECOMMENDED_RESOLUTION_ORDER:** B4.2 (ao final).

#### F-E15 — L559: atribución a GOLD (N-37) — achado C
- **ID:** F-E15
- **STATUS:** READY_FOR_APPROVAL. **Non resolto.**
- **CATEGORY:** EDITORIAL
- **APPROVING_ROLE:** RP
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RP»)
- **PROBLEM:** os cinco termos (`compiled_version_link`, `ESTABLISHED_BY_PROTOCOL`, `RETROSPECTIVELY_CONSISTENT`, `UNLINKED`, CompileRun) atribúense a GOLD.
- **ARCHITECTURE_LOCATIONS:** L559.
- **PRIMARY_SOURCES:** GOLD (documento enteiro); Inv. §6.1, §21.11, §22.1.
- **SOURCE_EVIDENCE:** EV-16: 0 aparicións en GOLD. Os cinco termos están só na Inv.
- **INTERPRETATION:** non se propón ningunha atribución nova.
- **ALTERNATIVES:** (a) retirar «GOLD-FULL e» (PR-C); (b) manter.
- **CONSEQUENCES:** (b) mantén unha atribución sen soporte.
- **DEPENDENCIES:** —
- **DEPENDENCY_NOTES:** S-2: a nota «a frase «sen cambios» da mesma liña vai en DN-2» non é unha dependencia.
- **BLOCKED_CLAIMS:** L559 (atribución).
- **RECOMMENDED_RESOLUTION_ORDER:** B1.1.

#### F-E16 — «paso 0 de F1-01 (illamento de `LIB-LAB`)» (N-21)
- **ID:** F-E16
- **STATUS:** READY_FOR_APPROVAL
- **CATEGORY:** EDITORIAL
- **APPROVING_ROLE:** RP
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RP»)
- **PROBLEM:** caracterización sen soporte literal.
- **ARCHITECTURE_LOCATIONS:** L300, L787.
- **PRIMARY_SOURCES:** Inv. §26.6, paso 0; D-F1-04.
- **SOURCE_EVIDENCE:** o paso 0 confirma D-F1-04 e que MBR-LAB-01 non cambiou.
- **INTERPRETATION:** «illamento» non é literal.
- **ALTERNATIVES:** (a) reformular; (b) manter; (c) retirar o paréntese.
- **CONSEQUENCES:** (a) e (c) eliminan a caracterización.
- **DEPENDENCIES:** —
- **BLOCKED_CLAIMS:** L300, L787.
- **RECOMMENDED_RESOLUTION_ORDER:** B1.1.

#### F-E17 — Definir `compiled_version_link` e `CompileRunId` (N-41, R-24, N-46) — achado D
- **ID:** F-E17
- **STATUS:** BLOCKED
- **CATEGORY:** NORMATIVE
- **APPROVING_ROLE:** RP
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RP»)
- **PROBLEM:** a Arq. non define a relación CompileRunId → UnitVersionId nin a entidade CompileRun.
- **ARCHITECTURE_LOCATIONS:** L559–565, L609, L631.
- **PRIMARY_SOURCES:** Inv. §6.1, §21.11, §22.1 (B-10).
- **SOURCE_EVIDENCE:**
  - EV-02, EV-03, EV-14.
  - Na fonte, `PARTIALLY_LINKED` e `DEPENDENCY_UNLINKED` son estados a nivel de CompileRun.
  - Non existe ningún estado de «ligazón provisional».
- **INTERPRETATION:** non se crea unha definición substitutiva; a proposta é a remisión PR-CVL.
- **ALTERNATIVES:** (a) definir en B5.8a; (b) definir en G0; (c) non definir.
- **CONSEQUENCES:** (a) ou (b) fan aplicables INV-SOC-4 e R-24; con (c) seguen dependentes.
- **DEPENDENCIES:** F-T4; F-X2; F-X9
- **DEPENDENCY_NOTES:** **ID-D9:** F-X9 engadiuna o mestre sen documentalo. Tipo: **lóxica** (definir ou non a ligazón depende da política de incorporación de F-X9). Non se retira. Forma o ciclo U2 con F-X9 (grafo Phase 0, §3).
- **BLOCKED_CLAIMS:** L559–565, INV-SOC-4.
- **RECOMMENDED_RESOLUTION_ORDER:** B4.1.

#### F-E18 — Condición completa de `ESTABLISHED_BY_PROTOCOL` (N-38, L563) — achado E
- **ID:** F-E18
- **STATUS:** BLOCKED
- **CATEGORY:** NORMATIVE
- **APPROVING_ROLE:** RP, despois de RT
- **ROLE_STATUS:** SHARED (fonte: rexistro anterior: «RP, despois de RT»)
- **PROBLEM:** L563 omite tres condicións da fonte:
  - o mesmo hash;
  - sen cambios rexistrados;
  - o carácter de «decisión de protocolo, non CE», con risco residual.
- **ARCHITECTURE_LOCATIONS:** L563.
- **PRIMARY_SOURCES:** Inv. §21.11.
- **SOURCE_EVIDENCE:** EV-02 (seis condicións).
- **INTERPRETATION:** «Só no laboratorio» é unha restrición da Arq., non da fonte (M-47).
- **ALTERNATIVES:**
  - (a) engadir as condicións omitidas (PR-E);
  - (b) manter a condición reducida.
- **CONSEQUENCES:** (b) deixa un estado cunha condición máis débil ca a da fonte.
- **DEPENDENCIES:** F-X2; F-X1a–e; DN-5; F-T4
- **DEPENDENCY_NOTES:** F-X2 e F-X1a–e determinan que hash usa a condición.
- **BLOCKED_CLAIMS:** L563.
- **RECOMMENDED_RESOLUTION_ORDER:** B2.3, despois de B3-H e B3-L.
- **PHASE0_NOTES:** **O-1b** (achado novo da Fase 0): depende de F-X1a–e, polo que tamén depende de F-X1c e F-X1e, diferidas a I-5. A auditoría non a listaba en O-1. Na orde Phase 0 só admite traballo preparatorio en B2.3 e péchase despois de F-X1e.

#### F-E21 — Síntese de KB-1..KB-5 para F1-01b (R-01)
- **ID:** F-E21
- **STATUS:** BLOCKED
- **CATEGORY:** NORMATIVE
- **APPROVING_ROLE:** RP
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RP»)
- **PROBLEM:** incluír as condicións KB na autonomización do alcance do PASS.
- **ARCHITECTURE_LOCATIONS:** L79.
- **PRIMARY_SOURCES:** Inv. §26.4.3.
- **SOURCE_EVIDENCE:** EV-06.
- **INTERPRETATION:** a aplicabilidade a PoC-T queda en F-X5.
- **ALTERNATIVES:** (a) incluír; (b) remitir; (c) agardar a D9.
- **CONSEQUENCES:** sen (a), R-01 depende da fonte para aplicar C-1.
- **DEPENDENCIES:** F-E1a, F-T4.
- **BLOCKED_CLAIMS:** L79.
- **RECOMMENDED_RESOLUTION_ORDER:** B2.3, xunto con F-E1a.

#### F-E22 — L11 e mencións á v0.1 (N-02)
- **ID:** F-E22
- **STATUS:** BLOCKED
- **CATEGORY:** EDITORIAL
- **APPROVING_ROLE:** RP
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RP»)
- **PROBLEM:** L11 contradí L779 mentres B9 da v0.1 siga declarada vixente.
- **ARCHITECTURE_LOCATIONS:** L11, L777–779.
- **PRIMARY_SOURCES:** —
- **SOURCE_EVIDENCE:** EV-22.
- **INTERPRETATION:** depende da alternativa escollida en F-D1/DN-1.
- **ALTERNATIVES:**
  - (a) manter L11 se B9 deixa de estar vixente (A-1 ou A-3);
  - (b) recoñecer a excepción se segue vixente (A-2).
- **CONSEQUENCES:** sen axuste, persiste a contradición.
- **DEPENDENCIES:** F-D1/DN-1.
- **BLOCKED_CLAIMS:** L11.
- **RECOMMENDED_RESOLUTION_ORDER:** B2.1, despois de F-D1/DN-1.
- **PHASE0_NOTES:** **K-1 (PROPOSED_NOT_APPLIED):** está BLOCKED por F-D1/DN-1, que está no **mesmo subbloque** B2.1. Segundo §0.1 sería OPEN. Non se cambia ata aclarar a regra de bloques (§0.6). Se ID-D3 se confirma forte, forma o ciclo {F-D1, F-E22}.

#### F-E23 — Definición de R-SQL-HEX (N-15)
- **ID:** F-E23
- **STATUS:** BLOCKED
- **CATEGORY:** EDITORIAL
- **APPROVING_ROLE:** RP
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RP»)
- **PROBLEM:** engadir unha definición breve na primeira mención.
- **ARCHITECTURE_LOCATIONS:** primeira mención en B3.
- **PRIMARY_SOURCES:** Inv. §26.2.
- **SOURCE_EVIDENCE:** Q4 (alias, RRN, SRCSEQ, SRCDAT, HEX(SRCDTA)).
- **INTERPRETATION:** paráfrase da Inv.
- **ALTERNATIVES:** (a) engadir; (b) non engadir.
- **CONSEQUENCES:** só aclara.
- **DEPENDENCIES:** F-T4.
- **BLOCKED_CLAIMS:** ningunha normativa.
- **RECOMMENDED_RESOLUTION_ORDER:** B4.1.

#### F-E24 — Definición de F1-01b (N-19)
- **ID:** F-E24
- **STATUS:** BLOCKED
- **CATEGORY:** EDITORIAL
- **APPROVING_ROLE:** RP
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RP»)
- **PROBLEM:** engadir «proba de bytes coñecidos sobre un membro de validación».
- **ARCHITECTURE_LOCATIONS:** primeira mención.
- **PRIMARY_SOURCES:** Inv. §26.4.
- **SOURCE_EVIDENCE:** EV-05.
- **INTERPRETATION:** paráfrase.
- **ALTERNATIVES:** (a) engadir; (b) non engadir.
- **CONSEQUENCES:** só aclara.
- **DEPENDENCIES:** F-T4.
- **BLOCKED_CLAIMS:** ningunha normativa.
- **RECOMMENDED_RESOLUTION_ORDER:** B4.1.

#### F-E25 — H-HEXDUMP en `RawArtifact` (N-34)
- **ID:** F-E25
- **STATUS:** READY_FOR_APPROVAL
- **CATEGORY:** EDITORIAL
- **APPROVING_ROLE:** RP
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RP»)
- **PROBLEM:** a Arq. presenta unha equivalencia como identidade do fonte.
- **ARCHITECTURE_LOCATIONS:** N-34.
- **PRIMARY_SOURCES:** Inv. §26.5.
- **SOURCE_EVIDENCE:** catro hashes distintos.
- **INTERPRETATION:** H-HEXDUMP é integridade do artefacto, non identidade do fonte.
- **ALTERNATIVES:** (a) reformular; (b) manter.
- **CONSEQUENCES:** só aclara.
- **DEPENDENCIES:** F-E11.
- **BLOCKED_CLAIMS:** ningunha.
- **RECOMMENDED_RESOLUTION_ORDER:** B1.2.

### 3.2 Técnicas (F-X)

#### F-X1a — D3.1: L = 0
- **ID:** F-X1a (fillo de F-X1)
- **STATUS:** OPEN
- **CATEGORY:** TECHNICAL
- **APPROVING_ROLE:** RT
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RT»; discrepancia DR-1: a cabeceira da matriz D1–D11 deixa todas as súas alternativas pendentes «da aprobación da responsable do proxecto» (RP))
- **PROBLEM:** comportamento de `HSB-FIXED-L` con lonxitude de rexistro 0.
- **ARCHITECTURE_LOCATIONS:** L470.
- **PRIMARY_SOURCES:** Inv. §26.5.1.
- **SOURCE_EVIDENCE:** a fonte non trata o caso.
- **INTERPRETATION:** lagoa da fonte.
- **ALTERNATIVES:**
  - (a) precondición L ≥ 1, con LENPREFIX provisional se L = 0;
  - (b) L = 0 é unha anomalía: sen H-SOURCE-BYTES e con diagnóstico;
  - (c) engadir N á entrada.
- **CONSEQUENCES:** (c) modifica a regra da fonte.
- **DEPENDENCIES:** F-X1b; F-X2; F-X1e
- **DEPENDENCY_NOTES:** **S-3 corrixido:** F-X1b e F-X2 son do bloque B3-H; F-X1e é do bloque B3-D (diferido a I-5). A auditoría propón cualificar F-X1e como dependencia de verificación (PC-3, non aplicada). Mentres tanto, **F-X1a só admite traballo preparatorio que non pecha a decisión ata F-X1e** (O-1).
- **BLOCKED_CLAIMS:** K-4; vectores.
- **RECOMMENDED_RESOLUTION_ORDER:** B3-H (preparatoria; péchase despois de F-X1e, B3-D).
- **PHASE0_NOTES:** Traballo preparatorio en B3-H; peche despois de F-X1e (B3-D, I-5).

#### F-X1b — D3.2: membro sen rexistros
- **ID:** F-X1b
- **STATUS:** OPEN
- **CATEGORY:** TECHNICAL
- **APPROVING_ROLE:** RT
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RT»; discrepancia DR-1: a cabeceira da matriz D1–D11 deixa todas as súas alternativas pendentes «da aprobación da responsable do proxecto» (RP))
- **PROBLEM:** que identidade ten un membro baleiro.
- **ARCHITECTURE_LOCATIONS:** L470.
- **PRIMARY_SOURCES:** Inv. §26.5.1, §26.7.2.
- **SOURCE_EVIDENCE:** escenarios de A2.
- **INTERPRETATION:** —
- **ALTERNATIVES:**
  - (a) A3 PASS, con hash dependente de L;
  - (b) A3 NOT_CHECKED e LENPREFIX provisional;
  - (c) sen identidade sen confirmación independente do reconto.
- **CONSEQUENCES:** (a) permite PASS vacuos.
- **DEPENDENCIES:** F-X1a; F-X1d; F-X2; F-X6b *(débil)*
- **DEPENDENCY_NOTES:** F-X6b débil: só o modo de documentar A2 (documentado na reconciliación anterior). A matriz D10c declara a dependencia inversa F-X6b → F-X1b (ID-D13).
- **BLOCKED_CLAIMS:** K-4.
- **RECOMMENDED_RESOLUTION_ORDER:** B3-H.

#### F-X1c — D3.3: formato do resultado
- **ID:** F-X1c
- **STATUS:** DEFERRED
- **CATEGORY:** TECHNICAL
- **APPROVING_ROLE:** RT
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RT»; discrepancia DR-1: a cabeceira da matriz D1–D11 deixa todas as súas alternativas pendentes «da aprobación da responsable do proxecto» (RP))
- **PROBLEM:** como se representan o valor e a regra.
- **ARCHITECTURE_LOCATIONS:** L470.
- **PRIMARY_SOURCES:** Inv. §26.5.1.
- **SOURCE_EVIDENCE:** a regra forma parte da entrada do hash.
- **INTERPRETATION:** —
- **ALTERNATIVES:**
  - (a) `HashValue` máis un campo de regra;
  - (b) cadea composta;
  - (c) sen definir ata I-5.
- **CONSEQUENCES:** diferible sen contradicións.
- **DEPENDENCIES:** F-X2.
- **BLOCKED_CLAIMS:** ningunha actual.
- **RECOMMENDED_RESOLUTION_ORDER:** B3-D (ao abrir I-5).

#### F-X1d — D3.4: entrada baleira e ausencia de entrada
- **ID:** F-X1d
- **STATUS:** OPEN
- **CATEGORY:** TECHNICAL
- **APPROVING_ROLE:** RT
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RT»; discrepancia DR-1: a cabeceira da matriz D1–D11 deixa todas as súas alternativas pendentes «da aprobación da responsable do proxecto» (RP))
- **PROBLEM:** se un resultado de 0 filas se acepta como membro baleiro.
- **ARCHITECTURE_LOCATIONS:** L470.
- **PRIMARY_SOURCES:** Inv. §26.7.2.
- **SOURCE_EVIDENCE:** A2 (E1, E2).
- **INTERPRETATION:** —
- **ALTERNATIVES:** (a) exixir A2; (b) aceptar con diagnóstico.
- **CONSEQUENCES:** (a) coincide co criterio de A2.
- **DEPENDENCIES:** F-X1b; F-X6b *(débil)*
- **DEPENDENCY_NOTES:** F-X6b débil: só o modo de documentar A2. Ver ID-D13.
- **BLOCKED_CLAIMS:** K-4.
- **RECOMMENDED_RESOLUTION_ORDER:** B3-H (primeira do bloque).

#### F-X1e — Vectores HSB
- **ID:** F-X1e
- **STATUS:** DEFERRED
- **CATEGORY:** TECHNICAL
- **APPROVING_ROLE:** RT
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RT»; discrepancia DR-1: a cabeceira da matriz D1–D11 deixa todas as súas alternativas pendentes «da aprobación da responsable do proxecto» (RP))
- **PROBLEM:** crear e aprobar os vectores e os resultados esperados.
- **ARCHITECTURE_LOCATIONS:** L427, L813 (texto en BE-C4 e BE-C5).
- **PRIMARY_SOURCES:** Inv. §26.5.1 (só requisitos).
- **SOURCE_EVIDENCE:**
  - EV-08;
  - os vectores non existen en ningunha fonte nin en ningunha rama;
  - os resultados esperados tampouco.
- **INTERPRETATION:** **non hai vectores implementados nin resultados aprobados.**
- **ALTERNATIVES:**
  - (a) crealos despois de F-X1a–d e F-X2;
  - (b) crear xa os casos non afectados;
  - (c) non crealos.
- **CONSEQUENCES:** sen vectores, `ENCODING_UNVALIDATED` aplícase sempre.
- **DEPENDENCIES:** F-X1a–d, F-X2.
- **BLOCKED_CLAIMS:** I-5 (criterio de saída); F-E5b.
- **RECOMMENDED_RESOLUTION_ORDER:** B3-D.

#### F-X2 — D4: significado de `HSB-LENPREFIX-U32BE`
- **ID:** F-X2
- **STATUS:** OPEN. **D4 segue aberta.**
- **CATEGORY:** TECHNICAL
- **APPROVING_ROLE:** RT
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RT»; discrepancia DR-1: a cabeceira da matriz D1–D11 deixa todas as súas alternativas pendentes «da aprobación da responsable do proxecto» (RP))
- **PROBLEM:** LENPREFIX produce unha UnitVersionId provisional (I-A) ou un valor auxiliar de SourceCapture (I-B)?
- **ARCHITECTURE_LOCATIONS:** L470, L471.
- **PRIMARY_SOURCES:** Inv. §22.1 (B-10), §26.5, §26.5.1, §26.7.7.
- **SOURCE_EVIDENCE:**
  - EV-08: «Non crea unha UnitVersionId definitiva»;
  - EV-03: mesmos bytes → mesma UnitVersionId;
  - **dato novo** (EV-12): ACCEPTED exixe A3 = PASS e só ACCEPTED crea UnitVersionId. Como LENPREFIX se aplica con A3 NOT_CHECKED ou FAIL, **no fluxo F1-01a LENPREFIX nunca chega a ACCEPTED**.
- **INTERPRETATION:**
  - O dato novo debilita I-A **só dentro de F1-01a**: nese fluxo non nace ningunha UnitVersionId con LENPREFIX.
  - **Non resolve a cuestión xeral.** Fóra de F1-01a, por exemplo en SISTEMA-APP ou noutras rutas, a fonte non fixa se LENPREFIX pode producir UnitVersionId. A redacción de §26.5.1 («a identidade queda como…») segue admitindo I-A.
  - A matriz D4 recomendaba I-B. Esa recomendación non está aprobada.
- **ALTERNATIVES:**
  - I-A: UnitVersionId provisional;
  - I-B: atributo de SourceCapture;
  - I-A′: espazo de identificadores separado.
- **CONSEQUENCES:**
  - I-A contradí §22.1 B-10, salvo que os provisionais queden excluídos da regra;
  - I-B obriga a reformular L471.
- **DEPENDENCIES:** F-X1a; F-X1b; F-X1c; F-X4; F-X5
- **DEPENDENCY_NOTES:** F-X1a e F-X1b (B3-H) e F-X1c (B3-D); F-X4 e F-X5 son do bloque B3-V, previo (matriz D11.4). F-X1c: «onde se garda a regra» (matriz D4); a auditoría propón cualificala como dependencia de representación (PC-3, non aplicada).
- **BLOCKED_CLAIMS:**
  - L470–471;
  - R-07 (CONTRADICTION);
  - F-X8/DN-4, F-E6a, F-E17, F-E18, F-X9.
- **RECOMMENDED_RESOLUTION_ORDER:** B3-H (despois de F-X1d, F-X1a e F-X1b).

#### F-X3a — D5: `TIME_BASE_UNVERIFIED` e `TIMESTAMP_NOT_COMPARABLE`
- **ID:** F-X3a (fillo de F-X3)
- **STATUS:** OPEN
- **CATEGORY:** TECHNICAL
- **APPROVING_ROLE:** RT
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RT»; discrepancia DR-1: a cabeceira da matriz D1–D11 deixa todas as súas alternativas pendentes «da aprobación da responsable do proxecto» (RP))
- **PROBLEM:** relación entre os dous estados.
- **ARCHITECTURE_LOCATIONS:** L575.
- **PRIMARY_SOURCES:** Inv. §26.7.5.
- **SOURCE_EVIDENCE:** EV-10. A falta dunha das datas é NO_VALUE na fonte.
- **INTERPRETATION:** —
- **ALTERNATIVES:**
  - (a) independentes;
  - (b) derivación explícita;
  - (c) derivación con motivo;
  - (d) estados novos.
- **CONSEQUENCES:** afecta a R-12, R-13 e N-45.
- **DEPENDENCIES:** F-X3b; F-X3c; F-X6a *(débil)*
- **DEPENDENCY_NOTES:** **ID-D1:** o rexistro anterior incluía F-X6a, e a matriz D5 tamén («D10a (como se traduce T_C)»). O mestre eliminouna sen documentalo. **Restáurase como débil, con fonte:** a matriz D11.1 sitúa D10a(b) despois de D5–D7, e D11.2 inclúe D10a(b) entre as decisións que «poden quedar pendentes sen bloquear o resto». A dependencia inversa F-X6a → F-X3a–c segue sendo forte.
- **BLOCKED_CLAIMS:** L575.
- **RECOMMENDED_RESOLUTION_ORDER:** B3-T (primeira).

#### F-X3b — D6: igualdade en `DECLARED_SOURCE_TIMESTAMP_MATCH` (R-12)
- **ID:** F-X3b
- **STATUS:** OPEN
- **CATEGORY:** TECHNICAL
- **APPROVING_ROLE:** RT
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RT»; discrepancia DR-1: a cabeceira da matriz D1–D11 deixa todas as súas alternativas pendentes «da aprobación da responsable do proxecto» (RP))
- **PROBLEM:** que significa «coincide».
- **ARCHITECTURE_LOCATIONS:** L573, L575.
- **PRIMARY_SOURCES:** Inv. §26.7.5.
- **SOURCE_EVIDENCE:** EV-10: CT-1..CT-4 producen BEFORE ou NOT_BEFORE baixo base temporal verificada. «un valor igual non permite ordenalos».
- **INTERPRETATION (corrección R-12):**
  - CT-1..CT-4 **permiten ordenar** datas en certas condicións;
  - **non demostran igualdade**;
  - a comprobación de base temporal **non** é unha proba de igualdade;
  - a marxe das CT está deseñada para A6b, non para comparar con catálogo;
  - a Arq. (L575) só pode usar as CT para a condición de base temporal.
- **ALTERNATIVES:**
  - (a) igualdade, semántica documentada e representación común;
  - (b) igualdade e semántica documentada;
  - (c) retirar MATCH;
  - (d) tolerancia.
- **CONSEQUENCES:** ningunha alternativa pode apoiarse nas CT para a igualdade.
- **DEPENDENCIES:** F-X3a; F-X3c; F-X6a *(débil)*
- **DEPENDENCY_NOTES:** **ID-D2:** o rexistro anterior incluía F-X6a, e a matriz D6 tamén («D5, D7, D10a»). Restáurase como débil coa mesma fonte ca ID-D1 (matriz D11.1 e D11.2).
- **BLOCKED_CLAIMS:** L573 (MATCH); INV-SOC-3.
- **RECOMMENDED_RESOLUTION_ORDER:** B3-T.

#### F-X3c — D7: data do membro anterior á rexistrada no obxecto
- **ID:** F-X3c
- **STATUS:** OPEN
- **CATEGORY:** TECHNICAL
- **APPROVING_ROLE:** RT
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RT»; discrepancia DR-1: a cabeceira da matriz D1–D11 deixa todas as súas alternativas pendentes «da aprobación da responsable do proxecto» (RP))
- **PROBLEM:** B5.8b non ten estado para este caso.
- **ARCHITECTURE_LOCATIONS:** L573–576.
- **PRIMARY_SOURCES:** —
- **SOURCE_EVIDENCE:** non hai fonte.
- **INTERPRETATION:** lagoa da Arq.
- **ALTERNATIVES:**
  - (a) `TIMESTAMP_NOT_COMPARABLE`;
  - (b) o mesmo, con diagnóstico;
  - (c) estado novo.
- **CONSEQUENCES:** afecta a B5.8b.
- **DEPENDENCIES:** F-X3a; F-X3b
- **BLOCKED_CLAIMS:** B5.8b completa.
- **RECOMMENDED_RESOLUTION_ORDER:** B3-T.

#### F-X4 — D8: resultados parciais de C-1/C-4
- **ID:** F-X4
- **STATUS:** OPEN
- **CATEGORY:** TECHNICAL
- **APPROVING_ROLE:** RT
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RT»; discrepancia DR-1: a cabeceira da matriz D1–D11 deixa todas as súas alternativas pendentes «da aprobación da responsable do proxecto» (RP))
- **PROBLEM:** efecto dun PARTIALLY_CHECKED.
- **ARCHITECTURE_LOCATIONS:** L79 (frase do parcial), B5.3.
- **PRIMARY_SOURCES:** Inv. §26.4.5.
- **SOURCE_EVIDENCE:** EV-07: a fonte di literalmente que é «unha decisión aberta».
- **INTERPRETATION:** —
- **ALTERNATIVES:** (A) estrita; (B) graduada; (C) só para ordenar candidatos.
- **CONSEQUENCES:** condiciona F-E1a.
- **DEPENDENCIES:** F-X5; F-X2 *(débil)*
- **DEPENDENCY_NOTES:** **ID-D5:** no rexistro anterior non tiña marca de debilidade. **Fonte do debilitamento:** a matriz D11.1 só debuxa D8 ──► D4 (D4 depende de D8); D11.4 ordena o bloque V antes do H («Fixa que significa «validado» antes de tocar a identidade»); e a fila D4 indica que `CAPTURE_METHOD_UNVALIDATED` vai sobre `UnitVersionId` nas dúas lecturas. A relación con F-X2 é de localización do estado, non de contido. O mestre só o explicaba no grafo (C6); a Fase 0 documéntao na entrada.
- **BLOCKED_CLAIMS:** L79 (efecto do parcial).
- **RECOMMENDED_RESOLUTION_ORDER:** B3-V (primeira).

#### F-X5 — D9: «validado» e «C-1/C-4 ou K-2/K-4»
- **ID:** F-X5
- **STATUS:** OPEN
- **CATEGORY:** TECHNICAL
- **APPROVING_ROLE:** RT
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RT»; discrepancia DR-1: a cabeceira da matriz D1–D11 deixa todas as súas alternativas pendentes «da aprobación da responsable do proxecto» (RP))
- **PROBLEM:** a equivalencia de B5.3 (L478).
- **ARCHITECTURE_LOCATIONS:** L478, L269, L271, I-5.
- **PRIMARY_SOURCES:** Inv. §26.4.3, §26.4.5.
- **SOURCE_EVIDENCE:** ningunha K cobre C-4 (revisión técnica P-5).
- **INTERPRETATION:** —
- **ALTERNATIVES:**
  - (a) reformular por dimensións;
  - (b) criterio de orde en PoC-T;
  - (c) só F1-01b valida.
- **CONSEQUENCES:** afecta a R-05, R-09, N-25 e F-E4a.
- **DEPENDENCIES:** F-X4; F-X12 *(débil sen xustificar)*
- **DEPENDENCY_NOTES:** **ID-D6:** o rexistro anterior dicía «F-X4, F-X12», sen marca de debilidade. O mestre debilitouna sen xustificación escrita, e a matriz D9 non trata F-X12 (entrada nova do rexistro anterior). **Non hai fonte documental do debilitamento.** A Fase 0 restaura a relación e trátaa como forte para ciclos e orde. A restauración formal como forte é PROPOSED_NOT_APPLIED (consecuencias en PHASE0_NOTES).
- **BLOCKED_CLAIMS:** L478.
- **RECOMMENDED_RESOLUTION_ORDER:** B3-V.
- **PHASE0_NOTES:** **Consecuencias da restauración de ID-D6** (calculadas coa regra §0.1, non aplicadas):<br>• **forte sen K-4:** F-X5 pasaría a BLOCKED (depende de F-X12, BLOCKED) e, en cascada, F-X4, F-X2, F-X1a, F-X1b, F-X1d, F-X8/DN-4 e F-X11;<br>• **forte con K-4** (F-X12 OPEN): sen cambios de estado; ciclo C3 = {F-X4, F-X5, F-X12}, decidido conxuntamente en B3-V;<br>• **débil confirmada por RT** (tipo D: só a redacción da equivalencia de B5.3): o ciclo redúcese a {F-X4, F-X5}.

#### F-X6a — D10a: adaptación de CT-1..CT-4
- **ID:** F-X6a (fillo de F-X6)
- **STATUS:** OPEN
- **CATEGORY:** TECHNICAL
- **APPROVING_ROLE:** RT
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RT»; discrepancia DR-1: a cabeceira da matriz D1–D11 deixa todas as súas alternativas pendentes «da aprobación da responsable do proxecto» (RP))
- **PROBLEM:** como se trasladan as CT a outros pares de datas.
- **ARCHITECTURE_LOCATIONS:** L575, L619; BOR R8.
- **PRIMARY_SOURCES:** Inv. §26.7.5.
- **SOURCE_EVIDENCE:** EV-10.
- **INTERPRETATION:** a xeneralización é da Arq., non da fonte.
- **ALTERNATIVES:** (a) fidelidade á fonte, con nota; (b) abstracción con papeis.
- **CONSEQUENCES:** afecta a R-11, R-13 e F-X17.
- **DEPENDENCIES:** F-X3a–c.
- **BLOCKED_CLAIMS:** L619.
- **RECOMMENDED_RESOLUTION_ORDER:** B3-T (despois de D5–D7).
- **PHASE0_NOTES:** **Dúas dimensións** (auditoría §4.3, C4): (a) fidelidade da redacción de CT no BOR; (b) xeneralización na Arq. Ver F-X6a(a) e F-X6a(b), **provisionais**, en §3.7. Non se subdivide sen autorización.

#### F-X6b — D10c: A2
- **ID:** F-X6b
- **STATUS:** BLOCKED
- **CATEGORY:** MIXED (TECHNICAL e PUBLICATION)
- **APPROVING_ROLE:** RT (TD decide a dependencia F-T2, non esta entrada)
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «RT. TD por F-T2»; discrepancia DR-1: a cabeceira da matriz D1–D11 deixa todas as súas alternativas pendentes «da aprobación da responsable do proxecto» (RP))
- **PROBLEM:** como se recolle A2 fóra da fonte.
- **ARCHITECTURE_LOCATIONS:** BOR; L564 indirectamente.
- **PRIMARY_SOURCES:** Inv. §26.7.2.
- **SOURCE_EVIDENCE:** escenarios E1–E4.
- **INTERPRETATION:** **ciclo detectado.** F-X6b depende de F-T2, e F-T2 depende de D10a–c (ver o grafo).
- **ALTERNATIVES:** (b) incluír §26.7.2 saneada; (c) declarar que non é implementable sen a fonte.
- **CONSEQUENCES:** afecta á documentación de F-X1b e F-X1d.
- **DEPENDENCIES:** F-T2; F-X1b; F-X1d
- **DEPENDENCY_NOTES:** **ID-D13** (achado novo da Fase 0): a matriz D10c («Dependencias: D3.2 e D3.4 (A2)») e D11.2 («D10c(b/c) (de D3.2 e D3.4)») declaran que A2 depende de F-X1b e F-X1d. Ningún rexistro anterior a recollía; engádese. F-T2: ciclo C5. A matriz D10c precisa que a escolla entre (b) e (c) «depende do alcance que se queira dar ao BOR» e que «A distribución do BOR trátase noutro proceso». Ver PROPOSAL-A e PROPOSAL-B (§3.7).
- **BLOCKED_CLAIMS:** implementabilidade pública de RETROSPECTIVELY_CONSISTENT.
- **RECOMMENDED_RESOLUTION_ORDER:** B5.2/B3-L, rompendo o ciclo como indica o grafo.
- **PHASE0_NOTES:** **K-3 (PROPOSED_NOT_APPLIED, condicionado á separación do BOR):** dependería de PROPOSAL-A, F-X1b e F-X1d. **Corrección á auditoría:** por ID-D13, seguiría BLOCKED mentres F-X1b e F-X1d (B3-H) estean sen decidir; non pasaría directamente a OPEN. Categoría condicionada: EDITORIAL ou MIXED, segundo se o contido de A2 require fixar D3.2/D3.4 (sen determinar).

#### F-X6c — D10c: A4
- **ID:** F-X6c
- **STATUS:** BLOCKED
- **CATEGORY:** MIXED (TECHNICAL e PUBLICATION)
- **APPROVING_ROLE:** RT e TD
- **ROLE_STATUS:** SHARED (fonte: rexistro anterior: «RT. TD.»; discrepancia DR-1: a cabeceira da matriz D1–D11 deixa todas as súas alternativas pendentes «da aprobación da responsable do proxecto» (RP))
- **PROBLEM:** como se recolle A4.
- **ARCHITECTURE_LOCATIONS:** BOR; K-4 (L271).
- **PRIMARY_SOURCES:** Inv. §26.7.4.
- **SOURCE_EVIDENCE:** EV-09 (R1, R1′, R2, R3, R4).
- **INTERPRETATION:** calquera resumo de A4 debe incluír R1′. A revisión D10c xa o listaba como condición omitida no BOR.
- **ALTERNATIVES:** (b) ou (c), como en F-X6b.
- **CONSEQUENCES:** afecta a F-X12.
- **DEPENDENCIES:** F-T2
- **DEPENDENCY_NOTES:** Ciclo C5. Ver F-X6b e §3.7.
- **BLOCKED_CLAIMS:** K-4.
- **RECOMMENDED_RESOLUTION_ORDER:** B5.2/B3-L, como F-X6b (S-4 corrixido: antes só dicía «como F-X6b», sen código).
- **PHASE0_NOTES:** **K-3 (PROPOSED_NOT_APPLIED, condicionado á separación do BOR):** dependería só de PROPOSAL-A: OPEN e EDITORIAL (contido do BOR).

#### F-X7 — Intención de B5.7 respecto de GOLD 4.4 (R-20)
- **ID:** F-X7
- **STATUS:** OPEN
- **CATEGORY:** TECHNICAL
- **APPROVING_ROLE:** RT
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RT»)
- **PROBLEM:** saber se a Arq. busca aliñamento semántico co vocabulario de GOLD 4.4 ou só comparte os nomes.
- **ARCHITECTURE_LOCATIONS:** L546–547, L608.
- **PRIMARY_SOURCES:** GOLD §4.4; RB §2.4.
- **SOURCE_EVIDENCE:** L546 e L608 declaran a separación.
- **INTERPRETATION:** —
- **ALTERNATIVES:** (a) só nomes; (b) aliñamento semántico.
- **CONSEQUENCES:** (b) cambia o modelo.
- **DEPENDENCIES:** —
- **BLOCKED_CLAIMS:** L547.
- **RECOMMENDED_RESOLUTION_ORDER:** B3-M.

#### F-X8 / DN-4 — Que é «identidade non provisional» en INV-EV-3 (N-47) — achado F
- **ID:** F-X8 (alias DN-4; entrada fusionada)
- **STATUS:** OPEN. **Non resolto.**
- **CATEGORY:** TECHNICAL
- **APPROVING_ROLE:** RT
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior (F-X8): «Aproba: RT». DN-4 (revisión §10.2) non indica rol aprobador)
- **EVIDENCE_PROVIDER:** AU, se se produce a «posible aclaración da Inv.» (DN-4)
- **ORIGINAL_FORMULATIONS:** F-X8 (rexistro anterior): «cales dos estados de L471 contan como provisionais para INV-EV-3?». DN-4 (revisión §10.2): «Que son «estados de identidade non provisionais» para INV-EV-3 (F-i / F-ii)». As dúas preguntas coinciden; as alternativas sepáranse por procedencia.
- **PROBLEM:** INV-EV-3 exixe PRIMARY_PRESERVED para «estados de identidade non provisionais», pero ningunha fonte define cales son.
- **ARCHITECTURE_LOCATIONS:** L648, L471.
- **PRIMARY_SOURCES:** Inv. §26.5.1.
- **SOURCE_EVIDENCE:** EV-08: «Só a regra `HSB-FIXED-L` pode producir unha identidade non provisional». A fonte non ofrece ningún catálogo de estados.
- **INTERPRETATION:** non se crea un catálogo. As tres marcas de L471 son marcas de limitación.
- **ALTERNATIVES (separadas por procedencia; corrección Phase 0, PC-8):**
  - **De F-X8 (rexistro anterior):**
    - (a) só `PROVISIONAL_LENGTH_UNKNOWN` conta como provisional;
    - (b) os tres estados de L471 contan como provisionais;
    - (c) `PROVISIONAL_LENGTH_UNKNOWN` e `ENCODING_UNVALIDATED`, pero non `CAPTURE_METHOD_UNVALIDATED`.
  - **De DN-4 (revisión de evidencia §5.F):**
    - F-i: non provisional = `UnitVersionId` calculada con `HSB-FIXED-L` (lectura literal de §26.5.1);
    - F-ii: a mesma condición e, ademais, sen `CAPTURE_METHOD_UNVALIDATED` nin `ENCODING_UNVALIDATED`.
  - **Correspondencia:** F-i ≡ F-X8 (a); F-ii ≡ F-X8 (b). **F-X8 (c) é só de F-X8:** DN-4 non a formulou.
  - **Erro corrixido:** o mestre chamaba «F-ii-1» a F-X8 (c) e «F-ii-2» a F-X8 (b), polo que atribuía a DN-4 unha alternativa que non formulou.
- **CONSEQUENCES:**
  - (b) ≡ F-ii: INV-EV-3 non se aplicaría nunca a SISTEMA-APP, porque as súas capturas conservan UNVALIDATED (rexistro anterior);
  - (a) ≡ F-i: exixiría evidencia primaria a identidades con método non validado (rexistro anterior);
  - (c): as fontes non lle formulan consecuencias propias;
  - ningunha das ampliacións respecto de (a) se pode demostrar coa fonte (revisión §5.F).
- **DEPENDENCIES:** F-X2
- **DEPENDENCY_NOTES:** **Recuperada de DN-4** (revisión §10.2, «Depende de: D4; posible aclaración da Inv.»): a posible aclaración da Inv. por AU. Non é unha condición: é unha fonte de evidencia posible. Non bloquea.
- **BLOCKED_CLAIMS:** L648 (INV-EV-3).
- **RECOMMENDED_RESOLUTION_ORDER:** B3-H (despois de F-X2).

#### F-X9 — Alcance da incorporación por referencia (N-27, N-30, N-44, N-51) — achado D
- **ID:** F-X9
- **STATUS:** BLOCKED
- **CATEGORY:** NORMATIVE (cambia o alcance normativo da Arq.)
- **APPROVING_ROLE:** RT
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RT». Ver K-10: o mestre cambiou a entrada do grupo «Técnicas» á categoría NORMATIVE sen documentalo; non consta se o cambio de categoría altera o rol)
- **PROBLEM:** que regras de GOLD §2 e da Inv. §21–22 forman parte da Arq.
- **ARCHITECTURE_LOCATIONS:** L437, L464, L559, L603, L610, L781, L852.
- **PRIMARY_SOURCES:** GOLD §2; Inv. §6.1, §21–22, §26.5.1.
- **SOURCE_EVIDENCE:** a Arq. omite:
  - CompileRunId;
  - `PARTIALLY_LINKED` e `DEPENDENCY_UNLINKED`;
  - a captura de copias;
  - `CONTROL_OF`;
  - «mesmos bytes → mesma UnitVersionId»;
  - que só `HSB-FIXED-L` dá identidade non provisional;
  - `HEX_DECODE_ERROR`;
  - a non comparación de hashes entre regras;
  - a ruta de stream file.

  Ver EV-03, EV-08 e EV-15.
- **INTERPRETATION:** as omisións non son contradicións textuais, pero cambian o comportamento de quen só teña a Arq.
- **ALTERNATIVES:**
  - (a) incorporación total por referencia (estado actual);
  - (b) só o reproducido;
  - (c) lista explícita de conceptos incorporados.
- **CONSEQUENCES:**
  - (a) impide a autonomía;
  - (b) e (c) cambian a decisión 1 da v0.3 (L852).
- **DEPENDENCIES:** F-X2, F-E17, F-T1, F-T4.
- **BLOCKED_CLAIMS:** L464 e L559 («sen cambios»); L852.
- **RECOMMENDED_RESOLUTION_ORDER:** B4.1.
- **PHASE0_NOTES:** **K-10:** o rexistro anterior incluíaa nas «Técnicas» (aproba RT); o mestre clasificouna NORMATIVE sen documentalo. Mantense NORMATIVE (categoría actual) e o rol RT do rexistro anterior.

#### F-X10 — `UNLINKED` con evidencia insuficiente (N-39)
- **ID:** F-X10
- **STATUS:** BLOCKED
- **CATEGORY:** TECHNICAL
- **APPROVING_ROLE:** RT
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RT»)
- **PROBLEM:** que estado ten unha ligazón con evidencia que non cumpre §26.7.6.
- **ARCHITECTURE_LOCATIONS:** L565.
- **PRIMARY_SOURCES:** Inv. §21.11, §26.7.6.
- **SOURCE_EVIDENCE:** EV-11: «en calquera outro caso… UNLINKED».
- **INTERPRETATION:** o efecto existe na fonte; a definición «Sen evidencia» é máis estreita.
- **ALTERNATIVES:**
  - (a) redefinir UNLINKED;
  - (b) estado novo;
  - (c) manter a lagoa.
- **CONSEQUENCES:** (c) mantén a lagoa.
- **DEPENDENCIES:** F-X16.
- **BLOCKED_CLAIMS:** L565.
- **RECOMMENDED_RESOLUTION_ORDER:** B3-L.
- **PHASE0_NOTES:** Ciclo U3 con F-X16 (non listado no grafo anterior).

#### F-X11 — K-3, H-RECORD-IMAGE e `SRCSEQ`/`SRCDAT` (N-18)
- **ID:** F-X11
- **STATUS:** OPEN
- **CATEGORY:** TECHNICAL
- **APPROVING_ROLE:** RT
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RT»)
- **PROBLEM:** uso de H-RECORD-IMAGE, obrigatoriedade de K-3 e exclusión de `SRCSEQ` e `SRCDAT` do hash.
- **ARCHITECTURE_LOCATIONS:** L270, L470.
- **PRIMARY_SOURCES:** Inv. §22.1.1, §26.5; GOLD §2.1.
- **SOURCE_EVIDENCE:**
  - EV-04: H-RECORD-IMAGE non se obtén co método actual;
  - EV-15: R1 = bytes de SRCDTA.
- **INTERPRETATION:** **a exclusión mantense aberta**, como exixe o encargo anterior (BE-C6).
- **ALTERNATIVES:**
  - H-RECORD-IMAGE: (a) asignarlle un uso; (b) K-3 desexable;
  - exclusión: (i) excluídos; (ii) aberta.
- **CONSEQUENCES:** condiciona o hash.
- **DEPENDENCIES:** F-X1a–e; F-X2; BE-C6
- **DEPENDENCY_NOTES:** Depende de F-X1e (diferida a I-5): **F-X11 só admite traballo preparatorio que non pecha a decisión ata F-X1e** (O-1).
- **BLOCKED_CLAIMS:** K-3.
- **RECOMMENDED_RESOLUTION_ORDER:** B3-H (preparatoria; péchase despois de F-X1e, B3-D).
- **PHASE0_NOTES:** Traballo preparatorio en B3-H; peche despois de F-X1e (B3-D, I-5). **K-0b** (achado novo da Fase 0; PROPOSED_NOT_APPLIED): está OPEN, pero depende de BE-C6 (B1.1), que está sen decidir e é doutro bloque. Segundo §0.1 sería BLOCKED con calquera das dúas lecturas de «bloque». Non se cambia.

#### F-X12 — Condición de estabilidade en K-4 (R-06) — corrixida
- **ID:** F-X12
- **STATUS:** BLOCKED
- **CATEGORY:** TECHNICAL
- **APPROVING_ROLE:** RT
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RT»)
- **PROBLEM:** K-4 só exixe dúas lecturas co mesmo hash. Ponse en dúbida se debe incorporar algunha condición de estabilidade do metadato.
- **ARCHITECTURE_LOCATIONS:** L271.
- **PRIMARY_SOURCES:** Inv. §26.7.4, §26.7.5, §26.7.7, §26.4.3.
- **SOURCE_EVIDENCE (EV-09, EV-10, EV-12):**
  - **Condicións que permiten A4 = PASS:**
    - R1: hashes iguais e A6a STABLE;
    - **R1′: hashes iguais e A6a NOT_CHECKED, con nota `CHANGE_CONTROL_ABSENT`**.
  - **Condicións que fan A4 distinto de PASS:**
    - R2: hashes distintos → FAIL;
    - R3: A6a CHANGE_OBSERVED → intento invalidado;
    - R4: tres intentos invalidados → BLOCKED.
  - **Onde a fonte exixe A6a STABLE:**
    - R1 (PASS sen nota);
    - A6b, que só compara valores de fontes con A6a STABLE.
  - KB-3 usa o «mesmo método ca A6a» e, se non se pode comprobar, deixa C-1 e C-4 NOT_CHECKED.
  - ACCEPTED admite A6a STABLE ou NOT_CHECKED.
- **INTERPRETATION:**
  - **Retírase a formulación anterior** de que A4 exixe A6a STABLE: A4 pode ser PASS sen STABLE (R1′).
  - **O que non se pode trasladar:**
    - a exixencia de STABLE de A6b e de R1 non se estende a A4 en xeral;
    - o PASS de R1′ non equivale a «sen cambios rexistrados», condición de ESTABLISHED (ver DN-5);
    - a nota `CHANGE_CONTROL_ABSENT` non se pode omitir ao resumir A4.
- **ALTERNATIVES:**
  - (a) K-4 incorpora a condición de R1 (STABLE) como requisito, o que sería máis estrito ca A4;
  - (a′) K-4 reproduce A4 completo: R1, R1′ con nota e R2–R4;
  - (b) K-4 só como determinismo;
  - (c) remitir a F-X6c.
- **CONSEQUENCES:**
  - (a) exixe a PoC-T máis do que exixe a fonte para F1-01a;
  - (b) non detecta un cambio con reversión entre lecturas;
  - (a′) é fiel pero require decidir como se documenta A4 (F-X6c).
- **DEPENDENCIES:** F-X6c; F-X5
- **DEPENDENCY_NOTES:** S-2: retírase a nota «(BLOCKED, ciclo con F-T2)» do campo. F-X6c está BLOCKED polo ciclo C5. A dependencia de F-X6c afecta á alternativa (c) e á documentación de (a′); a auditoría propón tratala como documental (K-4, non aplicada).
- **BLOCKED_CLAIMS:** K-4 (L271).
- **RECOMMENDED_RESOLUTION_ORDER:** B3-V, unha vez roto o ciclo F-T2 ↔ F-X6c.
- **PHASE0_NOTES:** **K-4 (PROPOSED_NOT_APPLIED):** OPEN, porque a dependencia de F-X6c só afecta á documentación de A4. As alternativas (a) e (b) non dependen do BOR; (a′) depende del só na redacción; (c) si depende.

#### F-X13 — UnitId sen ruta de stream file (N-31) — achado D
- **ID:** F-X13
- **STATUS:** OPEN
- **CATEGORY:** TECHNICAL
- **APPROVING_ROLE:** RT
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RT»)
- **PROBLEM:** saber se a omisión é intencionada.
- **ARCHITECTURE_LOCATIONS:** L468.
- **PRIMARY_SOURCES:** GOLD §2.2.
- **SOURCE_EVIDENCE:** EV-15.
- **INTERPRETATION:** B4.11 exclúe o IFS fóra de QSYS.LIB, o que fai plausible unha restrición intencionada. Non está declarada.
- **ALTERNATIVES:**
  - (a) declarala como restrición de alcance;
  - (b) engadir a ruta (PR-D2b).
- **CONSEQUENCES:** (b) amplía o modelo a fontes IFS.
- **DEPENDENCIES:** —
- **BLOCKED_CLAIMS:** L464 («sen cambios»), respecto de UnitId.
- **RECOMMENDED_RESOLUTION_ORDER:** B3-M.

#### F-X14 — Criterio do parser (D-05) (N-16)
- **ID:** F-X14
- **STATUS:** BLOCKED
- **CATEGORY:** TECHNICAL
- **APPROVING_ROLE:** RT
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RT»)
- **PROBLEM:** a decisión de parser delégase na PoC da Inv.
- **ARCHITECTURE_LOCATIONS:** referencias a D-05 e á PoC de parsers.
- **PRIMARY_SOURCES:** Inv. §1, D-EXP-01, §7, §7.2.1, §7.3, §10.1–10.2, §11; GOLD (cabeceira); **Inv. 6.7 §8.2 (ausente)**.
- **SOURCE_EVIDENCE:**
  - Inv. §10.1: a selección é provisional «segundo 6.7 §8.2», só despois de re-xustificar os limiares;
  - §10.2: criterio cualitativo, sen limiares en porcentaxe.
- **INTERPRETATION:** o criterio completo non se pode recuperar sen a 6.7.
- **ALTERNATIVES:**
  - (a) manter a delegación;
  - (b) incorporar un resumo do criterio dispoñible (§10.1–10.2), marcando a lagoa;
  - (c) D-05 pendente sen criterio.
- **CONSEQUENCES:** (b) sería incompleto mentres falte a 6.7.
- **DEPENDENCIES:** F-D2; DN-8a; F-T4.
- **BLOCKED_CLAIMS:** criterio de escolla do parser.
- **RECOMMENDED_RESOLUTION_ORDER:** B3-P, despois de DN-8a ou dunha decisión expresa de seguir sen ela.
- **PHASE0_NOTES:** **K-5 (PROPOSED_NOT_APPLIED):** DEFERRED ata DN-8a, coa dependencia de F-T4 como débil. Na orde Phase 0 trátase como **diferida** mentres falte a Inv. 6.7 §8.2. O estado efectivo non se cambia.

#### F-X16 — Xeneralización de `RETROSPECTIVELY_CONSISTENT` (R-11)
- **ID:** F-X16
- **STATUS:** BLOCKED
- **CATEGORY:** TECHNICAL
- **APPROVING_ROLE:** RT
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RT»)
- **PROBLEM:** a regra de §26.7.6 está formulada para unha compilación concreta.
- **ARCHITECTURE_LOCATIONS:** L564.
- **PRIMARY_SOURCES:** Inv. §26.7.6.
- **SOURCE_EVIDENCE:** EV-11 (catro condicións e tres límites).
- **INTERPRETATION:** —
- **ALTERNATIVES:** (a) xeneralizar; (b) restrinxir ao laboratorio; (c) retirar.
- **CONSEQUENCES:** (a) require F-X6a–c.
- **DEPENDENCIES:** F-X6a, F-X6b, F-X6c, F-X10, F-T2.
- **BLOCKED_CLAIMS:** L564.
- **RECOMMENDED_RESOLUTION_ORDER:** B3-L.
- **PHASE0_NOTES:** **K-6 (PROPOSED_NOT_APPLIED):** segue BLOCKED, pero a causa sería F-X6a(b) e o ciclo U3; F-T2, F-X6b e F-X6c só condicionan a documentación pública. Ciclo U3 con F-X10.

#### F-X17 — CT e encarnacións (R-13, INV-OI-6)
- **ID:** F-X17
- **STATUS:** OPEN
- **CATEGORY:** TECHNICAL
- **APPROVING_ROLE:** RT
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RT»)
- **PROBLEM:** saber se o criterio de orde de §26.7.5 se aplica ás datas de creación de encarnacións.
- **ARCHITECTURE_LOCATIONS:** INV-OI-6.
- **PRIMARY_SOURCES:** Inv. §26.7.5.
- **SOURCE_EVIDENCE:** EV-10.
- **INTERPRETATION:** as CT ordenan, non igualan (ver F-X3b).
- **ALTERNATIVES:** (a) aplicar con adaptación; (b) criterio propio; (c) nunca afirmar orde.
- **CONSEQUENCES:** a marxe pode non ser pertinente.
- **DEPENDENCIES:** F-X6a, F-X3a.
- **BLOCKED_CLAIMS:** INV-OI-6.
- **RECOMMENDED_RESOLUTION_ORDER:** B3-T.

### 3.3 Documentais (F-D)

#### F-D1 / DN-1 — Táboa B9 da v0.1 (N-49, N-02) — achado A
- **ID:** F-D1 (alias DN-1; entrada fusionada)
- **STATUS:** OPEN. **Non resolto.**
- **CATEGORY:** NORMATIVE (cambia o estado normativo dun contido declarado vixente)
- **APPROVING_ROLE:** RP e RT
- **ROLE_STATUS:** SHARED (fonte: rexistro anterior (F-D1): «Aproba: RP e RT». DN-1 (revisión §10.2) só indica «Titulares», termo sen correspondencia cos roles definidos)
- **EVIDENCE_PROVIDER:** persoas autoras da v0.1, só para a alternativa (a) (recuperación da táboa)
- **PROBLEM:** L779 declara vixente unha táboa que non existe en ningunha fonte dispoñible.
- **ARCHITECTURE_LOCATIONS:** L11, L777–781.
- **PRIMARY_SOURCES:** historial `8370bad` (marcador v0.1; frase da v0.2); Arq. interna v0.3; IMPORT_STATUS L13.
- **SOURCE_EVIDENCE:** EV-22. Non se reconstrúe B9 desde referencias indirectas.
- **INTERPRETATION:**
  - O único comportamento dependente é a táboa «build/reuse» de B7, de contido descoñecido, e os dous cambios de L780–781.
  - A sección B9 propia da v0.2 é outra cousa.
- **ALTERNATIVES:**
  - (a) recuperar o orixinal e incorporalo. **Require fonte ausente.**
  - A-1 ≡ F-D1 (b): retirar a afirmación de vixencia (PR-A1).
  - A-2 ≡ F-D1 (c): marcala como dependencia non resolta (PR-A2).
  - A-3 (nova en DN-1): retirar o comportamento afectado (PR-A3).
- **CONSEQUENCES** (texto do mestre conservado literalmente; engádense as consecuencias recuperadas):
  - (a) é a única que conserva o contido, pero depende dunha fonte que pode non existir;
  - A-1 cambia o estado normativo sen revisión do contido;
    - **recuperada na Fase 0 (revisión §5.A):** os dous cambios de L780–781 quedan sen o seu contexto orixinal («cambios a que?»);
  - A-2 é honesta pero impide a autonomía;
    - **recuperada na Fase 0 (revisión §5.A):** os lectores non poden aplicar a táboa;
  - A-3 perde dúas decisións, unha delas repetida noutras liñas.
- **DEPENDENCIES:** F-E22 *(débil sen xustificar)*
- **DEPENDENCY_NOTES:** **ID-D3:** o rexistro anterior tiña «Dependencias: F-E22». O mestre retirouna sen documentalo. Ningunha fonte explica a relación: F-E22 axusta L11 segundo a alternativa escollida aquí, e as alternativas de F-D1 non mencionan F-E22. A Fase 0 restaura a relación e trátaa como forte para ciclos e orde ata confirmación. **Non-ID:** a alternativa (a) depende da recuperación documental da táboa B9.
- **BLOCKED_CLAIMS:** L779, L780–781 (contexto), L11.
- **RECOMMENDED_RESOLUTION_ORDER:** B2.1.
- **PHASE0_NOTES:** **Formulacións orixinais:** F-D1 (rexistro anterior): «que se fai coa declaración «A v0.3 mantén vixente a táboa B9 da v0.1 (non incluída)»?». DN-1 (revisión §10.2): «Escoller A-1, A-2 ou A-3 para B9 v0.1». As dúas consecuencias perdidas na fusión recupéranse en CONSEQUENCES.

#### F-D2 — Localización da «PoC de parsers» (N-16) — actualizada
- **ID:** F-D2
- **STATUS:** OPEN
- **CATEGORY:** EDITORIAL
- **APPROVING_ROLE:** RP
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RP»)
- **PROBLEM:** identificar a fonte da «PoC de parsers».
- **ARCHITECTURE_LOCATIONS:** referencias a D-05.
- **PRIMARY_SOURCES:** GOLD (cabeceira); Inv. §1, D-EXP-01, §7, §10.1–10.2, §11.
- **SOURCE_EVIDENCE:**
  - a frase literal está na cabeceira de GOLD («modelo de golden … para a PoC de parsers RPG IV»), **non na Inv.**;
  - a Inv. trata o tema en §1 item 2, D-EXP-01 (PROVISIONAL), §7, §10.1–10.2 e §11 fase 5.
- **INTERPRETATION:** a alternativa (a) do rexistro anterior («é §7») é **incompleta**.
- **ALTERNATIVES:**
  - (a) remitir a §7;
  - (a″) remitir ao conxunto §1, D-EXP-01, §7 e §10–11, coa orixe do termo en GOLD;
  - (b) outra.
- **CONSEQUENCES:** condiciona F-X14.
- **DEPENDENCIES:** —
- **BLOCKED_CLAIMS:** ningunha directa.
- **RECOMMENDED_RESOLUTION_ORDER:** B1.3.
- **PHASE0_NOTES:** **K-8 (PROPOSED_NOT_APPLIED):** READY_FOR_APPROVAL. A evidencia basta para formular as alternativas e non hai dependencias. **Reserva da Fase 0:** a auditoría de consistencia (§8) indica que a Inv. 6.7 §8.2, ausente, afecta en parte a F-D2. O aspecto decidible limítase ás fontes dispoñibles (alternativa a″).

#### F-D3 — Definición distribuíble das etiquetas (N-07)
- **ID:** F-D3
- **STATUS:** BLOCKED
- **CATEGORY:** MIXED (EDITORIAL e PUBLICATION)
- **APPROVING_ROLE:** RP
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: RP»)
- **PROBLEM:** CE, CD, CD-R, INF e PV defínense só na Inv.
- **ARCHITECTURE_LOCATIONS:** §0.2 (L44–54).
- **PRIMARY_SOURCES:** Inv., cabeceira (L10–16).
- **SOURCE_EVIDENCE:** EV-01, incluída a inconsistencia CE (DN-7).
- **INTERPRETATION:** relacionada con DN-6a, DN-6b e DN-7, pero distinta: esta decide **onde** se definen as etiquetas; aquelas, **que** significan e como se aplican.
- **ALTERNATIVES:** (a) definilas en §0.2; (b) retirar as equivalencias; (c) remitir a outro documento.
- **CONSEQUENCES:** só aclara, pero (a) herdaría a inconsistencia CE.
- **DEPENDENCIES:** F-T4; F-T5; DN-7 *(débil)*
- **DEPENDENCY_NOTES:** DN-7 débil: a inconsistencia CE só afecta ao contido herdado pola alternativa (a) (documentado na reconciliación anterior).
- **BLOCKED_CLAIMS:** §0.2 como sistema autónomo de etiquetas.
- **RECOMMENDED_RESOLUTION_ORDER:** B4.1.

#### F-D4 — Evidencias transcritas en documentos sen distribución decidida (N-11)
- **ID:** F-D4
- **STATUS:** BLOCKED
- **CATEGORY:** MIXED (EDITORIAL e PUBLICATION)
- **APPROVING_ROLE:** RP; TD para a alternativa (b)
- **ROLE_STATUS:** SHARED (fonte: rexistro anterior: «RP. TD para (b)»)
- **PROBLEM:** acreditar publicamente «Probado (transcrito)».
- **ARCHITECTURE_LOCATIONS:** L58 e usos de «Probado (transcrito)».
- **PRIMARY_SOURCES:** Rexistro P0; B-16 §4.
- **SOURCE_EVIDENCE:** EV-21 (CE transcrita definida só por uso, nunha proposta non aplicada).
- **INTERPRETATION:** —
- **ALTERNATIVES:**
  - (a) declarar que non son verificables publicamente;
  - (b) publicar as transcricións;
  - (c) rebaixar as etiquetas.
- **CONSEQUENCES:** (b) depende de TR-15.
- **DEPENDENCIES:** F-T3a; TR-15.
- **BLOCKED_CLAIMS:** «Probado (transcrito)» na versión pública.
- **RECOMMENDED_RESOLUTION_ORDER:** B4.1.

#### F-D5 — Confirmación de «I-2» (R-27)
- **ID:** F-D5
- **STATUS:** NEEDS_SOURCE
- **CATEGORY:** EDITORIAL
- **APPROVING_ROLE:** AU
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: AU»)
- **EVIDENCE_PROVIDER:** AU (significado de «I-2»)
- **PROBLEM:** «interpretación I-2» non aparece en ningunha fonte.
- **ARCHITECTURE_LOCATIONS:** L345.
- **PRIMARY_SOURCES:** persoa autora.
- **SOURCE_EVIDENCE:** inventario §7.4.
- **INTERPRETATION:** non se pode verificar.
- **ALTERNATIVES:** (a) confirmar que non ten significado documentado; (b) achegar o documento.
- **CONSEQUENCES:** desbloquea F-E10.
- **DEPENDENCIES:** —
- **BLOCKED_CLAIMS:** L345.
- **RECOMMENDED_RESOLUTION_ORDER:** B2.2.

### 3.4 Publicación e titularidade (F-T, TR)

#### F-T1 — G0 e contido derivado de GOLD-FULL
- **ID:** F-T1
- **STATUS:** BLOCKED
- **CATEGORY:** PUBLICATION
- **APPROVING_ROLE:** TD
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: TD»)
- **PROBLEM:** decidir se se poden incluír na Arq. pública resumos de definicións de GOLD.
- **ARCHITECTURE_LOCATIONS:** L21; todas as dependencias de GOLD.
- **PRIMARY_SOURCES:** —
- **SOURCE_EVIDENCE:** —
- **INTERPRETATION:** non se deduce autorización da presenza no repositorio.
- **ALTERNATIVES:** (a) si, con procedencia; (b) non; (c) só listas de nomes.
- **CONSEQUENCES:** (b) mantén as 10 dependencias.
- **DEPENDENCIES:** TR-14.
- **BLOCKED_CLAIMS:** F-E6.*, F-X9.
- **RECOMMENDED_RESOLUTION_ORDER:** B5.2.
- **PHASE0_NOTES:** **K-2 (PROPOSED_NOT_APPLIED):** está BLOCKED por TR-14, do mesmo bloque B5 pero doutro subbloque (B5.1). Depende da regra de bloques (§0.6).

#### F-T2 — Distribución da Inv. 6.8.1 reducida
- **ID:** F-T2
- **STATUS:** BLOCKED
- **CATEGORY:** PUBLICATION
- **APPROVING_ROLE:** TD
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: TD»)
- **PROBLEM:** decidir se se aproba e distribúe INV-6.8.1-R.
- **ARCHITECTURE_LOCATIONS:** —
- **PRIMARY_SOURCES:** BOR.
- **SOURCE_EVIDENCE:** —
- **INTERPRETATION:** **ciclo con F-X6b e F-X6c** (ver o grafo).
- **ALTERNATIVES:** (a) distribuír; (b) non distribuír; (c) distribuír despois de D10.
- **CONSEQUENCES:** condiciona F-T4, F-X6b, F-X6c e F-X16.
- **DEPENDENCIES:** TR-12; F-X6a; BE-C7; BE-C8; F-X6b; F-X6c; TR-11d
- **DEPENDENCY_NOTES:** **ID-D10:** o rexistro anterior dicía «D10a–c; titularidade». O mestre:<br>• expandiu D10a–c en F-X6a, BE-C7, BE-C8, F-X6b e F-X6c (correspondencia da matriz);<br>• substituíu «titularidade» por TR-12 (documentado);<br>• engadiu TR-11d sen documentalo.<br>TR-11d é contido do BOR: a revisión técnica (n.º 11) inclúea entre as «Correccións ao borrador BOR». A Fase 0 documéntaa. F-X6b e F-X6c: ciclo C5.
- **BLOCKED_CLAIMS:** toda autonomización vía BOR.
- **RECOMMENDED_RESOLUTION_ORDER:** B5.2.
- **PHASE0_NOTES:** **Dúas dimensións independentes:** (i) alcance e contido do BOR; (ii) autorización de distribución. Ver PROPOSAL-A e PROPOSAL-B (§3.7). F-T2 consérvase como referencia histórica, sen cambios de estado nin categoría.

#### F-T3a — Valores de laboratorio en L327 e L424
- **ID:** F-T3a (fillo de F-T3)
- **STATUS:** OPEN
- **CATEGORY:** PUBLICATION
- **APPROVING_ROLE:** TD
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: TD»)
- **PROBLEM:** decidir se se manteñen na versión pública.
- **ARCHITECTURE_LOCATIONS:** L327, L424.
- **PRIMARY_SOURCES:** —
- **SOURCE_EVIDENCE:** —
- **INTERPRETATION:** non se deduce autorización da ausencia de datos sensibles.
- **ALTERNATIVES:** (a) manter; (b) xeneralizar; (c) retirar.
- **CONSEQUENCES:** afecta a N-11.
- **DEPENDENCIES:** F-D4 *(débil sen xustificar)*
- **DEPENDENCY_NOTES:** **ID-D4:** o rexistro anterior tiña «Dependencias: F-D4». O mestre deixouna só como nota «(F-D4 depende desta)». A relación inversa F-D4 → F-T3a segue sendo forte. Ningunha fonte xustifica o debilitamento: a Fase 0 restaura a relación e trátaa como forte ata confirmación.
- **BLOCKED_CLAIMS:** L327, L424.
- **RECOMMENDED_RESOLUTION_ORDER:** B5.2.
- **PHASE0_NOTES:** Se ID-D4 se confirma forte, por §0.1 F-T3a pasaría a BLOCKED (F-D4, B4.1, está BLOCKED) e formaría o ciclo {F-D4, F-T3a}. Non aplicado.

#### F-T3b — Identificadores e data en L58
- **ID:** F-T3b
- **STATUS:** OPEN
- **CATEGORY:** PUBLICATION
- **APPROVING_ROLE:** TD
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: TD»)
- **PROBLEM:** decidir se se manteñen o identificador en forma de código e a data.
- **ARCHITECTURE_LOCATIONS:** L58.
- **PRIMARY_SOURCES:** —
- **SOURCE_EVIDENCE:** —
- **INTERPRETATION:** —
- **ALTERNATIVES:** (a) manter; (b) xeneralizar.
- **CONSEQUENCES:** relacionada co texto de BE-C2.
- **DEPENDENCIES:** BE-C2 *(débil sen xustificar)*
- **DEPENDENCY_NOTES:** **ID-D12** (achado novo da Fase 0): no rexistro anterior era «Dependencias: BE-C2», sen marca. O mestre marcouna débil sen documentalo. A Fase 0 restaura a relación e trátaa como forte para ciclos e orde ata confirmación.
- **BLOCKED_CLAIMS:** L58.
- **RECOMMENDED_RESOLUTION_ORDER:** B5.2.
- **PHASE0_NOTES:** Se ID-D12 se confirma forte, por §0.1 F-T3b pasaría a BLOCKED mentres BE-C2 (B1.1) estea sen decidir. Non aplicado.

#### F-T3c — Distribución con elementos bloqueados
- **ID:** F-T3c
- **STATUS:** DEFERRED
- **CATEGORY:** PUBLICATION
- **APPROVING_ROLE:** TD
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: TD»)
- **PROBLEM:** decidir se se pode distribuír a Arq. con elementos ND, PTD, CONTR ou UNS sen resolver.
- **ARCHITECTURE_LOCATIONS:** documento enteiro.
- **PRIMARY_SOURCES:** —
- **SOURCE_EVIDENCE:** —
- **INTERPRETATION:** inclúe o antigo F-T2 da auditoría.
- **ALTERNATIVES:** (a) non; (b) si, con advertencia; (c) só despois do editorial.
- **CONSEQUENCES:** —
- **DEPENDENCIES:** todas.
- **BLOCKED_CLAIMS:** publicación completa.
- **RECOMMENDED_RESOLUTION_ORDER:** B5.4 (última).

#### F-T4 — Vía de autonomía para o contido da Inv.
- **ID:** F-T4
- **STATUS:** BLOCKED
- **CATEGORY:** PUBLICATION
- **APPROVING_ROLE:** TD e RP
- **ROLE_STATUS:** SHARED (fonte: rexistro anterior: «Aproba: TD e RP»)
- **PROBLEM:** facer as autonomizacións por paráfrase, por cita da Inv. reducida ou por ambas. Inclúe a integración do BOR na Arq. (TRACEABILITY P-7).
- **ARCHITECTURE_LOCATIONS:** todas as referencias ND á Inv.
- **PRIMARY_SOURCES:** —
- **SOURCE_EVIDENCE:** —
- **INTERPRETATION:** —
- **ALTERNATIVES:** (a) paráfrase; (b) Inv. reducida; (c) ambas.
- **CONSEQUENCES:**
  - (a) duplica contido;
  - (b) depende de F-T2;
  - (c) require manter a coherencia entre documentos.
- **DEPENDENCIES:** F-T2 *(condicional: alternativas b e c)*
- **BLOCKED_CLAIMS:** B4 enteiro.
- **RECOMMENDED_RESOLUTION_ORDER:** B5.3.

#### F-T5 — Distribución dos documentos de apoio do repositorio
- **ID:** F-T5
- **STATUS:** OPEN
- **CATEGORY:** PUBLICATION
- **APPROVING_ROLE:** TD
- **ROLE_STATUS:** VERIFIED (fonte: rexistro anterior: «Aproba: TD»)
- **PROBLEM:** decidir se RB, VTP, DECISIONS_AND_OPEN_QUESTIONS e IMPORT_STATUS están autorizados.
- **ARCHITECTURE_LOCATIONS:** N-28, N-52.
- **PRIMARY_SOURCES:** —
- **SOURCE_EVIDENCE:** L13: a táboa non constitúe autorización.
- **INTERPRETATION:** IMPORT_STATUS está desactualizado respecto de GOLD (fóra de alcance; non se modifica).
- **ALTERNATIVES:** (a) si; (b) non; (c) versión saneada.
- **CONSEQUENCES:** afecta a N-28, N-52 e F-D3.
- **DEPENDENCIES:** —
- **BLOCKED_CLAIMS:** remisións a RB e VTP.
- **RECOMMENDED_RESOLUTION_ORDER:** B5.1.

#### TR-11d — Clasificación dos vectores no BOR
- **ID:** TR-11d (revisión técnica, «Decisións pendentes» n.º 11, cuarto punto)
- **STATUS:** READY_FOR_APPROVAL
- **CATEGORY:** EDITORIAL (só BOR)
- **APPROVING_ROLE:** NEEDS_ROLE_CONFIRMATION
- **ROLE_STATUS:** NEEDS_ROLE_CONFIRMATION (fonte: a revisión técnica (n.º 11) non indica rol; o Bloque E revisado di que a aprobación do BOR «trátase noutro proceso»)
- **PROBLEM:** o BOR debe clasificar os vectores HSB como `NOT_IMPLEMENTED`.
- **ARCHITECTURE_LOCATIONS:** ningunha (BOR).
- **PRIMARY_SOURCES:** Inv. §26.5.1; busca en ramas, historial e código (revisión técnica P-2).
- **SOURCE_EVIDENCE:** os vectores e os resultados esperados non existen en ningunha fonte.
- **INTERPRETATION:** corrección da clasificación anterior `NOT_REPRODUCIBLE_FROM_PUBLIC_SOURCES` (revisión técnica, nota 4).
- **ALTERNATIVES:** (a) clasificar como `NOT_IMPLEMENTED`; (b) manter a clasificación anterior.
- **CONSEQUENCES:** (b) suxire que os vectores existen en fontes privadas.
- **DEPENDENCIES:** —
- **BLOCKED_CLAIMS:** ningunha da Arq.
- **RECOMMENDED_RESOLUTION_ORDER:** B1.4.

#### TR-12 — Titularidade e autorización de distribución do BOR
- **ID:** TR-12 (revisión técnica n.º 12; TRACEABILITY P-7)
- **STATUS:** OPEN
- **CATEGORY:** PUBLICATION
- **APPROVING_ROLE:** NEEDS_ROLE_CONFIRMATION
- **ROLE_STATUS:** NEEDS_ROLE_CONFIRMATION (fonte: a revisión técnica (n.º 12) non indica rol. O mestre asignou TD sen fonte. Ademais, a pregunta é quen é titular: asignala a TD presupón a resposta)
- **PROBLEM:** a titularidade do BOR non está decidida.
- **ARCHITECTURE_LOCATIONS:** —
- **PRIMARY_SOURCES:** —
- **SOURCE_EVIDENCE:** —
- **INTERPRETATION:** non se decide a titularidade (restrición do encargo).
- **ALTERNATIVES:** determinar a titularidade; autorizar ou non a distribución.
- **CONSEQUENCES:** condiciona F-T2.
- **DEPENDENCIES:** —
- **BLOCKED_CLAIMS:** distribución do BOR.
- **RECOMMENDED_RESOLUTION_ORDER:** B5.1.
- **PHASE0_NOTES:** O texto «Aproba TD» do campo de orde procedía do mestre sen fonte; retírase e substitúeo APPROVING_ROLE.

#### TR-13 — Exclusión da investigación completa da distribución pública
- **ID:** TR-13 (revisión técnica n.º 13; TRACEABILITY P-7)
- **STATUS:** OPEN
- **CATEGORY:** PUBLICATION
- **APPROVING_ROLE:** NEEDS_ROLE_CONFIRMATION
- **ROLE_STATUS:** NEEDS_ROLE_CONFIRMATION (fonte: a revisión técnica (n.º 13) non indica rol. O mestre asignou TD sen fonte)
- **PROBLEM:** L22 declara a Inv. «excluída provisionalmente».
- **ARCHITECTURE_LOCATIONS:** L22.
- **PRIMARY_SOURCES:** —
- **SOURCE_EVIDENCE:** L22.
- **INTERPRETATION:** o carácter provisional exixe unha decisión expresa.
- **ALTERNATIVES:** (a) confirmar a exclusión; (b) levantala; (c) substituíla pola versión reducida (F-T2).
- **CONSEQUENCES:** condiciona F-T4.
- **DEPENDENCIES:** —
- **BLOCKED_CLAIMS:** L22 (segunda frase).
- **RECOMMENDED_RESOLUTION_ORDER:** B5.1.
- **PHASE0_NOTES:** Ídem TR-12.

#### TR-14 — Procedencia e titularidade de GOLD-FULL v0.1.3
- **ID:** TR-14 (revisión técnica n.º 14; TRACEABILITY P-6)
- **STATUS:** OPEN
- **CATEGORY:** PUBLICATION
- **APPROVING_ROLE:** NEEDS_ROLE_CONFIRMATION
- **ROLE_STATUS:** NEEDS_ROLE_CONFIRMATION (fonte: a revisión técnica (n.º 14) non indica rol. O mestre asignou TD sen fonte. A pregunta inclúe a titularidade de GOLD: asignala a TD presupón a resposta)
- **PROBLEM:** a definición de R1 e os conceptos de G0 dependen de GOLD, cuxa titularidade non está decidida.
- **ARCHITECTURE_LOCATIONS:** L21; dependencias de GOLD.
- **PRIMARY_SOURCES:** GOLD.
- **SOURCE_EVIDENCE:**
  - GOLD existe no repositorio desde `8370bad`;
  - IMPORT_STATUS segue listándoo como pendente de recuperar (desactualizado; non se modifica).
- **INTERPRETATION:** a presenza no repositorio non implica autorización.
- **ALTERNATIVES:** determinar a titularidade; autorizar ou non resumos e citas.
- **CONSEQUENCES:** condiciona F-T1.
- **DEPENDENCIES:** —
- **BLOCKED_CLAIMS:** F-T1, F-E6.*.
- **RECOMMENDED_RESOLUTION_ORDER:** B5.1.
- **PHASE0_NOTES:** Ídem TR-12.

#### TR-15 — Distribución de B-16 e do Rexistro F1-01
- **ID:** TR-15 (revisión técnica n.º 15)
- **STATUS:** OPEN
- **CATEGORY:** PUBLICATION
- **APPROVING_ROLE:** NEEDS_ROLE_CONFIRMATION
- **ROLE_STATUS:** NEEDS_ROLE_CONFIRMATION (fonte: a revisión técnica (n.º 15) non indica rol. O mestre asignou TD sen fonte)
- **PROBLEM:** saber se se poden distribuír estes documentos. B-16 §4 transcribe valores do laboratorio.
- **ARCHITECTURE_LOCATIONS:** L58, L506, «Probado (transcrito)».
- **PRIMARY_SOURCES:** B-16; Rexistro P0.
- **SOURCE_EVIDENCE:** B-16 é unha proposta non aplicada.
- **INTERPRETATION:** —
- **ALTERNATIVES:** (a) distribuír saneados; (b) non distribuír.
- **CONSEQUENCES:** condiciona F-D4 (b).
- **DEPENDENCIES:** —
- **BLOCKED_CLAIMS:** acreditación pública das transcricións.
- **RECOMMENDED_RESOLUTION_ORDER:** B5.1.
- **PHASE0_NOTES:** Ídem TR-12. **S-1 corrixido:** os campos comúns do Bloque E xa non se len como parte desta entrada.

### 3.5 Bloque E (BE-C)

Detalle literal en `DECISION_BLOCK_E_REVISED.md` §6.

**S-1 corrixido na Fase 0:** os campos comúns das oito entradas teñen agora cabeceira propia. Antes ían como viñetas despois de TR-15 e un lector automático atribuíallos a TR-15.

#### Campos comúns a BE-C1..BE-C8

- **CATEGORY:** EDITORIAL.
- **STATUS:** READY_FOR_APPROVAL. O Bloque E revisado di que «Poden aprobarse tal como están». **Non está aprobado.**

| ID | Problema | Localización | Fontes primarias | Evidencia | Interpretación | Alternativas | Consecuencias | Dependencias | Afirmacións bloqueadas | Orde |
|---|---|---|---|---|---|---|---|---|---|---|
| BE-C1 (D1a) | Cita a «§27.1», inexistente | L103 | Inv. §21.1, §18 paso 1 | Non existe a §27 | — | Texto autónomo C-1 / manter | Elimina unha cita falsa | — | L103 | B1.1 |
| BE-C2 (D1b-a) | «27.1» en B-16 | L58 | B-16 §3–4 | B-16 non ten 27.1 | — | Retirar a referencia / manter | — | — (F-T3b relacionada) | L58 | B1.1 |
| BE-C3 (D1b-b) | O mesmo | L506 | B-16 §2, §4 | Ídem | — | Motivación autónoma / manter | — | — | L506 | B1.1 |
| BE-C4 (D2) | Os vectores parecen existir | L427 | Inv. §26.5.1 | Só requisitos | Non cobre o criterio de saída (N-25) | Requisitos en liña / manter | — | — | L427 | B1.1 |
| BE-C5 (D2) | O mesmo | L813 | Ídem | Ídem | Ningún test existente substitúe os vectores | Ídem | — | — | L813 | B1.1 |
| BE-C6 (D3.5) | Que identifica H-SOURCE-BYTES | despois de L471 | Inv. §26.5.1, §22.1 | Só afirmacións expresas | **Non resolve** a exclusión de SRCSEQ/SRCDAT (F-X11) | Nota / sen nota | — | — | — | B1.1 |
| BE-C7 (D10b) | «CCSID do ficheiro» | Só BOR | Inv. §22.1.1, §26.4 | O alcance do PASS limítase ao CCSID probado | A formulación «EBCDIC dun só byte» da matriz D10b excede a fonte. O texto revisado distingue hipótese e alcance | «CCSID do campo SRCDTA» / manter | — | — | — | B1.4 |
| BE-C8 (D10c-a) | A5 máis débil ca a fonte | Só BOR | Inv. §26.7.3 | EV-13 | — | Estados literais / manter | — | — | — | B1.4 |

#### Roles e notas Phase 0 de BE-C1..BE-C8

| ID | APPROVING_ROLE | ROLE_STATUS | Fonte do rol | PHASE0_NOTES |
|---|---|---|---|---|
| BE-C1 | RP | VERIFIED | cabeceira da matriz D1–D11 («pendentes da aprobación da responsable do proxecto»); o Bloque E revisado indica o tipo «Editorial» | — |
| BE-C2 | RP | VERIFIED | cabeceira da matriz D1–D11 («pendentes da aprobación da responsable do proxecto»); o Bloque E revisado indica o tipo «Editorial» | — |
| BE-C3 | RP | VERIFIED | cabeceira da matriz D1–D11 («pendentes da aprobación da responsable do proxecto»); o Bloque E revisado indica o tipo «Editorial» | — |
| BE-C4 | RP | VERIFIED | cabeceira da matriz D1–D11 («pendentes da aprobación da responsable do proxecto»); o Bloque E revisado indica o tipo «Editorial» | **K-12:** o aspecto decidible é só a redacción que declara que os vectores non existen nin teñen resultados aprobados. Non decide a creación dos vectores (F-X1e) |
| BE-C5 | RP | VERIFIED | cabeceira da matriz D1–D11 («pendentes da aprobación da responsable do proxecto»); o Bloque E revisado indica o tipo «Editorial» | **K-12:** o aspecto decidible é só a redacción que declara que os vectores non existen nin teñen resultados aprobados. Non decide a creación dos vectores (F-X1e) |
| BE-C6 | RP | VERIFIED | cabeceira da matriz D1–D11 («pendentes da aprobación da responsable do proxecto»); o Bloque E revisado indica o tipo «Editorial», «con verificación técnica» (sen rol) | — |
| BE-C7 | NEEDS_ROLE_CONFIRMATION | NEEDS_ROLE_CONFIRMATION | fontes en conflito: a matriz remite a RP; o Bloque E revisado (nota sobre D10b e D10c-a) di que a aprobación do BOR «trátase noutro proceso» | Só afecta ao BOR. Contido de PROPOSAL-A se se autoriza a separación |
| BE-C8 | NEEDS_ROLE_CONFIRMATION | NEEDS_ROLE_CONFIRMATION | fontes en conflito: a matriz remite a RP; o Bloque E revisado (nota sobre D10b e D10c-a) di que a aprobación do BOR «trátase noutro proceso» | Só afecta ao BOR. Contido de PROPOSAL-A se se autoriza a separación |


### 3.6 Decisións novas da revisión de evidencia (DN)

DN-1 e DN-4 están fusionadas en F-D1 e F-X8 (ver 3.3 e 3.2).

#### DN-2 — Fórmulas «sen cambios» e «reutiliza» — achado D
- **ID:** DN-2
- **STATUS:** BLOCKED
- **CATEGORY:** NORMATIVE
- **APPROVING_ROLE:** NEEDS_ROLE_CONFIRMATION
- **ROLE_STATUS:** NEEDS_ROLE_CONFIRMATION (fonte: revisión §10.2: só indica a dependencia «Decisión sobre a autonomía documental (F-D*)»)
- **PROBLEM (revisión §10.2):** «Alcance da fórmula "sen cambios" en L464 e L559: resumo con remisión normativa ou recollida completa das regras omitidas».
- **ARCHITECTURE_LOCATIONS:** L437, L464, L559, L610, L781 (PR-D1, PR-D2, PR-C, PR-D4, PR-D5).
- **PRIMARY_SOURCES:** Inv. §21.11, §22.1, §26.5.1; GOLD §2.2.
- **SOURCE_EVIDENCE:** EV-02, EV-03, EV-08, EV-15 (omisións listadas en F-X9).
- **INTERPRETATION:**
  - **Relación con F-X9.** F-X9 decide **que** se incorpora; DN-2 decide **como se cualifica o texto**: «sen cambios», «resumo» ou remisión normativa.
  - Mesmo coa incorporación total (F-X9 a), «sen cambios» é inexacto, porque a táboa é un resumo con omisións.
  - Non se fusionan: as preguntas son distintas, aínda que DN-2 depende de F-X9.
- **ALTERNATIVES:**
  - (a) substituír «sen cambios» por «resumo; as regras completas seguen na fonte» (PR-D2);
  - (b) recoller explicitamente as regras omitidas;
  - (c) manter.
- **CONSEQUENCES:**
  - (a) é exacta pero mantén a dependencia;
  - (b) achega autonomía e require F-T4;
  - (c) mantén afirmacións contraditas por omisión.
- **DEPENDENCIES:** F-X9; F-T4 *(condicional: alternativa b)*
- **BLOCKED_CLAIMS:** L437, L464, L559, L610, L781.
- **RECOMMENDED_RESOLUTION_ORDER:** B4.1, despois de F-X9. Se RP o considera unha corrección factual, a alternativa (a) podería adiantarse a B1; iso é decisión de RP.

#### DN-3 — Capas de B5.6 fronte a RB §4.1 (N-28, L514)
- **ID:** DN-3
- **STATUS:** OPEN
- **CATEGORY:** NORMATIVE
- **APPROVING_ROLE:** NEEDS_ROLE_CONFIRMATION
- **ROLE_STATUS:** NEEDS_ROLE_CONFIRMATION (fonte: revisión §10.2: «Titulares da arquitectura», termo sen correspondencia cos roles definidos. O mestre asignou «RT e RP» sen fonte)
- **PROBLEM:** L514 atribúe a RB §4.1 unha lista de capas que non coincide coa da fonte.
- **ARCHITECTURE_LOCATIONS:** L514–520.
- **PRIMARY_SOURCES:** RB §4.1.
- **SOURCE_EVIDENCE (EV-19):**
  - RB §4.1: referencia declarada, destino candidato, resolución estática, referencia observada no obxecto compilado e destino efectivo en execución. «Non mesturar estas capas».
  - B5.6: declarada, relación de catálogo, referencia compilada, dependencia resolta e execución non modelada.
- **INTERPRETATION:**
  - **Contradición parcial:**
    - o **principio** (non mesturar capas) está fundamentado;
    - a **lista concreta** atribuída á fonte non coincide.
  - **Separación de R-27:**
    - a asignación RPGLE → `SOURCE_TYPE` (L345) é outra cuestión, tratada en F-E10 e F-D5;
    - non está autorizada explicitamente pola fonte;
    - non se transforma en regra.
  - **Corrección de etiquetaxe:** a revisión de evidencia trataba este punto como «R-27». No inventario corresponde a N-28 (L514).
- **ALTERNATIVES:**
  - (a) usar a lista de RB;
  - (b) documentar a correspondencia entre as dúas listas;
  - (c) declarar a lista de B5.6 como Proposta propia que só toma o principio de RB (PR-R27).
- **CONSEQUENCES:**
  - (a) cambia o modelo de B5.6;
  - (b) require analizar a correspondencia, que pode non ser biunívoca;
  - (c) é mínima e honesta.
- **DEPENDENCIES:** F-T5 *(débil)*
- **DEPENDENCY_NOTES:** F-T5 débil: só afecta a se se pode citar RB. É unha entrada nova do mestre, sen relación anterior que restaurar. Xustificación analítica, non documental.
- **BLOCKED_CLAIMS:** L514 (atribución da lista).
- **RECOMMENDED_RESOLUTION_ORDER:** B2.1.
- **PHASE0_NOTES:** O texto «Aproban RT e RP» do campo de orde procedía do mestre sen fonte; retírase e substitúeo APPROVING_ROLE.

#### DN-5 — `ESTABLISHED_BY_PROTOCOL` e A4 R1′ — achado E
- **ID:** DN-5
- **STATUS:** BLOCKED
- **CATEGORY:** TECHNICAL
- **APPROVING_ROLE:** NEEDS_ROLE_CONFIRMATION
- **ROLE_STATUS:** NEEDS_ROLE_CONFIRMATION (fonte: revisión §10.2: sen rol. AU só achega evidencia na alternativa (c))
- **EVIDENCE_PROVIDER:** AU, só para a alternativa (c)
- **PROBLEM (revisión §10.2):** non está fixada a interacción entre ESTABLISHED_BY_PROTOCOL e A4 R1′ (`CHANGE_CONTROL_ABSENT`).
- **ARCHITECTURE_LOCATIONS:** L563.
- **PRIMARY_SOURCES:** Inv. §21.11, §26.7.4.
- **SOURCE_EVIDENCE:**
  - EV-02: ESTABLISHED exixe «sen cambios rexistrados»;
  - EV-09: R1′ dá PASS sen control de cambios.
- **INTERPRETATION:** **lagoa da fonte.** A fonte non di se unha captura con R1′ serve para ESTABLISHED. Non se resolve.
- **ALTERNATIVES:**
  - (a) ESTABLISHED exixe A6a STABLE, polo que exclúe R1′;
  - (b) R1′ basta, coa nota propagada;
  - (c) consultar a AU sobre a intención da fonte.
- **CONSEQUENCES:**
  - (a) é máis estrita e coherente coa literalidade de «sen cambios rexistrados»;
  - (b) debilita o estado;
  - (c) depende dunha confirmación.
- **DEPENDENCIES:** F-X6c; F-X12
- **DEPENDENCY_NOTES:** S-2: retírase a nota «(ciclo con F-T2)» do campo. F-T2 non é dependencia directa de DN-5: F-X6c está no ciclo C5 con F-T2.
- **BLOCKED_CLAIMS:** L563.
- **RECOMMENDED_RESOLUTION_ORDER:** B3-L.
- **PHASE0_NOTES:** **K-7 (PROPOSED_NOT_APPLIED):** segue BLOCKED, pero a causa sería F-X12 (B3-V), non F-X6c, porque o problema non depende do BOR.

#### DN-6a — «Confirmado (Doc)» aplicado a afirmacións de fabricante sen release
- **ID:** DN-6a (fillo de DN-6)
- **STATUS:** NEEDS_SOURCE
- **CATEGORY:** NORMATIVE (nivel de evidencia declarado)
- **APPROVING_ROLE:** NEEDS_ROLE_CONFIRMATION
- **ROLE_STATUS:** NEEDS_ROLE_CONFIRMATION (fonte: revisión §10.2: «Decisión editorial» (tipo de decisión, non rol). O grafo anterior atribuía a RP a autorización da consulta, sen fonte)
- **EVIDENCE_PROVIDER:** fonte externa (páxinas IBM Ideas), se se autoriza a consulta
- **PROBLEM:** saber se as afirmacións de IBM Ideas (resposta do equipo Db2) etiquetadas «Confirmado» ou «Confirmado (Doc)» cumpren CD («release e fonte») ou corresponden a CD-F.
- **ARCHITECTURE_LOCATIONS:** L320, L362; outras «Confirmado (Doc)» sen release.
- **PRIMARY_SOURCES:** Inv. cabeceira (definicións); páxinas IBM Ideas (L882, L886, L893), **externas e non consultadas** por restrición.
- **SOURCE_EVIDENCE:**
  - EV-01: CD = «documentado por IBM, con release e fonte»;
  - CD-F = «afirmación dun fabricante».
- **INTERPRETATION:** clasificar exixe comprobar o contido externo. Non se fai.
- **ALTERNATIVES:**
  - (a) reclasificar como CD-F;
  - (b) manter CD engadindo o release se a fonte o indica;
  - (c) nova subetiqueta.
- **CONSEQUENCES:** (a) rebaixa o nivel declarado.
- **DEPENDENCIES:** F-D3 *(débil)*
- **DEPENDENCY_NOTES:** **Non-ID:** consulta externa autorizada (a fonte é externa e existe; non está ausente: K-13). F-D3 débil: F-D3 decide onde se definen as etiquetas, non que significan. Xustificación analítica.
- **BLOCKED_CLAIMS:** L320, L362.
- **RECOMMENDED_RESOLUTION_ORDER:** B2.2.
- **PHASE0_NOTES:** **K-13:** NEEDS_SOURCE por unha fonte **externa existente** que require autorización de consulta, non por unha fonte ausente.

#### DN-6b — «Confirmado (Declaración)» sen definición na fonte
- **ID:** DN-6b (fillo de DN-6)
- **STATUS:** OPEN
- **CATEGORY:** NORMATIVE
- **APPROVING_ROLE:** NEEDS_ROLE_CONFIRMATION
- **ROLE_STATUS:** NEEDS_ROLE_CONFIRMATION (fonte: revisión §10.2: «Decisión editorial» (tipo de decisión, non rol))
- **PROBLEM:** L49 atribúe a etiqueta á Inv. §21.1, que só usa «Declaración da usuaria» como fonte.
- **ARCHITECTURE_LOCATIONS:** L49.
- **PRIMARY_SOURCES:** Inv. §21.1; cabeceira.
- **SOURCE_EVIDENCE:** a etiqueta non existe na fonte (matriz M-08).
- **INTERPRETATION:** a definición da Arq. («Declaración expresa, non acompañada de evidencia primaria…») é propia.
- **ALTERNATIVES:**
  - (a) declarala como etiqueta propia da Arq., retirando a equivalencia;
  - (b) manter a equivalencia;
  - (c) reformular a equivalencia como «fonte: declaración» sen etiqueta da Inv.
- **CONSEQUENCES:** (b) mantén unha atribución non verificable.
- **DEPENDENCIES:** —
- **BLOCKED_CLAIMS:** L49.
- **RECOMMENDED_RESOLUTION_ORDER:** B2.1.
- **PHASE0_NOTES:** A cuestión da fila M-09 da matriz («Hipótese = PV con proba proposta») non está nin en DN-6a nin en DN-6b. Recupérase como DN-6·H, **provisional**, en §3.7.

#### DN-7 — Inconsistencia da etiqueta CE na Inv.
- **ID:** DN-7
- **STATUS:** NEEDS_SOURCE
- **CATEGORY:** NORMATIVE
- **APPROVING_ROLE:** AU confirma o feito; aprobador da alternativa (c): NEEDS_ROLE_CONFIRMATION
- **ROLE_STATUS:** NEEDS_ROLE_CONFIRMATION (fonte: revisión §10.2: «Autores da Inv.» (confirmación do feito). A decisión sobre a Arq. non ten rol)
- **EVIDENCE_PROVIDER:** AU
- **PROBLEM:** a cabeceira da Inv. di que CE «Non se usa neste documento», pero §10 e §21.9 usan CE.
- **ARCHITECTURE_LOCATIONS:** §0.2 (Probado = CE).
- **PRIMARY_SOURCES:** Inv. cabeceira, §10, §21.9.
- **SOURCE_EVIDENCE:** EV-01; revisión §4.
- **INTERPRETATION:** non se pode determinar a lectura vixente. **Non se modifica a investigación** sen autorización.
- **ALTERNATIVES:**
  - (a) AU confirma que a nota quedou obsoleta;
  - (b) AU confirma que os usos en §10 e §21.9 son incorrectos;
  - (c) a Arq. declara a inconsistencia sen resolvela.
- **CONSEQUENCES:** condiciona o mapeo Probado → CE.
- **DEPENDENCIES:** —
- **BLOCKED_CLAIMS:** §0.2 (Probado).
- **RECOMMENDED_RESOLUTION_ORDER:** B2.2.

#### DN-8a — Investigación 6.7 §8.2 ausente
- **ID:** DN-8a (fillo de DN-8)
- **STATUS:** NEEDS_SOURCE
- **CATEGORY:** MIXED (documental e PUBLICATION, por procedencia)
- **APPROVING_ROLE:** NEEDS_ROLE_CONFIRMATION
- **ROLE_STATUS:** NEEDS_ROLE_CONFIRMATION (fonte: revisión §10.2: «Recuperación documental (F-D*)». O mestre indicou «RP ou AU» sen fonte)
- **EVIDENCE_PROVIDER:** autoría das investigacións, se o documento existe
- **PROBLEM:** a Inv. §10.1 remite á 6.7 §8.2 para a selección do parser.
- **ARCHITECTURE_LOCATIONS:** referencias a D-05 e á PoC de parsers.
- **PRIMARY_SOURCES:** **ausente.**
- **SOURCE_EVIDENCE:** Inv. §10.1.
- **INTERPRETATION:** non se reconstrúe.
- **ALTERNATIVES:**
  - (a) recuperar o documento;
  - (b) decidir expresamente seguir sen el, marcando o criterio como incompleto.
- **CONSEQUENCES:** (b) deixa F-X14 cun criterio parcial.
- **DEPENDENCIES:** —
- **DEPENDENCY_NOTES:** **Non-ID, recuperada (P-ID-7):** «Recuperación documental (F-D*)» (revisión §10.2). «F-D*» era xenérico (H-5): ningunha entrada F-D trata a recuperación desta fonte.
- **BLOCKED_CLAIMS:** F-X14.
- **RECOMMENDED_RESOLUTION_ORDER:** B5.1.
- **PHASE0_NOTES:** O texto «Confirman RP ou AU» do campo de orde procedía do mestre sen fonte; retírase e substitúeo APPROVING_ROLE.

#### DN-8b — Investigación 6.3.1 (D1–D5) ausente
- **ID:** DN-8b (fillo de DN-8)
- **STATUS:** NEEDS_SOURCE
- **CATEGORY:** MIXED (documental e PUBLICATION)
- **APPROVING_ROLE:** NEEDS_ROLE_CONFIRMATION
- **ROLE_STATUS:** NEEDS_ROLE_CONFIRMATION (fonte: revisión §10.2: «Recuperación documental (F-D*)»)
- **EVIDENCE_PROVIDER:** autoría das investigacións, se o documento existe
- **PROBLEM:** GOLD §10.1 exixe as dimensións D1–D5 da 6.3.1 para EVIDENCED. A definición de R1 tamén remite a ela (TRACEABILITY P-6).
- **ARCHITECTURE_LOCATIONS:** L581, INV-SOC-4.
- **PRIMARY_SOURCES:** **ausente.**
- **SOURCE_EVIDENCE:** EV-17.
- **INTERPRETATION:** non se reconstrúe.
- **ALTERNATIVES:** (a) recuperar; (b) seguir sen ela, coa lagoa declarada.
- **CONSEQUENCES:** L581 segue sendo non verificable no seu detalle.
- **DEPENDENCIES:** —
- **DEPENDENCY_NOTES:** **Non-ID, recuperada (P-ID-7):** «Recuperación documental (F-D*)» (revisión §10.2). Ídem DN-8a.
- **BLOCKED_CLAIMS:** L581 (detalle); F-E6f (parte).
- **RECOMMENDED_RESOLUTION_ORDER:** B5.1.

#### DN-9 — Atribución de L460 a VTP §5
- **ID:** DN-9
- **STATUS:** READY_FOR_APPROVAL
- **CATEGORY:** EDITORIAL
- **APPROVING_ROLE:** NEEDS_ROLE_CONFIRMATION
- **ROLE_STATUS:** NEEDS_ROLE_CONFIRMATION (fonte: revisión §10.2: «Editorial» (tipo de decisión, non rol))
- **PROBLEM:** a regra «o nome non é identidade global» atribúese a VTP §5, que **só achega un escenario de proba**.
- **ARCHITECTURE_LOCATIONS:** L460.
- **PRIMARY_SOURCES:** VTP §5.
- **SOURCE_EVIDENCE:** EV-20: «mesmo nome de obxecto en dúas bibliotecas» como escenario do corpus de resolución.
- **INTERPRETATION:** a regra é Proposta da Arq.; VTP só a pon a proba.
- **ALTERNATIVES:**
  - (a) «(Proposta; escenario de proba en VTP §5)» (PR-L460);
  - (b) retirar a cita;
  - (c) manter.
- **CONSEQUENCES:** (c) mantén unha atribución incorrecta.
- **DEPENDENCIES:** —
- **BLOCKED_CLAIMS:** L460 (atribución).
- **RECOMMENDED_RESOLUTION_ORDER:** B1.1.

#### DN-10 — «CCSID do traballo» atribuído a RB §2.4
- **ID:** DN-10
- **STATUS:** READY_FOR_APPROVAL
- **CATEGORY:** EDITORIAL
- **APPROVING_ROLE:** NEEDS_ROLE_CONFIRMATION
- **ROLE_STATUS:** NEEDS_ROLE_CONFIRMATION (fonte: revisión §10.2: «Editorial» (tipo de decisión, non rol))
- **PROBLEM:** L445 atribúe a RB §2.4 un campo que a fonte non contén.
- **ARCHITECTURE_LOCATIONS:** L445.
- **PRIMARY_SOURCES:** RB §2.4.
- **SOURCE_EVIDENCE:** EV-18: sen «CCSID do traballo».
- **INTERPRETATION:** engadido da Arq. sen declarar. **Corrección de etiquetaxe:** a revisión de evidencia trataba este punto como «R-20». No inventario corresponde a N-28 (L445).
- **ALTERNATIVES:**
  - (a) «RESEARCH_BASELINE §2.4 + CCSID do traballo» (PR-R20);
  - (b) retirar o campo;
  - (c) manter.
- **CONSEQUENCES:** (b) cambia o modelo de SystemProfile.
- **DEPENDENCIES:** —
- **BLOCKED_CLAIMS:** L445 (atribución).
- **RECOMMENDED_RESOLUTION_ORDER:** B1.1.

---

### 3.7 Elementos provisionais (non incorporados, non contabilizados)

**Ningún destes identificadores é un ID do rexistro.**
- Recóllense para que non se perdan cuestións detectadas.
- Non teñen `STATUS`: só un estado proposto, que non conta nos recontos.
- Incorporalos exixe autorización expresa (`NEEDS_AUTHORIZATION`).

#### Separación do BOR (C5)

**Base documental da separación:**
- a matriz D10c separa expresamente as dúas dimensións: a escolla entre (b) e (c) «depende do alcance que se queira dar ao BOR», mentres que «A distribución do BOR trátase noutro proceso»;
- a nota do Bloque E revisado sobre D10b e D10c-a di o mesmo: «a súa aprobación e distribución trátanse noutro proceso».

F-T2 consérvase como **referencia histórica**, co estado, a categoría e as dependencias actuais. Contén dúas dimensións independentes:
- **(i) contido:** «se se aproba», e a alternativa (c) «despois de D10», como condición de contido final;
- **(ii) distribución:** «distribúe», e as alternativas (a) e (b).

##### PROPOSAL-A — Alcance e contido técnico do BOR (provisional)

| Campo | Contido |
|---|---|
| Orixe | `PUBLIC_ARCHITECTURE_BOR_SCOPE_DISTRIBUTION_ANALYSIS.md` §2; matriz D10c |
| Pregunta | Que contén o BOR, que función cumpre, que información técnica representa e que afirmacións se poden derivar del |
| Alternativas (da análise do BOR) | (A-i) **extracto de referencia**: as regras que a Arq. usa, sen pretender que se poidan implementar só co BOR. É a función que declara hoxe R0<br>(A-ii) **especificación implementable**: permite implementar e verificar A2, A4, A5 e `RETROSPECTIVELY_CONSISTENT` sen a fonte completa |
| Contido técnico que representa | F-X6b (A2), F-X6c (A4), F-X6a(a) (redacción de CT), BE-C7 (CCSID do campo), BE-C8 (A5) e TR-11d (clasificación dos vectores) |
| Evidencia para decidir | Cabeceira e R0 do BOR; revisión técnica §9.3; matriz D10c; Inv. §26.7.2–§26.7.7 (interna); inventario de dependencias |
| Dependencias propias | Ningunha de titularidade nin de distribución |
| Rol proposto | RP (función do documento) e RT (suficiencia técnica), segundo a análise do BOR. **ROLE_STATUS: NEEDS_ROLE_CONFIRMATION**, porque a fonte é unha análise, non un rexistro de roles |
| Estado e categoría propostos | OPEN, EDITORIAL ou MIXED (EDITORIAL e TECHNICAL). Non contabilizados |
| Que non se pode inferir | **Nin titularidade nin autorización de distribución.** Aprobar un alcance só fixa o contido previsto dun borrador non distribuído. Quen redacta o BOR non adquire dereitos sobre el |
| Incorporación | S-1 (subidentificador de F-T2) ou S-2 (ID novo): **NEEDS_AUTHORIZATION**. S-3 (sen ID: alternativa previa común de F-X6b e F-X6c) non require autorización de ID, pero ten risco de resolver A2 e A4 de forma incoherente |

##### PROPOSAL-B — Distribución do BOR (provisional; equivale a F-T2 reducido)

| Campo | Contido |
|---|---|
| Pregunta | Quen ten dereitos sobre o BOR, documento derivado da Inv.; quen pode autorizar a súa publicación; e baixo que condicións (saneamento, revisión de seguridade, mencións á fonte privada) |
| Evidencia | **Ningunha suficiente no repositorio.** A cabeceira do BOR di: «Autoría e titularidade: Non se declaran» e «Non autorizado para distribución» |
| Dependencias | TR-12 (titularidade); PROPOSAL-A (contido fixado); TR-14 (o BOR declara dependencia de GOLD para R1); TR-13 (posible condición; pregunta 5) |
| Rol proposto | TD. **ROLE_STATUS: NEEDS_ROLE_CONFIRMATION**: TD non se pode determinar mentres TR-12 non diga quen é titular |
| Que non se pode inferir | A titularidade non se deduce da autoría técnica do texto. A autorización non se deduce da existencia do ficheiro, da súa presenza no repositorio nin da ausencia de datos sensibles |
| Incorporación | Sería F-T2 reducido. Reformular F-T2 cambia o seu significado: **NEEDS_AUTHORIZATION** |

**Cuestións que só pode responder a persoa titular (non se responden):**
1. Quen é titular da Investigación 6.8.1 e se esa titularidade se estende a extractos derivados.
2. Se un extracto saneado das regras (sen resultados de laboratorio) se pode distribuír e con que mención á fonte.
3. Se o BOR pode citar a fonte privada mediante identificadores de versión.
4. Se a arquitectura pública pode citar o BOR como documento normativo (F-T4 b/c).
5. Se a decisión sobre a Inv. completa (TR-13) condiciona a do BOR.
6. Se a dependencia de GOLD-FULL (R1) impide distribuír o BOR antes de resolver TR-14.

**Efecto sobre o grafo, se se autorizase (non aplicado):**
- F-X6b e F-X6c → PROPOSAL-A, en lugar de F-T2;
- F-T2 (= PROPOSAL-B) → PROPOSAL-A, TR-12 e o contido do BOR.

O ciclo C5 desaparece **sen eliminar dependencias**: só se redirixen á dimensión que realmente necesitaban (cálculo no grafo Phase 0, §3).

#### F-X6a: dúas dimensións (C4)

| Provisional | Contido exacto | Dependencias | Destino |
|---|---|---|---|
| **F-X6a(a)** | Fidelidade á fonte **no BOR**: manter T_C e a condición (a) coas súas vías de acreditación, cunha nota de que a xeneralización é da Arq. (matriz D10a, alternativa a; recomendación «(a) no BOR») | Ningunha forte: a fonte é Inv. §26.7.5. É contido de PROPOSAL-A e alimenta F-T2 | Contido do BOR |
| **F-X6a(b)** | Xeneralización de CT-1..CT-4 **na Arq.** a outros pares de datas (B5.8b, INV-OI-6, L575, L619), con papeis explícitos (matriz D10a, alternativa b; D11: «D10a(b) e xeneralización de CT na ARQ») | Forte: F-X3a–c (fila D10a: «D5, D6, D7»). Dependen dela F-X3a e F-X3b (débiles, ID-D1/ID-D2), F-X17 e F-X16 | B3-T, despois de F-X3a–c |

**Ambigüidade da fonte:**
- Na matriz D10a, (a) e (b) preséntanse como **alternativas excluíntes**.
- Na recomendación e en D11, en cambio, (a) vai no BOR e (b) na Arq., como **dous lugares** distintos.
- A división en dimensións é unha **lectura** desa recomendación. Non a declara a fonte.

**É necesaria para romper un ciclo real?**
- Co grafo Phase 0, **non**: C4 é {F-X3a, F-X3b, F-X3c}, e F-X6a só se une a el por dependencias débiles xustificadas pola matriz D11.2.
- Se RT considerase fortes as dependencias de ID-D1/ID-D2, entón só a dimensión (b) entraría no ciclo. A división sacaría F-X6a(a) del.

**Utilidade sen ciclo:**
- permite resolver F-X6a(a) co contido do BOR sen agardar por D5–D7;
- fai que F-T2 dependa só da parte do BOR.

**Correspondencia proposta:**
- F-X6a(a) → contido de PROPOSAL-A;
- F-X6a(b) → B3-T;
- F-X6a consérvase como entrada única ata que se autorice a subdivisión (**NEEDS_AUTHORIZATION**).

#### Cuestións recuperadas e decisións potencialmente omitidas

DN-6·H recupera unha cuestión perdida. CAND-1..CAND-3 son posibles decisións omitidas.

##### DN-6·H — «Hipótese = PV con proba proposta» (provisional; recuperada da matriz M-09)

| Campo | Contido |
|---|---|
| Orixe | Matriz M-09 (L44–52; Inv. cabeceira; FUND-INC; decisión asignada: DN-6). Revisión de evidencia §4, fila «Hipótese»: «Fundamentada pero incompleta. A subcategoría só existe na Arq.» |
| Pregunta (sen cambiar o sentido) | A Arq. fai equivaler «Hipótese» a «PV con proba proposta». PV está definido na Inv. («pendente de verificar»), pero a subcategoría «con proba proposta» non |
| Por que non cabe en DN-6a nin en DN-6b | DN-6a reclasifica afirmacións de fabricante (CD ou CD-F). DN-6b trata unha etiqueta que non existe na fonte («Confirmado (Declaración)»). DN-6·H trata unha etiqueta cuxa base existe pero cuxa subcategoría non: é unha cuestión independente |
| Alternativas | **As fontes non as formulan. Non se crean** |
| Categoría proposta | NORMATIVE (nivel de evidencia declarado), como DN-6 |
| Rol | NEEDS_ROLE_CONFIRMATION |
| Opcións de incorporación | (i) subidentificador DN-6c: **NEEDS_AUTHORIZATION**; (ii) ampliar DN-6b a «etiquetas sen definición completa na Inv.»: cambia o sentido de DN-6b, **non recomendado sen autorización**; (iii) nota en F-D3, que decide onde se definen as etiquetas, non que significan: **insuficiente** |

##### Decisións potencialmente omitidas (CAND-1..CAND-3)

| Provisional | Cuestión | Cuberta por unha decisión existente? | Independente? | Fontes dispoñibles | Proposta | Rol |
|---|---|---|---|---|---|---|
| **CAND-1** | «Confirmado (Doc 7.4)»: afirmacións apoiadas en documentación externa de IBM que non se consultou. Aparece en **12 liñas**, contadas de novo nesta fase: L119, L257, L258, L320, L326, L328, L353–356, L362, L580. As referencias están na bibliografía da Arq. | **Só en parte.** DN-6a trata as páxinas de IBM Ideas (L320, L362) e as «Confirmado (Doc)» sen release. «Doc 7.4» si indica release e fonte, así que cumpre formalmente CD. O que falta é a **verificación** (matriz M-57: NV) | **Si** respecto da reclasificación de DN-6a. **Comparte** a autorización de consulta externa | Bibliografía da Arq.; matriz M-57. A fonte é externa | Unha soa cuestión de autorización de consulta externa que cubra IBM Ideas e IBM Documentation, como dependencia común de DN-6a e CAND-1; ou decisión nova. Categoría proposta: NORMATIVE (nivel de evidencia) | NEEDS_ROLE_CONFIRMATION |
| **CAND-2** | L564: `RETROSPECTIVELY_CONSISTENT` sen as catro condicións de Inv. §26.7.6 (M-49 FUND-INC; PR-E2) | **Non.** A reconciliación anterior remitía PR-E2 a F-X10 (estado residual) e F-X16 (xeneralización). Ningunha decide a redacción da regra actual dentro do alcance de laboratorio. É análoga a F-E18 (L563) | **Si.** Depende de F-X16 (a alternativa c faríaa innecesaria), F-X6b (implementabilidade de A2) e F-T4 (vía de autonomía) | Inv. §21.11, §26.7.6 (EV-11); revisión PR-E2 | Decisión nova análoga a F-E18, ou subcuestión de F-X16. Categoría proposta: NORMATIVE | NEEDS_ROLE_CONFIRMATION. A analoxía con F-E18 («RP, despois de RT») non se usa para deducir o rol |
| **CAND-3** | Estados de B5.7 (`FAILED`, `NOT_ATTEMPTED`, `UNAVAILABLE`, `UNAUTHORIZED` e `UNAVAILABLE_BY_POLICY`) sen definición na Arq. Só INV-COV (L637–642) lles dan semántica parcial | **Non.** F-X7 decide a intención (só nomes ou aliñamento semántico); F-E8, a redacción de «aliñado»; F-E6e, a lista de GOLD 4.4 (L608). Ningunha define os estados | **Si**, pero depende de F-X7: con (b) importaríase a semántica de GOLD para 4 nomes; os outros 3 seguirían sen fonte | GOLD §4.4; RB §2.4 (só nomes); Arq. L546–547, L608, INV-COV | Subcuestión de F-X7 ou decisión nova. Categoría proposta: TECHNICAL | NEEDS_ROLE_CONFIRMATION. F-X7 é de RT, pero non se usa para deducir o rol |

---

## 4. Verificación interna da copia Phase 0

Comprobacións feitas con scripts de só lectura (`phase0an.js` e `phase0chk.js` no scratchpad) e revisión manual. O resultado detallado figura no rexistro de cambios, §5.

| Comprobación | Resultado |
|---|---|
| Entradas con estado APPROVED, RESOLVED ou equivalente | 0 |
| Alternativas presentadas como aprobadas | 0 |
| Achados A–F pechados | 0 |
| Entradas contabilizadas | **97**: as mesmas do mestre, co mesmo ID |
| IDs históricos desaparecidos ou reutilizados | 0. Números sen asignar: F-E19, F-E20 e F-X15 |
| Estados | READY_FOR_APPROVAL 20, OPEN 28, BLOCKED 40, NEEDS_SOURCE 5, DEFERRED 4. **Iguais ca no mestre** |
| Categorías | EDITORIAL 34, TECHNICAL 22, NORMATIVE 16, MIXED 14, PUBLICATION 11. **Iguais ca no mestre** |
| Rol aprobador | 97/97 entradas con `APPROVING_ROLE`:<br>• `VERIFIED`: 66;<br>• `SHARED`: 14;<br>• `NEEDS_ROLE_CONFIRMATION`: 17.<br>14 levan a discrepancia DR-1 |
| Dependencias a IDs inexistentes | 0 |
| Arestas de dependencia | 150. Por tipo:<br>• fortes: 133;<br>• débiles xustificadas: 9;<br>• débiles sen xustificar: 5 (tratadas como fortes nos ciclos);<br>• condicionais: 3 |
| Campo `DEPENDENCIES` sen notas mesturadas (S-2) | Si. As notas están en `DEPENDENCY_NOTES` |
| Elementos provisionais contabilizados | 0. Están só na §3.7 e non usan cabeceiras de entrada |
| Fontes ausentes marcadas | Sinaladas como «ausente» en F-D1/DN-1 (a), F-X14, F-E6f, DN-8a e DN-8b. Inexistentes: vectores (F-X1e, TR-11d, BE-C4, BE-C5) e catálogo de estados de identidade (F-X8/DN-4). Externas sen consultar: DN-6a e CAND-1 |
