# Grafo de dependencias e orde de resolución — arquitectura pública v0.3 — Phase 0

Acompaña a `PUBLIC_ARCHITECTURE_MASTER_DECISION_REGISTER_PHASE0.md`.
- **Non aproba nin resolve ningunha decisión.**
- A orde é unha proposta. **Non autoriza a executar ningún bloque.**
- Substitúe, só como copia de traballo, a `PUBLIC_ARCHITECTURE_DECISION_DEPENDENCY_GRAPH.md`, que non se modifica.

**Coherencia co rexistro:**
- As arestas (§2) xéranse automaticamente desde os campos `DEPENDENCIES` da copia Phase 0, co script de só lectura `phase0an.js`.
- Non hai ningunha aresta no grafo que non estea no rexistro, nin ao revés.
- As únicas excepcións son as arestas hipotéticas das variantes V4–V7 (§3.1), marcadas como tales.

**Notación:**
- `A → B`: A depende de B. Ollo: é a dirección **inversa** á do grafo anterior, que escribía `A → B` como «B depende de A». Cámbiase para coincidir coa lectura do campo `DEPENDENCIES`.
- Marcas das arestas: ver o rexistro Phase 0, §0.5.
- Tipo semántico (só nas arestas dos ciclos):
  - **L**: lóxica;
  - **D**: documental ou de redacción;
  - **V**: de verificación;
  - **P**: de publicación;
  - **R**: de representación.

---

## 1. Bloques de resolución

Sen cambios respecto do grafo anterior: B1.1–B1.4, B2.1–B2.3, B3-V/H/T/L/M/P/D, B4.1–B4.2 e B5.1–B5.4.

Observacións da Fase 0, sen aplicar:

| # | Observación | Estado |
|---|---|---|
| K-0 | A regra de estados non di se «bloque» inclúe os subbloques. Ver a §6 | NEEDS_AUTHORIZATION (aclaración de RP) |
| K-11 | B2.3 («Dependen de B3 ou B5») contén entradas EDITORIAL (F-E1b, F-E1c, F-E8, F-E22). O bloque agrupa por dependencia, pero o nome induce a erro | PROPOSED_NOT_APPLIED |
| F-X14 | Está en B3-P, pero na orde trátase como **diferida** mentres falte a Inv. 6.7 §8.2 (K-5) | Só na orde |
| O-1 / O-1b | F-X1a, F-X11, F-E4b, F-E5b e **F-E18** (achado novo) dependen de entradas de B3-D (diferidas a I-5) | Resolto na orde (§4) |

---

## 2. Arestas clasificadas

Fonte: campo `DEPENDENCIES` do rexistro Phase 0. Hai 150 arestas entre 97 entradas:

| Tipo de aresta | N.º |
|---|---|
| Fortes | 133 |
| Débiles xustificadas | 9 |
| Débiles sen xustificar (fortes para ciclos e orde) | 5 |
| Condicionais (fortes para ciclos) | 3 |

**Dependencias que non apuntan a un ID** (non son arestas):
- F-E14 («todas as entradas de B4») e F-T3c («todas»): o seu lugar é sempre o final;
- consulta externa autorizada (DN-6a);
- recuperación documental (DN-8a, DN-8b e a alternativa (a) de F-D1);
- posible aclaración da Inv. por AU (F-X8/DN-4).

### 2.1 Arestas modificadas na Fase 0

| # | Aresta | Mestre | Phase 0 | Fonte |
|---|---|---|---|---|
| ID-D1 | F-X3a → F-X6a | (ausente) | débil | Matriz D5 (dependencia), D11.1 e D11.2 (débil) |
| ID-D2 | F-X3b → F-X6a | (ausente) | débil | Matriz D6, D11.1 e D11.2 |
| ID-D3 | F-D1 → F-E22 | (ausente) | débil sen xustificar | Rexistro anterior. Ningunha fonte xustifica retirala |
| ID-D4 | F-T3a → F-D4 | nota | débil sen xustificar | Rexistro anterior |
| ID-D5 | F-X4 → F-X2 | débil | débil, coa fonte citada | Matriz D11.1, D11.4 e fila D4 |
| ID-D6 | F-X5 → F-X12 | débil | débil sen xustificar | Rexistro anterior. Matriz D9 sen F-X12 |
| ID-D7 | F-E6a → F-X2 | forte | forte, documentada | Rexistro anterior, «Consecuencias» |
| ID-D8 | F-E6e → F-T1 | condicional | condicional, documentada | Rexistro anterior, «Aproba» |
| ID-D9 | F-E17 → F-X9 | forte | forte, documentada (L) | Engadida polo mestre; tipo lóxico |
| ID-D10 | F-T2 → TR-11d | forte | forte, documentada | Revisión técnica n.º 11 |
| ID-D11 (novo) | F-E4a → F-X6c | débil | débil sen xustificar | Rexistro anterior: «F-X6c (A6a, por KB-3)» |
| ID-D12 (novo) | F-T3b → BE-C2 | débil | débil sen xustificar | Rexistro anterior: «Dependencias: BE-C2» |
| ID-D13 (novo) | F-X6b → F-X1b, F-X1d | (ausente) | forte | Matriz D10c («Dependencias: D3.2 e D3.4 (A2)») e D11.2 |
| S-2 | DN-5 → F-T2; F-E3 → «mesmo bloque» | nota no campo | retirada do campo (non era dependencia) | Texto do mestre: «(ciclo con F-T2)» |

### 2.2 Táboa completa

Xerada desde o rexistro Phase 0.

| Entrada | Fortes | Débiles xustificadas | Débiles sen xustificar (fortes para ciclos) | Condicionais (fortes para ciclos) |
|---|---|---|---|---|
| F-E1a | F-E21, F-T4, F-X4 | — | — | — |
| F-E1b | F-E1a | — | — | — |
| F-E1c | F-E1a | — | — | — |
| F-E2 | F-T4 | — | — | — |
| F-E3 | F-E11 | — | — | — |
| F-E4a | F-X5 | — | F-X6c | — |
| F-E4b | F-X1a, F-X1b, F-X1c, F-X1d, F-X1e, F-X2, F-X12 | — | — | — |
| F-E5a | F-E1a, F-T4 | — | — | — |
| F-E5b | F-X1e, F-T4 | — | — | — |
| F-E6.0 | F-T1 | — | — | — |
| F-E6a | F-E6.0, F-T1, F-X2 | — | — | — |
| F-E6b | F-E6.0, F-T1 | — | — | — |
| F-E6c | F-E6.0, F-T1 | — | — | — |
| F-E6d | F-E6.0, F-T1 | — | — | — |
| F-E6e | F-E8 | — | — | F-T1 |
| F-E6f | F-E6.0, F-T1 | DN-8b | — | — |
| F-E7a | F-E11 | — | — | — |
| F-E7b | F-E6b | — | — | — |
| F-E7c | F-E6f | — | — | — |
| F-E7d | F-E6e | — | — | — |
| F-E8 | F-X7 | — | — | — |
| F-E9a | F-E11 | — | — | — |
| F-E9c | F-E11 | — | — | — |
| F-E10 | F-D5 | — | — | — |
| F-E12 | DN-8a, DN-8b | — | — | — |
| F-E17 | F-T4, F-X2, F-X9 | — | — | — |
| F-E18 | F-X2, F-X1a, F-X1b, F-X1c, F-X1d, F-X1e, DN-5, F-T4 | — | — | — |
| F-E21 | F-E1a, F-T4 | — | — | — |
| F-E22 | F-D1, F-D1 | — | — | — |
| F-E23 | F-T4 | — | — | — |
| F-E24 | F-T4 | — | — | — |
| F-E25 | F-E11 | — | — | — |
| F-X1a | F-X1b, F-X2, F-X1e | — | — | — |
| F-X1b | F-X1a, F-X1d, F-X2 | F-X6b | — | — |
| F-X1c | F-X2 | — | — | — |
| F-X1d | F-X1b | F-X6b | — | — |
| F-X1e | F-X1a, F-X1b, F-X1c, F-X1d, F-X2 | — | — | — |
| F-X2 | F-X1a, F-X1b, F-X1c, F-X4, F-X5 | — | — | — |
| F-X3a | F-X3b, F-X3c | F-X6a | — | — |
| F-X3b | F-X3a, F-X3c | F-X6a | — | — |
| F-X3c | F-X3a, F-X3b | — | — | — |
| F-X4 | F-X5 | F-X2 | — | — |
| F-X5 | F-X4 | — | F-X12 | — |
| F-X6a | F-X3a, F-X3b, F-X3c | — | — | — |
| F-X6b | F-T2, F-X1b, F-X1d | — | — | — |
| F-X6c | F-T2 | — | — | — |
| F-X8 | F-X2 | — | — | — |
| F-X9 | F-X2, F-E17, F-T1, F-T4 | — | — | — |
| F-X10 | F-X16 | — | — | — |
| F-X11 | F-X1a, F-X1b, F-X1c, F-X1d, F-X1e, F-X2, BE-C6 | — | — | — |
| F-X12 | F-X6c, F-X5 | — | — | — |
| F-X14 | F-D2, DN-8a, F-T4 | — | — | — |
| F-X16 | F-X6a, F-X6b, F-X6c, F-X10, F-T2 | — | — | — |
| F-X17 | F-X6a, F-X3a | — | — | — |
| F-D1 | — | — | F-E22 | — |
| F-D3 | F-T4, F-T5 | DN-7 | — | — |
| F-D4 | F-T3a, TR-15 | — | — | — |
| F-T1 | TR-14 | — | — | — |
| F-T2 | TR-12, F-X6a, BE-C7, BE-C8, F-X6b, F-X6c, TR-11d | — | — | — |
| F-T3a | — | — | F-D4 | — |
| F-T3b | — | — | BE-C2 | — |
| F-T4 | — | — | — | F-T2 |
| DN-2 | F-X9 | — | — | F-T4 |
| DN-3 | — | F-T5 | — | — |
| DN-5 | F-X6c, F-X12 | — | — | — |
| DN-6a | — | F-D3 | — | — |

---

## 3. Ciclos

Un ciclo é un **compoñente fortemente conexo**. Calculouse co algoritmo de Tarjan sobre as arestas da §2, en sete variantes.

### 3.1 Resultado por variante

| Variante | Arestas | Compoñentes con máis dun elemento | N.º |
|---|---|---|---|
| **Mestre** (só fortes) | Mestre | {F-X3a, F-X3b, F-X3c}; {F-T2, F-X6b, F-X6c}; {F-X4, F-X5}; {F-E1a, F-E21}; {F-X1a–e, F-X2}; {F-E17, F-X9}; {F-X10, F-X16} | 7 |
| **V3**: Phase 0, só arestas xustificadas (fortes e condicionais) | Phase 0 | **Igual ca no mestre** | 7 |
| **V1: Phase 0 efectiva** (fortes + sen xustificar + condicionais) | Phase 0 | **G** = {F-T2, F-X12, F-X1a, F-X1b, F-X1c, F-X1d, F-X1e, F-X2, F-X4, F-X5, F-X6b, F-X6c}; C4 {F-X3a, F-X3b, F-X3c}; U1 {F-E1a, F-E21}; U2 {F-E17, F-X9}; U3 {F-X10, F-X16}; R1 {F-D1, F-E22}; R2 {F-D4, F-T3a} | 7 |
| V2: V1 + débiles | Phase 0 | Como V1, pero C4 inclúe F-X6a | 7 |
| V4: V1 + separación do BOR (hipotética) | F-X6b e F-X6c → PROPOSAL-A; F-T2 → PROPOSAL-A | C3 {F-X4, F-X5, F-X12}; C1+C2 {F-X1a–e, F-X2}; C4; U1; U2; U3; R1; R2. **C5 desaparece** | 8 |
| V5: V4 + PC-3 (hipotética) | e ademais F-X2 → F-X1c e F-X1a, F-X11, F-E4b, F-E5b → F-X1e débiles | Como V4, pero o núcleo de C1+C2 é {F-X1a, F-X1b, F-X1d, F-X2} | 8 |
| V6: V1 + K-4 (hipotética) | F-X12 → F-X6c débil | C3 {F-X4, F-X5, F-X12}; C1+C2; **C5** {F-T2, F-X6b, F-X6c}; C4; U1; U2; U3; R1; R2 | 9 |
| V7: V1 sen ID-D13 (control) | — | Como V6 | 9 |

### 3.2 Antes e despois

| Grafo anterior (declarado) | Mestre (real) | Phase 0 (efectivo, V1) |
|---|---|---|
| C1 F-X1a ↔ F-X1b ↔ F-X2; C2 F-X2 ↔ F-X1c | Un só compoñente {F-X1a–e, F-X2} | Dentro de **G** |
| C3 F-X4 ↔ F-X5 ↔ F-X12 | {F-X4, F-X5}. F-X12 quedaba fóra porque o mestre debilitou a aresta F-X5 → F-X12 sen fonte | Dentro de **G** (ID-D6 restaurada) |
| C4 F-X3a ↔ F-X3b ↔ F-X3c ↔ F-X6a | {F-X3a, F-X3b, F-X3c}: o rexistro perdera F-X6a, pero o grafo aínda a incluía | **C4** {F-X3a, F-X3b, F-X3c}. F-X6a enlázase por arestas débiles con fonte (ID-D1, ID-D2). **Grafo e rexistro coinciden** |
| C5 F-T2 ↔ F-X6b/F-X6c | Igual | Dentro de **G** |
| C6 F-X4 ↔ F-X2 | Non era un ciclo | **Non é un ciclo:** F-X4 → F-X2 é débil e ten fonte (ID-D5) |
| — | U1 {F-E1a, F-E21}, U2 {F-E17, F-X9}, U3 {F-X10, F-X16}, sen listar | **U1, U2, U3** listados |
| (rexistro anterior) {F-D1, F-E22}, {F-D4, F-T3a} | Rotos sen documentar | **R1, R2**: reaparecen porque se restauran as arestas (ID-D3, ID-D4), pendentes de confirmar o tipo |

### 3.3 Análise por ciclo

#### G — compoñente xigante (só na variante efectiva V1)

**IDs:** F-X1a–e, F-X2, F-X4, F-X5, F-X12, F-X6b, F-X6c e F-T2.

**Como se forma.** O pechamento que fusiona C1+C2, C3 e C5 é este:

| Aresta | Orixe | Tipo |
|---|---|---|
| F-X6b → F-X1b, F-X1d | **ID-D13**: matriz D10c, «D3.2 e D3.4 (A2)» | L (o contido de A2 depende do tratamento de N = 0) |
| F-X1b → F-X2 | Rexistro | L |
| F-X2 → F-X5, F-X4 | Rexistro; matriz D11.4 (V antes de H) | L |
| F-X5 → F-X12 | **ID-D6**, restaurada | **Sen confirmar**. A auditoría propón D (redacción da equivalencia de B5.3) |
| F-X12 → F-X6c | Rexistro | D/P (como se documenta A4) |
| F-X6c → F-T2 | Rexistro | Mestura alcance (contido) e distribución (P) |
| F-T2 → F-X6b, F-X6c | Rexistro | Contido fixado antes de distribuír |

**Consecuencia.** Se non se toca nada, as decisións técnicas de validación e identidade (B3-V e B3-H) só se poderían pechar **xunto coa distribución do BOR** (F-T2), que depende da titularidade (TR-12). Unha decisión de publicación quedaría bloqueando decisións técnicas.

**Rupturas posibles.** Calquera delas basta, e ningunha elimina dependencias:

| Ruptura | Mecanismo | Require ID novo? | Quen |
|---|---|---|---|
| (1) Separación do BOR (V4) | Redirixe F-X6b e F-X6c → PROPOSAL-A | S-1 ou S-2: **si**, con autorización. S-3: non | RP (escolla de S-1, S-2 ou S-3) |
| (2) K-4 (V6) | Cualifica F-X12 → F-X6c como documental | Non | RT |
| (3) Confirmar ID-D6 como débil | Volve á estrutura de V3 | Non | RT |

**Recomendación da orde:** resolver (1) e (2) ou (3) na **Fase 0**, antes de calquera decisión de contido. Non se decide aquí.

#### C1+C2 — {F-X1a–e, F-X2}

Igual ca na auditoría de consistencia §4.3:
- **Núcleo real:** {F-X1a, F-X1b, F-X1d, F-X2}, que é unha decisión conxunta (matriz D11.2: «Aprobar no mesmo bloque H»).
- **F-X1c e F-X1e** entran por dúas arestas:
  - F-X2 → F-X1c, de tipo **R** («onde se garda a regra»);
  - F-X1a → F-X1e, de tipo **V** («os vectores comproban o comportamento»).
- A matriz D11.2 di que «D3.3» e «os vectores HSB» «poden quedar pendentes sen bloquear o resto». Esa é a fonte de PC-3.

**Orde:** F-X1d → {F-X1a, F-X1b} → F-X2 en B3-H. Despois, en I-5, F-X1c → F-X1e.

**Sen PC-3:**
- o núcleo é **preparatorio** e péchase xunto con F-X1e;
- F-X1a e F-X11 levan a marca preparatoria no rexistro.

**IDs novos:** non.

#### C3 — {F-X4, F-X5, F-X12} (en V4, V6 e V7)

| Par | Tipo |
|---|---|
| F-X4 → F-X5 | L (matriz D8: «D9 (definición de "+"«validado»)») |
| F-X5 → F-X4 | L, pero a parte necesaria xa a fixa a fonte (Inv. §26.4.5) |
| F-X5 → F-X12 | **Sen confirmar** (ID-D6) |
| F-X12 → F-X5 | L |

**Orde:** decisión conxunta en B3-V, coa orde da matriz D11.4: D8 → D9, e despois F-X12.

**Se RT confirma ID-D6 como débil:** o ciclo queda en {F-X4, F-X5}, como no mestre.

**IDs novos:** non.

#### C4 — {F-X3a, F-X3b, F-X3c}

- Definen conxuntamente os estados temporais (L).
- F-X6a depende fortemente das tres (fila D10a: «D5, D6, D7»).
- As tres dependen debilmente de F-X6a, segundo a matriz D11.1 e D11.2 (ID-D1, ID-D2).
- **Resolto estruturalmente sen eliminar arestas:** F-X6a vai despois do ciclo.

**Orde:** {F-X3a, F-X3b, F-X3c} conxuntamente en B3-T (D5 → D6 → D7) → F-X6a → F-X17.

**IDs novos:** non. A división de F-X6a é opcional (§5).

#### C5 — {F-T2, F-X6b, F-X6c} (en V6 e V7; dentro de G en V1)

É un ciclo do rexistro, pero **non lóxico**: nace de que F-T2 mestura alcance e distribución.

**Base documental:** a matriz D10c separa «o alcance que se queira dar ao BOR» de «A distribución do BOR [que] trátase noutro proceso».

**Resolución:** subdivisión conceptual en PROPOSAL-A (alcance) e PROPOSAL-B (distribución, F-T2 reducido). Ver §5.

**IDs novos:** S-1 ou S-2 (**autorización**), ou S-3 sen ID.

#### U1 — {F-E1a, F-E21}

- F-E1a → F-E21 e F-E21 → F-E1a, de tipo D/D: o texto autónomo do PASS inclúe a síntese de KB.
- **Decisión conxunta** en B2.3.

**IDs novos:** non.

#### U2 — {F-E17, F-X9}

- F-E17 → F-X9 (**ID-D9**, L): a política de incorporación de F-X9 condiciona se se define a ligazón.
- F-X9 → F-E17 (rexistro anterior): o exemplo de CompileRunId. Tipo D, segundo a auditoría.
- **Non se retira ningunha.** Decisión conxunta en B4.1: primeiro a política (F-X9) e despois a aplicación (F-E17).

**IDs novos:** non.

#### U3 — {F-X10, F-X16}

- L/L: definen conxuntamente os estados de `compiled_version_link`.
- **Decisión conxunta** en B3-L, con F-X16 primeiro na redacción.

**IDs novos:** non.

#### R1 — {F-D1, F-E22}

- F-E22 → F-D1: L.
- F-D1 → F-E22: restaurada como **sen xustificar** (ID-D3). A auditoría propón D (axuste de texto).

**Resolución:**
- decisión conxunta en B2.1;
- ou, se RP e RT confirman a aresta como débil, F-D1 primeiro.

**IDs novos:** non.

#### R2 — {F-D4, F-T3a}

- F-D4 → F-T3a: P.
- F-T3a → F-D4: restaurada como **sen xustificar** (ID-D4). A auditoría propón D.

**Resolución:** F-T3a primeiro, se TD confirma a aresta como débil; senón, decisión conxunta. Cruza B4.1 e B5.2.

**IDs novos:** non.

### 3.4 Ciclos resoltos estruturalmente

Sen eliminar ningunha dependencia real:

| Ciclo | Como | Estado |
|---|---|---|
| C6 | Aresta débil con fonte (matriz D11): non é un ciclo | APPLIED_TO_PHASE0_COPY |
| C4 con F-X6a | Arestas débiles con fonte (matriz D11.2) | APPLIED_TO_PHASE0_COPY |
| C5 e G | Separación do BOR (redirección) | NEEDS_AUTHORIZATION |
| G | K-4 ou confirmación de ID-D6 | PROPOSED_NOT_APPLIED |
| C1+C2 (F-X1c, F-X1e) | PC-3 (cualificación R/V con fonte en D11.2) | PROPOSED_NOT_APPLIED |
| R1, R2 | Confirmación do tipo de ID-D3 e ID-D4 | PROPOSED_NOT_APPLIED |

---

## 4. Orde de resolución proposta (Phase 0)

**Natureza:** é unha proposta e non autoriza a executar ningún bloque.

**Validación automática:** cada entrada vai despois de todas as súas dependencias.

| Variante | Violacións |
|---|---|
| V5 (separación do BOR e PC-3) | **0** |
| V4 | 2, ambas dentro do mesmo ciclo (F-X1a → F-X1e, F-X2 → F-X1c). Resólvense co carácter preparatorio |
| V1 | Esas 2, máis F-X6b → F-T2 e F-X6c → F-T2, dentro de G |

### 4.1 Fases

| Nivel | Contido | Tipo | En paralelo con | Condición de entrada |
|---|---|---|---|---|
| **0** | **Fase 0: confirmacións estruturais** (§4.2). Non decide contido | Estrutural | — | — |
| 1a | B1.1: F-E11, F-E9b, F-E13, F-E15, F-E16, DN-9, DN-10, BE-C1..BE-C6 | Editorial | 1b–1f | Nivel 0 só para os roles pendentes |
| 1b | Contido editorial do BOR: BE-C7, BE-C8, TR-11d | Editorial (BOR) | 1a, 1c–1f | Rol de BE-C7 e BE-C8 confirmado |
| 1c | B2.1: {F-D1, F-E22} (R1), DN-3, DN-6b. B2.2: F-D5 (AU), DN-7 (AU), DN-6a (se se autoriza a consulta) | Normativa | 1a, 1b, 1d–1f | Confirmacións de AU para F-D5 e DN-7 |
| 1d | B3-T: {F-X3a, F-X3b, F-X3c} (C4). B3-M: F-X7, F-X13 | Técnica | 1a–1c, 1e, 1f | — |
| 1e | B5.1: TR-12, TR-13, TR-14, TR-15, F-T5. Recuperación: DN-8a, DN-8b | Publicación / fontes | 1a–1d, 1f | Roles de TR-12..TR-15 confirmados |
| 1f | **PROPOSAL-A** (alcance do BOR), se se autoriza | Contido do BOR | 1a–1e | Autorización da separación |
| 2 | B1.2/B1.3: F-E3, F-E7a, F-E9c, F-E25, F-E9a, F-D2, F-E12 (a parte dependente de DN-8a/b, diferida). F-E10 (tras F-D5). F-X6a (tras C4). F-E8 (tras F-X7). F-T1 (tras TR-14). F-T3b (tras BE-C2). F-X6c (tras PROPOSAL-A) | Mixta | entre si | Nivel 1 correspondente |
| 3 | B3-V: {F-X4, F-X5, F-X12} (C3). F-X17 | Técnica | — | F-X6c (nivel 2) só para F-X12; F-X6a para F-X17 |
| 4 | B3-H: {F-X1d → F-X1a, F-X1b → F-X2}, **preparatorio sen PC-3**. DN-5 (B3-L). F-E4a (B2.3) | Técnica / normativa | entre si | B3-V |
| 5 | F-X8/DN-4. F-X6b (tras F-X1b, F-X1d e PROPOSAL-A) | Técnica / BOR | entre si | B3-H |
| 6 | **Contido do BOR fixado** → F-T2 = PROPOSAL-B (distribución). {F-D4, F-T3a} (R2) | Publicación | — | TR-12, nivel 5 e nivel 1b |
| 7 | F-T4 (vía de autonomía). B3-L: {F-X16, F-X10} (U3) | Publicación / técnica | entre si | F-T2 |
| 8 | B2.3: {F-E1a, F-E21} (U1) → F-E1b, F-E1c | Normativa / editorial | — | F-T4, F-X4 |
| 9 | B4.1: {F-X9, F-E17} (U2) → DN-2; F-E2, F-E5a, F-E6.0, F-E6a–f, F-E7b–d, F-E23, F-E24, F-D3 | Autonomía | — | F-T1, F-T4, F-X2, U1 |
| 10 | **I-5**, B3-D: F-X1c → F-X1e | Técnica (diferida) | — | Apertura de I-5 |
| 11 | Peche tras I-5: F-E4b, F-E5b, **F-E18** (O-1b), F-X11 e, sen PC-3, o núcleo de B3-H e F-X1a | Normativa / técnica | — | F-X1e |
| **Diferidas** | F-X14 (ata DN-8a ou a decisión de seguir sen ela; K-5); alternativa (a) de F-D1/DN-1 (ata recuperar B9); parte D1–D5 de F-E6f (ata DN-8b); parte de F-E12 | — | — | Fontes |
| 12 | B4.2: F-E14. B5.4: F-T3c | Peche | — | Todo o anterior |

### 4.2 Nivel 0: confirmacións estruturais

Ningunha é unha decisión técnica nin normativa sobre o contido.

| # | Confirmación | Quen (proposto) | Efecto |
|---|---|---|---|
| 0.1 | Regra de bloques (K-0) | RP | Permite aplicar ou rexeitar K-1, K-2, K-0a e K-0b |
| 0.2 | Separación do BOR: S-1, S-2 ou S-3 | RP (autorización de IDs) | Rompe C5 e G |
| 0.3 | Tipo de ID-D6 (F-X5 → F-X12) e K-4 | RT | Rompe G; fixa C3 |
| 0.4 | PC-3 | RT | Permite pechar B3-H antes de I-5 |
| 0.5 | Tipo de ID-D3, ID-D4, ID-D11 e ID-D12 | RP e RT (ID-D3); TD (ID-D4, ID-D12); RT (ID-D11) | Fixa R1, R2 e os estados de F-T3a e F-T3b |
| 0.6 | 17 roles `NEEDS_ROLE_CONFIRMATION` e discrepancia DR-1 | RP | Fixa quen aproba |
| 0.7 | Incorporación de DN-6·H, CAND-1..CAND-3 e F-X6a(a)/(b) | RP | IDs |

**Os roles do cadro 0.5 son propostas.** Saen de quen aproba as entradas implicadas, non dunha fonte.

### 4.3 Se non se acepta ningunha ruptura de G (variante V1)

- B3-V, B3-H, F-X6b, F-X6c e F-T2 forman unha decisión conxunta.
- Nada dela se pode pechar ata ter TR-12 (titularidade) e o contido do BOR.
- **Unha decisión de publicación bloquearía as decisións técnicas.** É a situación que a orde debe evitar, e por iso a Fase 0 a prioriza.

---

## 5. Propostas provisionais

### 5.1 BOR: antes e despois

Notación: `A → B` = A depende de B.

**Antes (V1):**
```
F-X6b → F-T2, F-X1b, F-X1d
F-X6c → F-T2
F-T2  → TR-12, F-X6a, BE-C7, BE-C8, F-X6b, F-X6c, TR-11d      (C5, dentro de G)
F-X12 → F-X6c ; DN-5 → F-X6c ; F-X16 → F-T2, F-X6b, F-X6c ; F-T4 → F-T2
```

**Despois, só se se autoriza a separación (V4):**
```
PROPOSAL-A (alcance; RP+RT propostos)           sen dependencias de titularidade
F-X6b → PROPOSAL-A, F-X1b, F-X1d
F-X6c → PROPOSAL-A
F-T2 (= PROPOSAL-B; TD proposto) → TR-12, PROPOSAL-A, F-X6a(a)*, BE-C7, BE-C8, F-X6b, F-X6c, TR-11d
F-T4 → F-T2 (e PROPOSAL-A, segundo a análise do BOR)
```
\* F-X6a, ou F-X6a(a) se se autoriza a división.

**Sen ciclo C5.** Ningunha aresta se elimina: F-X6b → F-T2 e F-X6c → F-T2 **redirixense** a PROPOSAL-A.

As seis preguntas para a persoa titular están no rexistro Phase 0, §3.7.

### 5.2 F-X6a

```
F-X6a(b) (Arq.) → F-X3a, F-X3b, F-X3c          [forte; fila D10a]
F-X3a, F-X3b    → F-X6a(b)                      [débil; D11.1, D11.2]
F-X17, F-X16    → F-X6a(b)
F-X6a(a) (BOR)  → (Inv. §26.7.5)                [sen dependencias de decisión]
F-T2            → F-X6a(a)
```

- **Non é necesaria para romper un ciclo real** no grafo Phase 0. C4 non inclúe F-X6a.
- Si separa o contido do BOR da xeneralización na Arq.
- É **provisional**: NEEDS_AUTHORIZATION.

---

## 6. Regra de estados: análise das dúas lecturas de «bloque» (K-0)

**Método:** recalculouse a regra de §0.1 coas dependencias do rexistro Phase 0. Unha entrada sae BLOCKED se depende fortemente dunha entrada doutro bloque ou dunha entrada BLOCKED ou NEEDS_SOURCE; NEEDS_SOURCE e DEFERRED non se recalculan.

**Só ilustrativa: non cambia ningún estado.**

| Lectura | Arestas | Entradas cuxo estado actual non coincide coa regra |
|---|---|---|
| Bloque = subbloque | Xustificadas | 13: F-E3, F-E7a, F-E9a, F-E9c, F-E25 (B1.2/B1.3 dependen de F-E11, B1.1); F-E12; F-E22; F-X1a, F-X1b, F-X1d, F-X2, F-X8, F-X11 |
| **Bloque = B1..B5** | Xustificadas | **4: F-E12 (OPEN → BLOCKED), F-E22 (BLOCKED → non), F-X11 (OPEN → BLOCKED), F-T1 (BLOCKED → non)** |
| Bloque = subbloque | Con as «sen xustificar» | Ademais: F-X4, F-X5, F-T3a, F-T3b |
| Bloque = B1..B5 | Con as «sen xustificar» | As 4 anteriores, máis F-X1a, F-X1b, F-X1d, F-X2, F-X4, F-X5, F-X8 (cascada de ID-D6), F-T3a (ID-D4) e F-T3b (ID-D12) |

**Lectura:**
- A lectura por subbloques contradí o propio deseño de B1.2 («tras a notación»), que é READY aínda que depende de B1.1.
- A lectura por bloques principais reproduce o mestre agás en catro entradas: F-E22 e F-T1 (K-1 e K-2, xa detectadas) e dúas novas, **K-0a (F-E12)** e **K-0b (F-X11)**.

É un indicio de que o mestre usou implicitamente B1..B5. **Non é unha decisión: a aclaración corresponde a RP.**

---

## 7. Bloqueos de autonomía e publicación

As listas das §5 e §6 do grafo anterior seguen vixentes, con estas adicións:

| Adición | Tipo |
|---|---|
| CAND-1 («Doc 7.4», 12 liñas sen verificar) | Nivel de evidencia declarado. Non bloquea a autonomía; afecta á verificabilidade |
| CAND-2 (L564 incompleta) | Regra incompleta respecto da fonte, como F-E18 en L563 |
| CAND-3 (estados de B5.7 sen definir) | Regra sen semántica na Arq. |
| G (variante efectiva) | Mentres non se rompa, liga a publicación do BOR co peche técnico de B3-V e B3-H |
