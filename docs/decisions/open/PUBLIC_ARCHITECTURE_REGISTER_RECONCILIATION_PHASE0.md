# Reconciliación do rexistro mestre — Phase 0 (saneamento estrutural)

**Veredicto da fase: `PHASE0_REGISTER_PARTIAL`.** Os motivos están na §11.

Este veredicto refírese só á calidade estrutural da copia. **Non aproba ningunha decisión nin prepara a arquitectura para publicación.**

Os informes anteriores **non se corrixen**: os seus erros rexístranse aquí, coa corrección proposta.

---

## 1. Fontes

As fontes non se modificaron. Os hashes son SHA-256 (primeiros 16 díxitos) e calculáronse ao comezo desta fase.

| Documento | Hash | Papel nesta fase |
|---|---|---|
| `PUBLIC_ARCHITECTURE_MASTER_DECISION_REGISTER.md` | `4a33972364e9ffd9…` | Base da copia Phase 0 |
| `PUBLIC_ARCHITECTURE_DECISION_DEPENDENCY_GRAPH.md` | `64165e2839905584…` | Grafo anterior |
| `PUBLIC_ARCHITECTURE_REGISTER_RECONCILIATION.md` | `a2a6e6f63c2b171f…` | Reconciliación anterior (E-1..E-7) |
| `PUBLIC_ARCHITECTURE_REGISTER_CONSISTENCY_AUDIT.md` | `3feedca373a87f3a…` | Achados que se corrixen |
| `PUBLIC_ARCHITECTURE_BOR_SCOPE_DISTRIBUTION_ANALYSIS.md` | `cc20792d37c68f29…` | PROPOSAL-A e PROPOSAL-B |
| `PUBLIC_ARCHITECTURE_REGISTER_ID_AUDIT.md` | `4067dc0b18b4c54c…` | ID-D1..ID-D10; P-ID-1..P-ID-9 |
| `PUBLIC_ARCHITECTURE_COMPLETE_DEPENDENCY_INVENTORY.md` | `43325ac18baf8264…` | Elementos R e N |
| `PUBLIC_ARCHITECTURE_EVIDENCE_REVIEW.md` | `43c5261c08b199e5…` | DN-1..DN-10 (§10.2); §4 (etiquetas); §5.A e §5.F |
| `PUBLIC_ARCHITECTURE_EVIDENCE_MATRIX.md` | `43ca0228b72d2c0e…` | M-09, M-49, M-57 |
| `PUBLIC_ARCHITECTURE_DECISION_REGISTER.md` | `5af681e2a20770ba…` | **Fonte dos roles** e das dependencias anteriores |
| `DECISION_MATRIX_D1_D11.md` | `41c67a163fda9b35…` | Filas de dependencias D3–D10; D11.1, D11.2, D11.4; cabeceira (DR-1) |
| `DECISION_BLOCK_E_REVISED.md` | `20f6fc402a8e6c6c…` | Tipo de aprobación; nota sobre o BOR |
| `TECHNICAL_REVIEW_P1_P5.md` | `c5d5f4ee32e73853…` | «Decisións pendentes» n.º 11–15 |

**Contraste con fontes primarias nesta fase:**
- **Arq.:** só se contaron as liñas con «Doc 7.4» (12) e se localizaron INV-COV (L637–642), sen copiar contido.
- **Matriz D1–D11:** leuse directamente para cada cambio de dependencia, sen apoiarse no resumo da auditoría.
- **Revisión de evidencia:** leuse directamente para recuperar o contido perdido.

---

## 2. Correspondencia de todos os IDs

**Mestre → Phase 0:** todos os IDs se conservan, co mesmo título, estado e categoría. **Non se crea, reutiliza nin elimina ningún.**

Correspondencias históricas que non cambian:
- rexistro anterior → mestre;
- DN-1..DN-10 → mestre;
- matriz, revisión técnica e TRACEABILITY → mestre.

Están na reconciliación anterior (§2, §3 e §6) e seguen vixentes.

| # | ID mestre = ID Phase 0 | Estado | Categoría | APPROVING_ROLE | ROLE_STATUS | Cambios Phase 0 (ademais do rol) |
|---|---|---|---|---|---|---|
| 1 | F-E1a | BLOCKED | NORMATIVE | RP (TD decide a dependencia F-T4, non esta entrada) | VERIFIED | S-2 (nota F-X4) |
| 2 | F-E1b | BLOCKED | EDITORIAL | RP | VERIFIED | K-11 (nota) |
| 3 | F-E1c | BLOCKED | EDITORIAL | RP | VERIFIED | K-11 (nota) |
| 4 | F-E2 | BLOCKED | MIXED | RP | VERIFIED | — |
| 5 | F-E3 | READY_FOR_APPROVAL | EDITORIAL | RP | VERIFIED | S-2 |
| 6 | F-E4a | BLOCKED | NORMATIVE | RP, despois de RT | SHARED | ID-D11 |
| 7 | F-E4b | BLOCKED | NORMATIVE | RP, despois de RT | SHARED | O-1 (orde) |
| 8 | F-E5a | BLOCKED | NORMATIVE | RP | VERIFIED | — |
| 9 | F-E5b | BLOCKED | NORMATIVE | RP | VERIFIED | O-1 (orde) |
| 10 | F-E6.0 | BLOCKED | MIXED | RP (TD decide a dependencia F-T1, non esta entrada) | VERIFIED | — |
| 11 | F-E6a | BLOCKED | MIXED | RP e TD | SHARED | ID-D7 |
| 12 | F-E6b | BLOCKED | MIXED | RP e TD | SHARED | — |
| 13 | F-E6c | BLOCKED | MIXED | RP e TD | SHARED | — |
| 14 | F-E6d | BLOCKED | MIXED | RP e TD | SHARED | — |
| 15 | F-E6e | BLOCKED | MIXED | RP; TD se se considera contido de GOLD | SHARED | ID-D8 |
| 16 | F-E6f | BLOCKED | MIXED | RP e TD | SHARED | Xustificación da débil |
| 17 | F-E7a | READY_FOR_APPROVAL | EDITORIAL | RP | VERIFIED | — |
| 18 | F-E7b | BLOCKED | EDITORIAL | RP | VERIFIED | — |
| 19 | F-E7c | BLOCKED | EDITORIAL | RP | VERIFIED | — |
| 20 | F-E7d | BLOCKED | EDITORIAL | RP | VERIFIED | — |
| 21 | F-E8 | BLOCKED | EDITORIAL | RP | VERIFIED | R-20 reverificado; PC-13 (evidencia); K-11 |
| 22 | F-E9a | OPEN | EDITORIAL | RP | VERIFIED | — |
| 23 | F-E9b | READY_FOR_APPROVAL | EDITORIAL | RP | VERIFIED | — |
| 24 | F-E9c | READY_FOR_APPROVAL | EDITORIAL | RP | VERIFIED | — |
| 25 | F-E10 | BLOCKED | NORMATIVE | RP, despois da confirmación de AU | SHARED | — |
| 26 | F-E11 | READY_FOR_APPROVAL | EDITORIAL | RP | VERIFIED | — |
| 27 | F-E12 | OPEN | EDITORIAL | RP | VERIFIED | K-0a; S-2 |
| 28 | F-E13 | READY_FOR_APPROVAL | EDITORIAL | RP | VERIFIED | — |
| 29 | F-E14 | DEFERRED | EDITORIAL | RP | VERIFIED | — |
| 30 | F-E15 | READY_FOR_APPROVAL | EDITORIAL | RP | VERIFIED | S-2 |
| 31 | F-E16 | READY_FOR_APPROVAL | EDITORIAL | RP | VERIFIED | — |
| 32 | F-E17 | BLOCKED | NORMATIVE | RP | VERIFIED | ID-D9; U2 |
| 33 | F-E18 | BLOCKED | NORMATIVE | RP, despois de RT | SHARED | S-2; O-1b (orde) |
| 34 | F-E21 | BLOCKED | NORMATIVE | RP | VERIFIED | U1 |
| 35 | F-E22 | BLOCKED | EDITORIAL | RP | VERIFIED | K-1 |
| 36 | F-E23 | BLOCKED | EDITORIAL | RP | VERIFIED | — |
| 37 | F-E24 | BLOCKED | EDITORIAL | RP | VERIFIED | — |
| 38 | F-E25 | READY_FOR_APPROVAL | EDITORIAL | RP | VERIFIED | — |
| 39 | F-X1a | OPEN | TECHNICAL | RT | VERIFIED (DR-1) | S-3; O-1 (preparatoria) |
| 40 | F-X1b | OPEN | TECHNICAL | RT | VERIFIED (DR-1) | Nota ID-D13 |
| 41 | F-X1c | DEFERRED | TECHNICAL | RT | VERIFIED (DR-1) | — |
| 42 | F-X1d | OPEN | TECHNICAL | RT | VERIFIED (DR-1) | Nota ID-D13 |
| 43 | F-X1e | DEFERRED | TECHNICAL | RT | VERIFIED (DR-1) | — |
| 44 | F-X2 | OPEN | TECHNICAL | RT | VERIFIED (DR-1) | S-2; PC-3 (nota) |
| 45 | F-X3a | OPEN | TECHNICAL | RT | VERIFIED (DR-1) | ID-D1 |
| 46 | F-X3b | OPEN | TECHNICAL | RT | VERIFIED (DR-1) | ID-D2 |
| 47 | F-X3c | OPEN | TECHNICAL | RT | VERIFIED (DR-1) | — |
| 48 | F-X4 | OPEN | TECHNICAL | RT | VERIFIED (DR-1) | ID-D5 |
| 49 | F-X5 | OPEN | TECHNICAL | RT | VERIFIED (DR-1) | ID-D6 |
| 50 | F-X6a | OPEN | TECHNICAL | RT | VERIFIED (DR-1) | Dúas dimensións (provisional) |
| 51 | F-X6b | BLOCKED | MIXED | RT (TD decide a dependencia F-T2, non esta entrada) | VERIFIED (DR-1) | ID-D13; K-3 corrixido |
| 52 | F-X6c | BLOCKED | MIXED | RT e TD | SHARED (DR-1) | S-4; K-3 |
| 53 | F-X7 | OPEN | TECHNICAL | RT | VERIFIED | — |
| 54 | F-X8 / DN-4 | OPEN | TECHNICAL | RT | VERIFIED | PC-8; dependencia AU recuperada; formulacións orixinais |
| 55 | F-X9 | BLOCKED | NORMATIVE | RT | VERIFIED | K-10 |
| 56 | F-X10 | BLOCKED | TECHNICAL | RT | VERIFIED | U3 |
| 57 | F-X11 | OPEN | TECHNICAL | RT | VERIFIED | O-1 (preparatoria); K-0b |
| 58 | F-X12 | BLOCKED | TECHNICAL | RT | VERIFIED | S-2; K-4 |
| 59 | F-X13 | OPEN | TECHNICAL | RT | VERIFIED | — |
| 60 | F-X14 | BLOCKED | TECHNICAL | RT | VERIFIED | K-5 (diferida na orde) |
| 61 | F-X16 | BLOCKED | TECHNICAL | RT | VERIFIED | K-6; U3 |
| 62 | F-X17 | OPEN | TECHNICAL | RT | VERIFIED | — |
| 63 | F-D1 / DN-1 | OPEN | NORMATIVE | RP e RT | SHARED | ID-D3; 2 consecuencias recuperadas; formulacións orixinais |
| 64 | F-D2 | OPEN | EDITORIAL | RP | VERIFIED | K-8 con reserva |
| 65 | F-D3 | BLOCKED | MIXED | RP | VERIFIED | Xustificación da débil |
| 66 | F-D4 | BLOCKED | MIXED | RP; TD para a alternativa (b) | SHARED | — |
| 67 | F-D5 | NEEDS_SOURCE | EDITORIAL | AU | VERIFIED | — |
| 68 | F-T1 | BLOCKED | PUBLICATION | TD | VERIFIED | K-2 |
| 69 | F-T2 | BLOCKED | PUBLICATION | TD | VERIFIED | ID-D10; dúas dimensións (PROPOSAL-A/B) |
| 70 | F-T3a | OPEN | PUBLICATION | TD | VERIFIED | ID-D4 |
| 71 | F-T3b | OPEN | PUBLICATION | TD | VERIFIED | ID-D12 |
| 72 | F-T3c | DEFERRED | PUBLICATION | TD | VERIFIED | — |
| 73 | F-T4 | BLOCKED | PUBLICATION | TD e RP | SHARED | Condicional explícita |
| 74 | F-T5 | OPEN | PUBLICATION | TD | VERIFIED | — |
| 75 | TR-11d | READY_FOR_APPROVAL | EDITORIAL | — | NEEDS_ROLE_CONFIRMATION | — |
| 76 | TR-12 | OPEN | PUBLICATION | — | NEEDS_ROLE_CONFIRMATION | Rol sen fonte retirado |
| 77 | TR-13 | OPEN | PUBLICATION | — | NEEDS_ROLE_CONFIRMATION | Rol sen fonte retirado |
| 78 | TR-14 | OPEN | PUBLICATION | — | NEEDS_ROLE_CONFIRMATION | Rol sen fonte retirado |
| 79 | TR-15 | OPEN | PUBLICATION | — | NEEDS_ROLE_CONFIRMATION | Rol sen fonte retirado; S-1 |
| 80 | BE-C1 | READY_FOR_APPROVAL | EDITORIAL | RP | VERIFIED (matriz) | — |
| 81 | BE-C2 | READY_FOR_APPROVAL | EDITORIAL | RP | VERIFIED (matriz) | — |
| 82 | BE-C3 | READY_FOR_APPROVAL | EDITORIAL | RP | VERIFIED (matriz) | — |
| 83 | BE-C4 | READY_FOR_APPROVAL | EDITORIAL | RP | VERIFIED (matriz) | K-12 (nota) |
| 84 | BE-C5 | READY_FOR_APPROVAL | EDITORIAL | RP | VERIFIED (matriz) | K-12 (nota) |
| 85 | BE-C6 | READY_FOR_APPROVAL | EDITORIAL | RP | VERIFIED (matriz) | — |
| 86 | BE-C7 | READY_FOR_APPROVAL | EDITORIAL | — | NEEDS_ROLE_CONFIRMATION | Rol en conflito |
| 87 | BE-C8 | READY_FOR_APPROVAL | EDITORIAL | — | NEEDS_ROLE_CONFIRMATION | Rol en conflito |
| 88 | DN-2 | BLOCKED | NORMATIVE | — | NEEDS_ROLE_CONFIRMATION | Condicional explícita |
| 89 | DN-3 | OPEN | NORMATIVE | — | NEEDS_ROLE_CONFIRMATION | Rol sen fonte retirado |
| 90 | DN-5 | BLOCKED | TECHNICAL | — | NEEDS_ROLE_CONFIRMATION | S-2; K-7 |
| 91 | DN-6a | NEEDS_SOURCE | NORMATIVE | — | NEEDS_ROLE_CONFIRMATION | K-13 |
| 92 | DN-6b | OPEN | NORMATIVE | — | NEEDS_ROLE_CONFIRMATION | DN-6·H (provisional) |
| 93 | DN-7 | NEEDS_SOURCE | NORMATIVE | AU confirma o feito; aprobador da alternativa (c): — | NEEDS_ROLE_CONFIRMATION | — |
| 94 | DN-8a | NEEDS_SOURCE | MIXED | — | NEEDS_ROLE_CONFIRMATION | P-ID-7; rol sen fonte retirado |
| 95 | DN-8b | NEEDS_SOURCE | MIXED | — | NEEDS_ROLE_CONFIRMATION | P-ID-7 |
| 96 | DN-9 | READY_FOR_APPROVAL | EDITORIAL | — | NEEDS_ROLE_CONFIRMATION | — |
| 97 | DN-10 | READY_FOR_APPROVAL | EDITORIAL | — | NEEDS_ROLE_CONFIRMATION | — |

**Pais sen entrada propia** (agrupadores históricos): F-E1, F-E4, F-E5, F-E6, F-E7, F-E9, F-X1, F-X3, F-X6, F-T3, DN-6 e DN-8.

**Números sen asignar:** F-E19, F-E20 e F-X15.

**Identificadores provisionais, non incorporados:** PROPOSAL-A, PROPOSAL-B, F-X6a(a), F-X6a(b), DN-6·H e CAND-1..CAND-3. Non teñen fila na táboa nin contan nos recontos.

---

## 3. Fusións e subdivisións

### 3.1 F-D1 / DN-1

| Aspecto | Mestre | Phase 0 |
|---|---|---|
| Os dous IDs | Na cabeceira | Igual |
| Formulación orixinal de cada ID | Non constaba | `PHASE0_NOTES`, coas dúas formulacións literais |
| Alternativas | (a), A-1 ≡ (b), A-2 ≡ (c), A-3 | Igual. **Non se escolle ningunha** |
| Consecuencias | Faltaban dúas da revisión §5.A | **Recuperadas:**<br>• A-1: «os dous cambios quedan sen o seu contexto orixinal»;<br>• A-2: «os lectores non poden aplicar a táboa».<br>O texto do mestre consérvase literalmente |
| Roles | «Aproban RP e RT» no campo de orde | `APPROVING_ROLE`: RP e RT (SHARED; rexistro anterior). DN-1 só dicía «Titulares» |
| Dependencias | «ningunha forte» | F-E22 *(débil sen xustificar)* (ID-D3). A recuperación documental queda como dependencia non-ID da alternativa (a) |
| Fontes e localizacións | Conservadas | Igual |

### 3.2 F-X8 / DN-4

| Aspecto | Mestre | Phase 0 |
|---|---|---|
| Formulacións orixinais | Non constaban | `ORIGINAL_FORMULATIONS` |
| Alternativas | F-i ≡ F-X8 (a); «F-ii-1» ≡ F-X8 (c); «F-ii-2» ≡ F-X8 (b) | **Separadas por procedencia:**<br>• F-X8: (a), (b) e (c);<br>• DN-4: F-i e F-ii.<br>Correspondencia: F-i ≡ (a); F-ii ≡ (b). **Retírase a atribución a DN-4 de (c)** (PC-8) |
| Consecuencias | Coas etiquetas incorrectas | Coas etiquetas corrixidas. (c) non ten consecuencias formuladas nas fontes |
| Dependencias | F-X2 | F-X2, máis a **dependencia recuperada** de DN-4: «posible aclaración da Inv.» (AU), como fonte de evidencia non bloqueante |
| Rol | Perdido | RT (VERIFIED; rexistro anterior). AU figura en `EVIDENCE_PROVIDER` |

### 3.3 DN-6 → DN-6a, DN-6b e DN-6·H (provisional)

| Cuestión orixinal | Onde estaba | Phase 0 |
|---|---|---|
| Reclasificar «Confirmado (Doc)» de fabricante (CD ou CD-F) | DN-6a | Igual |
| Definir «Confirmado (Declaración)» | DN-6b | Igual |
| «Hipótese = PV con proba proposta» (matriz M-09, asignada a DN-6) | **Perdida** | **Recuperada** como DN-6·H en §3.7, **provisional**. Non cabe en DN-6a nin en DN-6b porque é outra pregunta. As fontes non formulan alternativas e **non se crean**. Subidentificador DN-6c: NEEDS_AUTHORIZATION |

### 3.4 DN-8 → DN-8a e DN-8b

- **Recuperada:** a dependencia «Recuperación documental (F-D*)» (revisión §10.2), como dependencia non-ID nas dúas entradas (P-ID-7).
- «F-D*» era xenérico (H-5): non se asigna a ningunha entrada F-D.

---

## 4. Recuperación de contido (resumo)

| # | Contido | Destino | Fonte |
|---|---|---|---|
| RC-1 | Dúas consecuencias de B9 (A-1, A-2) | F-D1/DN-1 | Revisión de evidencia §5.A |
| RC-2 | Formulación de F-X8 e de DN-4 | F-X8/DN-4 | Rexistro anterior; revisión §10.2 |
| RC-3 | Atribución correcta das alternativas F-i e F-ii | F-X8/DN-4 | Revisión §5.F |
| RC-4 | Dependencia de aclaración da Inv. (AU) | F-X8/DN-4 | Revisión §10.2 |
| RC-5 | «Hipótese = PV con proba proposta» | DN-6·H (provisional) | Matriz M-09; revisión §4 |
| RC-6 | Dependencia de recuperación documental | DN-8a, DN-8b | Revisión §10.2 |
| RC-7 | Rol aprobador | 80 entradas con rol de fonte (66 VERIFIED, 14 SHARED) | Rexistro anterior; matriz D1–D11 (cabeceira) |
| RC-8 | Dependencias retiradas ou debilitadas sen documentar | Ver §5 | Rexistro anterior; matriz D1–D11 |
| RC-9 | Dependencia F-X6b → F-X1b, F-X1d, que nunca estivera rexistrada | F-X6b (ID-D13) | Matriz D10c e D11.2 |

---

## 5. Cambios de dependencias

### 5.1 Os dez cambios da auditoría (ID-D1..ID-D10)

| # | Entrada | Rexistro anterior | Mestre | Proposta Phase 0 (aplicada á copia) | Fonte | Motivo | Efecto nos ciclos | Efecto na orde |
|---|---|---|---|---|---|---|---|---|
| ID-D1 | F-X3a | F-X3b, F-X3c, **F-X6a** | Sen F-X6a, sen documentalo | F-X6a *(débil)* | Matriz D5 («D10a (como se traduce T_C)»); D11.1 (D10a(b) despois de D5–D7); D11.2 (D10a(b) «pode quedar pendente sen bloquear o resto») | A fonte recolle a dependencia e indica que non bloquea | C4 = {F-X3a, F-X3b, F-X3c}. F-X6a queda unida só por arestas débiles. **Grafo e rexistro coinciden** | F-X6a despois de C4 (nivel 2) |
| ID-D2 | F-X3b | F-X3a, F-X3c, **F-X6a** | Sen F-X6a | F-X6a *(débil)* | Matriz D6 («D5, D7, D10a»); D11.1; D11.2 | Ídem | Ídem | Ídem |
| ID-D3 | F-D1 | **F-E22** | Retirada | F-E22 *(débil sen xustificar)* | Rexistro anterior. Ningunha fonte explica a relación nin a súa retirada | Non hai xustificación documental para retirala | **R1** {F-D1, F-E22} reaparece (contada como forte) | Decisión conxunta en B2.1 (nivel 1c) |
| ID-D4 | F-T3a | **F-D4** | Pasou a nota | F-D4 *(débil sen xustificar)* | Rexistro anterior | Ídem | **R2** {F-D4, F-T3a} reaparece | Decisión conxunta no nivel 6 |
| ID-D5 | F-X4 | F-X5, **F-X2** | F-X2 débil, explicado só no grafo | F-X2 *(débil)*, coa fonte na entrada | Matriz D11.1 (só D8 ──► D4); D11.4 (V antes de H); fila D4 («`CAPTURE_METHOD_UNVALIDATED` vai sobre `UnitVersionId` nas dúas lecturas») | **Hai fonte para o debilitamento** | C6 non é un ciclo | B3-V antes de B3-H |
| ID-D6 | F-X5 | F-X4, **F-X12** | F-X12 débil, sen xustificación | F-X12 *(débil sen xustificar)*. A restauración formal como forte é **PROPOSED_NOT_APPLIED** | Rexistro anterior. A matriz D9 non trata F-X12 | **Non hai fonte para o debilitamento.** Non se conserva en silencio | Fusiona C3 con C1+C2 e C5 no compoñente **G** (con ID-D13) | Sen ruptura (§4.3 do grafo), B3-V e B3-H quedarían atados a F-T2 |
| ID-D7 | F-E6a | F-E6.0, F-T1 | +F-X2, sen documentar | F-X2 (forte), documentada | Rexistro anterior, campo «Consecuencias» | A relación xa existía en texto | Ningún | F-E6a despois de F-X2 (nivel 9) |
| ID-D8 | F-E6e | F-E8 | +F-T1, sen documentar | F-T1 *(condicional)*, documentada | Rexistro anterior, campo «Aproba» («TD, se se considera contido de GOLD») | A relación xa existía. **Observación:** procede dun campo de rol, non de dependencias | Ningún | Nivel 9 |
| ID-D9 | F-E17 | F-T4 (e F-X2 en texto) | +F-X9, sen documentar | F-X9 (forte, tipo L), documentada | Engadida polo mestre. Non ten fonte anterior; o tipo lóxico vén da auditoría | Non se retira só para eliminar o ciclo | **U2** {F-E17, F-X9} | Decisión conxunta en B4.1: F-X9 e despois F-E17 |
| ID-D10 | F-T2 | «D10a–c; titularidade» | Expansión de D10a–c; TR-12; **+TR-11d** | Igual, documentada | Expansión: correspondencia da matriz. TR-12: documentado. TR-11d: revisión técnica n.º 11 («Correccións ao borrador BOR») | TR-11d é contido do BOR | Ningún novo | TR-11d no nivel 1b, antes de F-T2 (nivel 6) |

### 5.2 Achados novos da Fase 0

Ningún estaba entre os dez da auditoría.

| # | Entrada | Rexistro anterior | Mestre | Phase 0 | Fonte | Por que non se detectara |
|---|---|---|---|---|---|---|
| ID-D11 | F-E4a | «F-X6c (A6a, por KB-3)», sen marca | F-X6c *(débil)*, sen documentar | *(débil sen xustificar)* | Rexistro anterior | O script `cmpreg.js` só comparaba **conxuntos de IDs**, non a forza |
| ID-D12 | F-T3b | «BE-C2», sen marca | BE-C2 *(débil)*, sen documentar | *(débil sen xustificar)* | Rexistro anterior | Ídem |
| ID-D13 | F-X6b | F-T2 | F-T2 | **+F-X1b, F-X1d** (fortes) | Matriz D10c («Dependencias: D3.2 e D3.4 (A2)»); D11.1 («D10c(b\|c) ◄── D3.2/D3.4»); D11.2 | Nunca se rexistrara. Os rexistros só tiñan a relación inversa, F-X1b/F-X1d → F-X6b, débil |
| S-2 (DN-5) | DN-5 | — | «F-X6c (ciclo con F-T2); F-X12» | «F-X6c; F-X12», coa nota en `DEPENDENCY_NOTES` | Texto do mestre | O script `scc.js` ignoraba os IDs entre parénteses; o novo parser lería F-T2 como dependencia |

---

## 6. Roles aprobadores

### 6.1 Método

- O rol cópiase **literalmente** do campo «Aproba» do rexistro anterior.
- Para as entradas que non existían alí (BE-C, TR, DN), búscase nos documentos de orixe: matriz, Bloque E revisado, revisión técnica e revisión de evidencia.
- **Non se deduce do tema.**
- As asignacións do mestre sen fonte non se aceptan:
  - TR-12..TR-15: «Aproba TD»;
  - DN-3: «Aproban RT e RP»;
  - DN-8a: «Confirman RP ou AU».

### 6.2 Resultado

| ROLE_STATUS | N.º | Entradas |
|---|---|---|
| `VERIFIED` | **66** | 28 F-E, 23 F-X, 3 F-D, 6 F-T e BE-C1..BE-C6 |
| `SHARED` | **14** | F-E4a, F-E4b, F-E6a–d, F-E6e, F-E6f, F-E10, F-E18, F-X6c, F-D1/DN-1, F-D4, F-T4 |
| `NEEDS_ROLE_CONFIRMATION` | **17** | TR-11d, TR-12..TR-15, BE-C7, BE-C8, DN-2, DN-3, DN-5, DN-6a, DN-6b, DN-7, DN-8a, DN-8b, DN-9, DN-10 |
| **Total** | **97** | |

**Con discrepancia DR-1:** 14 entradas (13 VERIFIED e F-X6c, SHARED). Son F-X1a–e, F-X2, F-X3a–c, F-X4, F-X5 e F-X6a–c:
- o rexistro anterior di RT;
- a cabeceira da matriz D1–D11 remite toda aprobación «á responsable do proxecto».

### 6.3 Distincións

| Situación | Exemplo | Tratamento |
|---|---|---|
| Achega evidencia, non aproba | AU en F-D5 e DN-7; AU na alternativa (c) de DN-5; AU na aclaración de DN-4; autoría das investigacións en DN-8a e DN-8b | Campo `EVIDENCE_PROVIDER` |
| Aproba unha dependencia, non a entrada | «RP. TD por F-T4» (F-E1a); «RP. TD por F-T1» (F-E6.0); «RT. TD por F-T2» (F-X6b) | VERIFIED co rol da entrada e unha nota sobre a dependencia |
| Rol circular | TR-12 e TR-14 preguntan quen é titular; TD é o rol do titular | NEEDS_ROLE_CONFIRMATION. Asignalas a TD presupón a resposta |
| Tipo de decisión confundido con rol | Revisión §10.2: «Editorial», «Decisión editorial»; Bloque E: «Aprobación requirida: Editorial» | Non se converte en rol |
| Termo sen rol definido | «Titulares» (DN-1), «Titulares da arquitectura» (DN-3) | Non se mapea a RP, RT nin TD |
| Autoría técnica fronte a titularidade | O BOR: quen o redacta non é titular por iso | Salvagarda en PROPOSAL-A |

---

## 7. Erros históricos

Non se corrixen nos ficheiros orixinais.

| # | Erro | Onde | Efecto | Corrección proposta | Estado |
|---|---|---|---|---|---|
| E-1 | «R-20» aplicado a L445–446 (en realidade N-28) | Revisión de evidencia §7 | O R-20 real (L547) quedou sen reverificar na tarefa t | Xa reverificado na auditoría de consistencia §3. Incorporado á evidencia de F-E8. Reclasificación do inventario (UNSUPPORTED parcial): PROPOSED_NOT_APPLIED | APPLIED_TO_PHASE0_COPY (só evidencia) |
| E-2 | «R-27» aplicado a L514 (en realidade N-28) | Revisión de evidencia §7 | Confusión herdada | Xa recollido en DN-3 e F-E10 | Sen cambios |
| E-3 | ID inexistente «F-E-labels» | Revisión §4; matriz M-03 e M-04 | Referencia rota | Corresponde a DN-6a, DN-6b, F-D3 e agora tamén DN-6·H (provisional) | Documentado |
| E-8 | **«D3.x» / «D3.1–D3.4» por D5–D7** en relación con R-12 e a igualdade de datas | Revisión de evidencia L345 e L464 (§10.1); matriz M-54 e M-55 | Atribúe a cuestión temporal ao bloque de casos límite de HSB | Ler D5–D7 (F-X3a–c). Non afecta ao mestre nin á copia, que xa usan F-X3a–c | Documentado (novo nesta reconciliación) |
| E-9 | Dez cambios de dependencias sen documentar (ID-D1..ID-D10) | Mestre | Perda de trazabilidade; ciclos mal calculados | §5.1 | APPLIED_TO_PHASE0_COPY |
| E-10 | Tres cambios máis sen documentar: ID-D11, ID-D12 e ID-D13 | Mestre; ID-D13 tamén no rexistro anterior | Ídem | §5.2 | APPLIED_TO_PHASE0_COPY |
| E-11 | Perdas de contido en fusións e subdivisións | Mestre (F-D1/DN-1, F-X8/DN-4, DN-6, DN-8) | Cuestións e consecuencias perdidas | §3 e §4 | APPLIED_TO_PHASE0_COPY; DN-6·H provisional |
| E-12 | Rol aprobador ausente en 71 entradas e asignado sen fonte en 7 | Mestre | Non constaba quen aproba | §6 | APPLIED_TO_PHASE0_COPY |
| E-13 | Lista de «seis ciclos» inexacta | Grafo anterior §2.2 | C1 e C2 eran un só ciclo; C6 non era un ciclo; faltaban U1–U3; C4 non coincidía co rexistro | Grafo Phase 0 §3 | APPLIED_TO_PHASE0_COPY |
| E-14 | A auditoría de consistencia non detectou ID-D11, ID-D12, ID-D13, O-1b (F-E18), K-0a (F-E12) nin K-0b (F-X11) | Auditoría de consistencia; auditoría de IDs | Lista incompleta | Esta reconciliación | Documentado |
| E-15 | K-3 da auditoría (F-X6b → OPEN coa separación do BOR) non considera ID-D13 | Auditoría de consistencia §5.3; análise do BOR §4 | F-X6b seguiría BLOCKED por F-X1b e F-X1d | Nota en F-X6b | Documentado |
| E-16 | K-8 di «a evidencia está completa» para F-D2, mentres que a §8 da mesma auditoría di que a Inv. 6.7 §8.2, ausente, afecta «en parte» a F-D2 | Auditoría de consistencia | Inconsistencia interna | K-8 mantense, coa reserva do aspecto decidible | Documentado |
| E-17 | O grafo anterior asignaba a TD o alcance do BOR | Grafo anterior C5, fase 5 | Mesturaba de novo as dimensións | PROPOSAL-A, con RP e RT propostos | Documentado (PC-6) |

---

## 8. Decisións potencialmente omitidas

Detalle no rexistro Phase 0, §3.7. **Non se crean decisións definitivas.**

| Provisional | Cuberta? | Independente? | Proposta | Rol |
|---|---|---|---|---|
| CAND-1 («Doc 7.4», 12 liñas) | En parte, por DN-6a (só IBM Ideas) | Si respecto da reclasificación. Comparte a autorización de consulta | Autorización de consulta común con DN-6a, ou decisión nova | NEEDS_ROLE_CONFIRMATION |
| CAND-2 (L564) | Non: F-X10 e F-X16 tratan outras preguntas | Si | Análoga a F-E18, ou subcuestión de F-X16 | NEEDS_ROLE_CONFIRMATION |
| CAND-3 (estados de B5.7) | Non: F-X7, F-E8 e F-E6e tratan outras preguntas | Si, pero depende de F-X7 | Subcuestión de F-X7, ou decisión nova | NEEDS_ROLE_CONFIRMATION |
| DN-6·H (M-09) | Non | Si | Subidentificador DN-6c (autorización) | NEEDS_ROLE_CONFIRMATION |

---

## 9. Diferenzas respecto da versión anterior do rexistro

| Aspecto | Mestre | Phase 0 |
|---|---|---|
| Entradas, IDs e títulos | 97 | 97, idénticos |
| Estados e categorías | 20/28/40/5/4; 34/22/16/14/11 | **Iguais** |
| Campos | 13 | +`APPROVING_ROLE`, `ROLE_STATUS`, `DEPENDENCY_NOTES` e `PHASE0_NOTES`; +`EVIDENCE_PROVIDER` e `ORIGINAL_FORMULATIONS` cando procede |
| `DEPENDENCIES` | Mesturaba notas (S-2) | Só dependencias, con marcas (§0.5) |
| Marcas de dependencia | forte / débil | forte / débil / débil sen xustificar / condicional |
| Bloque E | Campos comúns lidos como parte de TR-15 (S-1) | Cabeceira propia e táboa de roles |
| F-X1a | «todas do bloque H» (S-3) | Corrixido |
| F-X6c | Sen código de orde (S-4) | «B5.2/B3-L, como F-X6b» |
| Orde nas entradas | — | F-X1a e F-X11 preparatorias; F-E4b e F-E5b despois de F-X1e |
| Elementos provisionais | Ningún | §3.7: PROPOSAL-A/B, F-X6a(a)/(b), DN-6·H, CAND-1..CAND-3 |
| Verificación | §4 | §4 ampliada |
| Ciclos (grafo) | «Seis», inexactos | 7 compoñentes efectivos (V1) e variantes (grafo §3.1) |

---

## 10. Recontos

### 10.1 Efectivos (rexistro mestre = copia Phase 0)

| Estado | N.º | Categoría | N.º |
|---|---|---|---|
| READY_FOR_APPROVAL | 20 | EDITORIAL | 34 |
| OPEN | 28 | TECHNICAL | 22 |
| BLOCKED | 40 | NORMATIVE | 16 |
| NEEDS_SOURCE | 5 | MIXED | 14 |
| DEFERRED | 4 | PUBLICATION | 11 |
| **Total** | **97** | **Total** | **97** |

### 10.2 Proposta de corrección estrutural

A Fase 0 **non cambia estados nin categorías**, polo que os recontos son os mesmos.

Como información, a regra §0.1 coas dependencias corrixidas daría outros estados, que **non se aplican** (grafo §6):
- coa lectura B1..B5 e só arestas xustificadas: F-E12 e F-X11 → BLOCKED; F-E22 e F-T1 → fóra de BLOCKED;
- se se confirmasen fortes as «sen xustificar»: ademais, F-X1a, F-X1b, F-X1d, F-X2, F-X4, F-X5, F-X8, F-T3a e F-T3b → BLOCKED.

### 10.3 Escenario condicionado (non efectivo)

**Condicións:** separación do BOR autorizada; K-1, K-2, K-3, K-4, K-5 e K-8 aceptadas; K-0 resolto como B1..B5.

| Cambio | De → a |
|---|---|
| K-1 F-E22 | BLOCKED → OPEN |
| K-2 F-T1 | BLOCKED → OPEN |
| K-3 F-X6c | BLOCKED → OPEN; MIXED → EDITORIAL |
| K-3 F-X6b | **Segue BLOCKED** por F-X1b e F-X1d (ID-D13). A categoría queda sen determinar |
| K-4 F-X12 | BLOCKED → OPEN |
| K-5 F-X14 | BLOCKED → DEFERRED |
| K-8 F-D2 | OPEN → READY_FOR_APPROVAL |

| Estado | Efectivo | Condicionado | | Categoría | Efectivo | Condicionado |
|---|---|---|---|---|---|---|
| READY_FOR_APPROVAL | 20 | 21 | | EDITORIAL | 34 | 35 |
| OPEN | 28 | 31 | | TECHNICAL | 22 | 22 |
| BLOCKED | 40 | 35 | | NORMATIVE | 16 | 16 |
| NEEDS_SOURCE | 5 | 5 | | MIXED | 14 | 13 |
| DEFERRED | 4 | 5 | | PUBLICATION | 11 | 11 |
| **Total** | 97 | 97 | | **Total** | 97 | 97 |

Comprobacións:
- OPEN: 28 + 4 (K-1, K-2, K-3 en F-X6c, K-4) − 1 (K-8) = 31;
- BLOCKED: 40 − 5 = 35.

**Diferenzas coa auditoría (OPEN 32, BLOCKED 34):** F-X6b segue BLOCKED (E-15).

**Variante:** se F-X6b pasase a EDITORIAL, EDITORIAL 36 e MIXED 12.

**PROPOSAL-A non conta:** con S-2 engadiría unha entrada (98).

**K-0a e K-0b** non entran no escenario porque non estaban entre as propostas da auditoría. Se se aplicasen coa lectura B1..B5, OPEN baixaría a 29 e BLOCKED subiría a 37.

---

## 11. Motivos do veredicto `PHASE0_REGISTER_PARTIAL`

A copia é **trazable**:
- ningún ID se perdeu nin se reutilizou;
- todas as entradas teñen rol ou `NEEDS_ROLE_CONFIRMATION`;
- os dez cambios e tres máis están documentados;
- o grafo coincide co rexistro.

Non é **estruturalmente limpa** por estes motivos:

1. **Cinco dependencias co tipo sen confirmar** (ID-D3, ID-D4, ID-D6, ID-D11 e ID-D12). Unha delas, ID-D6, xera o compoñente G, que ata a validación técnica coa distribución do BOR.
2. **A regra de bloques é ambigua** (K-0). Catro estados (F-E12, F-E22, F-X11 e F-T1) son incoherentes coa lectura máis plausible.
3. **17 roles sen confirmar e 14 con discrepancia** (DR-1).
4. **Cuestións sen representar como entradas:** DN-6·H e CAND-1..CAND-3. Non se poden incorporar sen autorización para crear IDs.
5. **Separación do BOR e de F-X6a** pendentes de autorización.
6. **Fontes ausentes:** táboa B9 da v0.1, Inv. 6.7 §8.2, Inv. 6.3.1 e definición da etiqueta «Declaración». Non existen ou falta crealos o catálogo de estados de identidade e os vectores HSB. Externas sen consultar: IBM Ideas e «Doc 7.4».
