# Changelog — Fase 0 (saneamento estrutural do rexistro mestre)

**Veredicto: `PHASE0_REGISTER_PARTIAL`** (motivos na reconciliación Phase 0, §11).

Este changelog describe cambios **na copia Phase 0**. Non se modificou ningún ficheiro do repositorio, nin as fontes, nin os informes anteriores. Ningún cambio aproba nin resolve decisións.

## 0. Estados do changelog

| Estado | Significado |
|---|---|
| `APPLIED_TO_PHASE0_COPY` | Aplicado na copia Phase 0, con fonte documental |
| `PROPOSED_NOT_APPLIED` | Proposto; non aplicado porque cambiaría estados, categorías ou tipo de dependencia sen autorización |
| `NEEDS_AUTHORIZATION` | Require autorización (novos IDs, separación de decisións, regra de bloques) |
| `NEEDS_SOURCE` | Require unha fonte ausente |
| `DEFERRED` | Adiado por depender doutra fase ou fonte |

## 1. Cambios

### 1.1 `APPLIED_TO_PHASE0_COPY`

| # | Cambio | Entradas | Fonte | Documento |
|---|---|---|---|---|
| A-01 | Campos `APPROVING_ROLE` e `ROLE_STATUS` en todas as entradas (66 VERIFIED, 14 SHARED, 17 NEEDS_ROLE_CONFIRMATION) | 97 | Rexistro anterior; cabeceira matriz D1–D11; Bloque E | Rexistro §0.3; reconciliación §6 |
| A-02 | Campo `EVIDENCE_PROVIDER` (AU e autoría das investigacións, separados do rol aprobador) | F-D5, DN-4 (en F-X8), DN-5, DN-7, DN-8a, DN-8b | Revisión de evidencia §10.2 | Rexistro |
| A-03 | Discrepancia DR-1 documentada (RT no rexistro anterior fronte a RP na cabeceira da matriz) | 14 entradas F-X | Rexistro anterior; matriz D1–D11 | Rexistro §0.3 |
| A-04 | Retiradas das frases de rol dos campos de orde | Varias | — | Rexistro |
| A-05 | S-1: cabeceira propia do Bloque E e táboa de roles BE | BE-C1..BE-C8, TR-15 | Bloque E revisado | Rexistro §3.5 |
| A-06 | S-2: notas retiradas de `DEPENDENCIES` e movidas a `DEPENDENCY_NOTES` | DN-5, F-E3, F-E1a | Texto do mestre | Rexistro; grafo §2.1 |
| A-07 | S-3: «todas do bloque H» corrixido | F-X1a | Texto do mestre | Rexistro |
| A-08 | S-4: código de orde de F-X6c | F-X6c | Paralelo a F-X6b | Rexistro |
| A-09 | ID-D1, ID-D2: F-X6a restaurada como *(débil)* con fonte | F-X3a, F-X3b | Matriz D5, D6, D11.1, D11.2 | Reconciliación §5.1 |
| A-10 | ID-D5: debilitamento F-X4 → F-X2 mantido, coa fonte na entrada | F-X4 | Matriz D11.1, D11.4, fila D4 | Reconciliación §5.1 |
| A-11 | ID-D3, ID-D4, ID-D6, ID-D11, ID-D12: relacións restauradas como *(débil sen xustificar)* (contan como fortes en ciclos e orde; non recalculan estados) | F-D1, F-T3a, F-X5, F-E4a, F-T3b | Rexistro anterior | Reconciliación §5 |
| A-12 | ID-D7..ID-D10 documentadas (orixe da dependencia) | F-E6a, F-E6e, F-E17, F-T2 | Rexistro anterior; auditoría; revisión técnica n.º 11 | Reconciliación §5.1 |
| A-13 | ID-D13: F-X6b → F-X1b, F-X1d (fortes) | F-X6b | Matriz D10c, D11.1, D11.2 | Reconciliación §5.2 |
| A-14 | PC-8: alternativas F-X8/DN-4 separadas por procedencia; retirada a atribución de (c) a DN-4 | F-X8 | Revisión §5.F | Reconciliación §3.2 |
| A-15 | Dependencia de aclaración da Inv. (AU) recuperada como non bloqueante | F-X8 | Revisión §10.2 | Reconciliación §3.2 |
| A-16 | Dúas consecuencias de B9 recuperadas (texto do mestre conservado) | F-D1/DN-1 | Revisión §5.A | Reconciliación §3.1 |
| A-17 | Formulacións orixinais (`ORIGINAL_FORMULATIONS` / `PHASE0_NOTES`) | F-D1/DN-1, F-X8/DN-4 | Rexistro anterior; revisión §10.2 | Rexistro |
| A-18 | Dependencia non-ID de recuperación documental | DN-8a, DN-8b | Revisión §10.2 | Reconciliación §3.4 |
| A-19 | Evidencia R-20 real (L547) incorporada | F-E8 | Auditoría de consistencia §3 | Reconciliación §7 (E-1) |
| A-20 | Notas K (sen cambio de estado): K-0a, K-0b, O-1b, reserva K-8, corrección K-3 | F-E12, F-X11, F-E18, F-D2, F-X6b | Este análise | Rexistro; grafo §6 |
| A-21 | Orde nova: nivel 0 (confirmacións estruturais); F-X1a e F-X11 preparatorias; F-E4b, F-E5b despois de F-X1e | Varias | Este análise | Grafo §4 |
| A-22 | Ciclos recalculados (variantes V1–V7) e lista de «seis ciclos» corrixida | — | Este análise | Grafo §3 |
| A-23 | Elementos provisionais rexistrados sen ID definitivo (§3.7): PROPOSAL-A/B, F-X6a(a)/(b), DN-6·H, CAND-1..CAND-3 | — | Análise do BOR; matriz M-09; arquitectura | Rexistro §3.7 |
| A-24 | Historial de erros E-1..E-3, E-8..E-17 | — | — | Reconciliación §7 |

### 1.2 `PROPOSED_NOT_APPLIED`

| # | Proposta | Efecto se se aplicase | Quen decide |
|---|---|---|---|
| P-01 | K-1: F-E22 BLOCKED → OPEN | Estado | NEEDS_ROLE_CONFIRMATION |
| P-02 | K-2: F-T1 BLOCKED → OPEN | Estado | Ídem |
| P-03 | K-3: F-X6c → OPEN/EDITORIAL (F-X6b segue BLOCKED por ID-D13) | Estado e categoría | Ídem |
| P-04 | K-4: F-X12 BLOCKED → OPEN | Estado; rompe G | Ídem |
| P-05 | K-5: F-X14 BLOCKED → DEFERRED | Estado | Ídem |
| P-06 | K-6, K-7, K-9..K-13 (notas e reclasificacións da auditoría) | Ver auditoría de consistencia §5 | Ídem |
| P-07 | K-8: F-D2 OPEN → READY_FOR_APPROVAL, coa reserva de Inv. 6.7 §8.2 | Estado | Ídem |
| P-08 | K-0a: F-E12 → BLOCKED; K-0b: F-X11 → BLOCKED (só baixo a lectura B1..B5) | Estado | Depende de K-0 |
| P-09 | PC-3 (dependencias do núcleo C1+C2) | Ciclos (V5) | RT |
| P-10 | ID-D6 restaurada formalmente como forte | Mantén G | RT |
| P-11 | Confirmar o tipo das outras catro «sen xustificar» (ID-D3, ID-D4, ID-D11, ID-D12) | Ciclos R1, R2; estados | RT / RP |
| P-12 | PC-13: reclasificación do inventario (R-20 UNSUPPORTED parcial) | Inventario | — (non se modifica o inventario) |

### 1.3 `NEEDS_AUTHORIZATION`

| # | Asunto | Motivo |
|---|---|---|
| N-01 | Separación do BOR en PROPOSAL-A (alcance; RP+RT propostos) e PROPOSAL-B (distribución; TD proposto); as seis preguntas titulares mantéñense | Crea IDs; altera G |
| N-02 | Subdivisión de F-X6a en F-X6a(a) e F-X6a(b) | Crea IDs |
| N-03 | DN-6·H → posible DN-6c | Crea ID |
| N-04 | CAND-1 (Doc 7.4), CAND-2 (L564), CAND-3 (estados B5.7) | Posibles decisións novas |
| N-05 | K-0: regra de bloqueo (bloque = B1..B5 ou subbloque) | Afecta catro estados; a lectura por subbloque contradí B1.2 |
| N-06 | Confirmación de 17 roles e resolución de DR-1 (14 entradas) | Roles |
| N-07 | Consulta de fontes externas (IBM Ideas, «Doc 7.4») | Fóra do repositorio |

### 1.4 `NEEDS_SOURCE`

| # | Fonte ausente | Afecta a |
|---|---|---|
| S-01 | Táboa B9 da v0.1 | F-D1/DN-1 |
| S-02 | Inv. 6.7 §8.2 | F-X14, F-D2 (en parte) |
| S-03 | Inv. 6.3.1 | Entradas NEEDS_SOURCE do mestre |
| S-04 | Definición da etiqueta «Declaración» | DN-6b |
| S-05 | Catálogo de estados de identidade; vectores HSB | F-X1c, F-X1e; CAND-3 |

### 1.5 `DEFERRED`

| # | Asunto | Motivo |
|---|---|---|
| D-01 | F-X14 | Depende de Inv. 6.7 §8.2 (ausente) |
| D-02 | F-X1c, F-X1e | Estado DEFERRED do mestre; arrastran F-E18 (O-1b), F-E4b, F-E5b |
| D-03 | F-X6b/F-X6c (cambios de estado) | Condicionados á separación do BOR e a ID-D13 |

## 2. Recontos

| | READY | OPEN | BLOCKED | NEEDS_SOURCE | DEFERRED | EDITORIAL | TECHNICAL | NORMATIVE | MIXED | PUBLICATION |
|---|---|---|---|---|---|---|---|---|---|---|
| Efectivo (mestre = Phase 0) | 20 | 28 | 40 | 5 | 4 | 34 | 22 | 16 | 14 | 11 |
| Estrutural (Phase 0) | 20 | 28 | 40 | 5 | 4 | 34 | 22 | 16 | 14 | 11 |
| Condicionado (non efectivo) | 21 | 31 | 35 | 5 | 5 | 35 | 22 | 16 | 13 | 11 |

## 3. Lista de validación final (§12)

| # | Comprobación | Resultado |
|---|---|---|
| V-01 | 97 IDs do mestre presentes na copia; ningún perdido, novo ou duplicado | OK (`phase0chk.js`) |
| V-02 | Títulos idénticos ao mestre | OK |
| V-03 | Estados e categorías sen cambios (20/28/40/5/4; 34/22/16/14/11) | OK |
| V-04 | Cada entrada ten exactamente un `APPROVING_ROLE` e un `ROLE_STATUS` | OK |
| V-05 | Ningún rol deducido; roles sen fonte marcados NEEDS_ROLE_CONFIRMATION | OK (17) |
| V-06 | Ningunha liña de alternativas ou consecuencias do mestre perdida | OK (0) |
| V-07 | F-X8/DN-4 separadas por procedencia; dependencia AU restaurada | OK |
| V-08 | M-09 recuperada (DN-6·H, provisional) | OK |
| V-09 | Dúas consecuencias de F-D1/DN-1 recuperadas | OK |
| V-10 | Os dez cambios de dependencias documentados con todos os campos pedidos | OK (+3 novos) |
| V-11 | F-X5 → F-X12 non queda debilitada en silencio | OK (*débil sen xustificar*, conta como forte) |
| V-12 | Ningunha dependencia a ID inexistente | OK (150 arestas) |
| V-13 | Grafo e rexistro coinciden en arestas | OK |
| V-14 | Ciclos recalculados; antes e despois documentados | OK |
| V-15 | BOR: PROPOSAL-A/B sen IDs definitivos; seis preguntas titulares conservadas | OK |
| V-16 | F-X6a: subdivisión analizada con IDs provisionais | OK |
| V-17 | K-0..K-13 sen cambios de estado | OK |
| V-18 | Orde nova validada sen violacións fóra de SCC | OK (V5: 0; V4: 2 internas; V1: 4 internas) |
| V-19 | Decisións omitidas só con IDs provisionais | OK |
| V-20 | Sen vocabulario APPROVED/RESOLVED como estado | OK (0 usos como estado; só mencións de control) |
| V-21 | Sen valores de laboratorio nin identificadores reais | OK (escáner: 0 patróns orixinais; xenéricos só falsos positivos: números de fila, N-37, T1, «usuaria» herdado do mestre) |
| V-22 | Repositorio, fontes e informes anteriores sen modificar | OK (refs e working tree iguais; hashes do mestre iguais) |
| V-23 | Estrutura limpa sen pendentes | **NON**: tipos sen confirmar, roles pendentes, G sen romper → PARTIAL |
