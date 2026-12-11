> **BORRADOR NON APROBADO.** Este documento é un borrador publicado para revisión. Non é unha arquitectura aprobada e non debe tomarse como especificación definitiva.
>
> **Decisións abertas.** Hai decisións sen resolver que afectan a este documento. Están rexistradas en [`docs/decisions/open/`](../decisions/open/). Ningunha delas está aprobada.
>
> **Documentos internos non publicados.** As referencias á Investigación 6.8.1, a GOLD-FULL e ao borrador reducido (BOR) remiten a documentos internos que non forman parte desta distribución. As regras que dependen deles non se deben considerar verificables publicamente.

---

# Fases A e B — Análise e arquitectura (revisión crítica) — versión pública consolidada

| Campo | Valor |
|---|---|
| Versión | **0.3 — versión pública consolidada.** Reúne a v0.3 e o contido vixente da v0.2 ao que esta remitía. Non é unha nova revisión arquitectónica. A v0.2 non se inclúe na distribución pública. A v0.1 non se puido recuperar como documento independente (ver `docs/IMPORT_STATUS.md`) |
| Data | 2026-11-27 (v0.3). Consolidación pública: 2026-12-10 |
| Estado | **PROPOSED** (proposta en revisión) na data da v0.3. Nesa data non había código nin implementación, e para preparar a versión non se executou ningunha proba nin orde en SISTEMA-LAB nin en SISTEMA-APP. Este documento describe o estado nesa data. As decisións de implementación posteriores rexístranse na documentación da rama de desenvolvemento e non forman parte desta arquitectura |
| Base | v0.2 e as súas fontes (o contido vixente da v0.2 incorpórase neste documento); observacións do 27-11-2026; verificación documental adicional do 27-11-2026 (identidade do sistema) |
| Non modifica | Ningún outro documento do proxecto. GOLD-FULL v0.1.3, Investigación 6.8.1, protocolo F1-01, corpus, `PGM-LAB-01` e MBR-LAB-01 quedan sen cambios |

**Nota editorial (versión pública).** Este documento consolida o contido arquitectónico vixente da v0.3 para facilitar a súa distribución pública, sen modificar as decisións técnicas aprobadas nin as propostas. A v0.3 orixinal era diferencial: as seccións que non aparecían na táboa 0.3 eran idénticas á v0.2, e as modificadas substituían enteiramente ás da v0.2 co mesmo número. Aquí todas as seccións vixentes están completas, de modo que o documento se pode ler sen acceso á v0.2. As mencións á v0.2 e á v0.1 que permanecen indican a procedencia dunha decisión ou dunha corrección; non remiten a contido que falte. Os nomes de cliente, sistemas, bibliotecas, perfís e obxectos de laboratorio son etiquetas públicas, e os detalles de acceso omítense.

**Documentos citados.** Os conceptos que este documento reutiliza doutros documentos resúmense nas táboas correspondentes. O detalle normativo segue nos documentos de orixe. A táboa describe a situación documental coñecida na data da consolidación (2026-12-10). **Non constitúe unha autorización de distribución** e non implica que cada documento estea dispoñible na distribución pública:

| Documento | Ruta no repositorio | Situación coñecida |
|---|---|---|
| Especificación do proxecto | `docs/specification/PROJECT_SPECIFICATION.md` | Presente no repositorio |
| RESEARCH_BASELINE | `docs/research/RESEARCH_BASELINE.md` | Presente no repositorio |
| Decisións e cuestións abertas (R1–R9) | `docs/decisions/DECISIONS_AND_OPEN_QUESTIONS.md` | Presente no repositorio |
| Plan de validación e probas | `docs/testing/VALIDATION_AND_TEST_PLAN.md` | Presente no repositorio |
| GOLD-FULL v0.1.3 | `docs/research/GOLD-FULL_v0.1.3.md` | Presente no repositorio. Distribución pública pendente de confirmar a procedencia e a titularidade |
| Investigación 6.8.1 (Inv. 6.8.1) | `docs/research/Investigacion_6.8.1_rev_MBR-LAB-01_Fase1.md` | Presente no repositorio. Excluída provisionalmente da futura distribución pública, pendente dunha posible versión reducida e saneada. As referencias a ela neste documento indican procedencia |
| Protocolo F1-01: rexistro P0 e Proposta B-16 | `docs/testing/F1-01/` | Presente no repositorio en versión saneada. Distribución pública non decidida |
| Decisións de implementación de I-1 | `docs/decisions/I-1_IMPLEMENTATION_DECISIONS.md` | Só na rama de desenvolvemento (`stage-b-closed`). Non é dependencia desta arquitectura |
| Arquitectura v0.2 | — | Non distribuída. O seu contido vixente incorpórase neste documento |
| Arquitectura v0.1 | `docs/architecture/archive/ARCHITECTURE_PHASE_A_B_v0.1.md` | Non recuperada: o ficheiro só contén un marcador |

---
## 0. Revisión crítica da v0.1 e convención de etiquetas

### 0.1 Erros da v0.1

| # | Erro da v0.1 | Consecuencia | Corrección na v0.2 |
|---|---|---|---|
| E-1 | **Ignorou o modelo xa existente na documentación do proxecto** (GOLD-FULL v0.1.3, Investigación 6.8.1). Propuxo entidades novas (`source_member`, `content_hash`, `ExtractionRun`…) sen relacionalas con `UnitId`, `UnitVersionId`, `SourceCapture`, `CompileRun`, `compiled_version_link` nin `SOURCE_VALIDITY` | Dúas nomenclaturas paralelas, e risco de contradicións silenciosas | §B5 reutiliza a nomenclatura existente e só engade o que falta (sistema, obxecto, inventario, cobertura, referencias de catálogo) |
| E-2 | Escribiu "H-01: `ALIAS-SSH-A` apunta ao laboratorio" como hipótese principal | Era falsa: **`ALIAS-SSH-A` conecta con SISTEMA-APP** | §A1 e §B2 |
| E-3 | Recomendou JTOpen como transporte principal sen proba comparativa e sen ter en conta a evidencia de SSH | Decisión prematura | §B3: proba comparativa PoC-T con criterios explícitos |
| E-4 | Tratou "só lectura" como un problema de QTEMP e de `DSPPGMREF`. Non tivo en conta que **o método de captura xa probado no laboratorio (R-SQL-HEX) crea un alias persistente** na biblioteca analizada | O método actual non se pode usar en SISTEMA-APP tal como está | §B6: inventario operación por operación |
| E-5 | Non identificou efectos secundarios fóra de QTEMP (paquetes SQL, spool, ficheiros no IFS, historial do shell, bloqueos) | Unha definición de "só lectura" incompleta | §B6.7 (§B6.2 na numeración da v0.2) |
| E-6 | O inventario estaba descrito por táboas, non por **feito extraíble**, e non distinguía catálogo, outras operacións e o non validado | Non se podía usar como alcance | §B4 |
| E-7 | Etiquetas propias ([Doc], [Probado]…) distintas das da documentación do proxecto (CD, CD-R, CE, INF, PV) | Confusión de niveis de evidencia | §0.2 |
| E-8 | Para `PROGRAM_INFO` non indicou que as columnas de fonte só aplican a OPM | Inventario de compilación incorrecto para ILE | §B4.6 |

### 0.2 Etiquetas deste documento e correspondencia coa documentación do proxecto

| Etiqueta | Significado neste documento | Equivalente na documentación do proxecto |
|---|---|---|
| **Confirmado (Doc)** | Documentación IBM ou repositorio oficial consultados durante a elaboración do documento, con ligazón | CD |
| **Confirmado (Declaración)** | Declaración expresa, non acompañada de evidencia primaria conservada na documentación do proxecto | Declaración (como en Inv. 6.8.1 §21.1) |
| **Probado** | Observado nunha execución real. Indícase se a evidencia é **primaria conservada** ou **transcrita** | CE / CE (transcrita) |
| **Inferido** | Dedución técnica razoable sen fonte directa | INF |
| **Hipótese** | Suposición que se formula para probala | — (PV con proba proposta) |
| **Proposta** | Decisión de deseño proposta neste documento | Proposta |
| **Pendente de validación** | Falta documentación ou proba | PV / CD-R pendente de cotexo |

Estados de decisión empregados nas seccións de decisións e de estado: **APPROVED** (aprobada), **PROPOSED** (proposta, aínda non aprobada), **PENDING** (pendente de decisión) e **REJECTED** (descartada). Nas táboas técnicas, «Proposta» equivale a PROPOSED. «Pendente» indica falta de validación (PV), salvo que se refira expresamente a unha decisión, caso no que equivale a PENDING. O estado dunha decisión non se confunde co estado de validación dunha evidencia.

Nota: os resultados sobre `LIBLAB/QRPGLESRC(MBRLAB01)` do 25-11-2026 son **Probado (transcrito)**, non evidencia primaria (Proposta B-16, 27.1).

---


### 0.3 Cambios v0.2 → v0.3

Tipo: **D** = cambia unha decisión ou unha regra; **F** = só cambia a formulación (mesmo contido normativo, máis preciso).

| # | Observación | Motivo | Seccións | Tipo |
|---|---|---|---|---|
| V3-1 | Seguridade | A v0.2 presentaba `STRICT_READ_ONLY` como se garantise o comportamento no servidor. A allowlist do cliente non é unha fronteira de seguridade no IBM i | B6 (reescrita: B6.1–B6.4 e nova B6.7) | **F** na definición do modo. **D** na regra nova: para usar SISTEMA-APP, o perfil IBM i debe cumprir uns requisitos mínimos (B6.4) |
| V3-2 | Pegada | En B6.5, a v0.2 dicía que "só `NO_FOOTPRINT_OBSERVED` permite o uso en modo estrito". Iso podía lerse como que un resultado do laboratorio habilita o método en SISTEMA-APP | B3.4 (regra 1), B6.5, nova B6.6 | **D**: a pegada observada en SISTEMA-LAB pasa a ser condición necesaria e **non suficiente**. Engádese unha autorización por método e destino |
| V3-3 | Identidade | P-00 mesturaba nome de sistema, hostname e consulta SQL nun só "nome" | A1.2 (P-00), B5.1 | **D**: identificadores distintos, cada un coa súa fonte. Só se compara o mesmo identificador entre canles |
| V3-4 | Inventario | B4 definía o alcance, pero non unha orde de implementación verificable | Nova B4.12 (incrementos I-1..I-6); B4.1–B4.11 sen cambios | **D** nova sobre a orde. O alcance funcional non cambia |
| V3-5 | Implementación | B9 bloqueaba todo o desenvolvemento ata completar PoC-T | B9 (reescrita) | **D**: pista local con datos sintéticos permitida; conexión real bloqueada por portas G-1..G-6 |
| V3-6 | Modelo B5 | As entidades novas non tiñan invariantes explícitas, e unha parte da v0.2 contradicía Inv. 6.8.1 | B5.3 (corrección), B5.5, B5.7, nova B5.10 | **D** na corrección de B5.3 (ver C-12). **F** no resto: as invariantes fan explícito o que xa se pretendía |
| V3-7 | Autocrítica | Revisión da propia v0.2 | A2 (nova C-12), B5.3 | **D** (ver C-12) |

**C-12 — Contradición da v0.2 con Inv. 6.8.1 (corrixida).**
- A v0.2 propuña un estado novo, `CAPTURE_METHOD_VALIDATED_ELSEWHERE`, para as capturas de SISTEMA-APP.
- Inv. 6.8.1 §26.4.5 di que `CAPTURE_METHOD_UNVALIDATED` só se elimina con C-1 e C-4 en PASS **sobre o propio membro de validación**, e o seu alcance limítase a ese sistema e CCSID ("Alcance dun PASS", §26.4).
- Un estado que substituíse `UNVALIDATED` en SISTEMA-APP contradiría ese alcance.
- **Corrección:** as capturas de SISTEMA-APP conservan `CAPTURE_METHOD_UNVALIDATED`. Ligan, como **atributo informativo**, a validación feita noutro sistema (B5.3). Retírase o estado `CAPTURE_METHOD_VALIDATED_ELSEWHERE`.

---

# FASE A — Análise

## A1. Feitos de partida

### A1.1 Máquinas

| ID | Feito | Etiqueta |
|---|---|---|
| F-01 | **SISTEMA-LAB** é a máquina de laboratorio, IBM i 7.4 | Confirmado (Declaración) |
| F-02 | **SISTEMA-APP** é a máquina que contén as bibliotecas LIB-APP-01, LIB-APP-02, LIB-APP-03, LIB-APP-04 e LIB-APP-05, IBM i 7.5 | Confirmado (Declaración) |
| F-03 | Unha configuración do ambiente de desenvolvemento (`ALIAS-SSH-A`) apunta a **SISTEMA-APP** e non ao laboratorio | Confirmado (Declaración). Detalles de acceso omitidos na versión pública |
| F-04 | O ambiente de desenvolvemento ten conectividade con SISTEMA-APP para operacións de lectura | Confirmado (Declaración). Método e detalles de acceso omitidos na versión pública. Que operacións concretas se executaron e con que resultado: **Pendente** (non hai rexistro na documentación do proxecto) |
| F-05 | Conectividade remota directa con SISTEMA-LAB | **Pendente de validación**: non consta. Detalles omitidos na versión pública |
| F-06 | ACS Run SQL Scripts funciona contra o laboratorio (execucións do 23 e do 25-11-2026) | Probado (transcrito) |
| F-07 | ACS Run SQL Scripts usa o controlador JDBC do Toolbox | Inferido (Inv. 6.8.1 §26.2) |
| F-08 | Por tanto, **desde o ambiente de desenvolvemento chégase á base de datos do laboratorio por unha canle de base de datos** | Inferido de F-06 + F-07. Detalles de rede e configuración omitidos na versión pública |
| F-09 | Acceso á base de datos de SISTEMA-APP desde o ambiente de desenvolvemento | **Pendente de validación** |
| F-10 | SISTEMA-APP e a aplicación CLIENTE-A son a mesma aplicación | **Non confirmado.** Non se asume |
| F-11 | Nome de sistema que devolve cada máquina (o que verá a garda de identidade) | **Pendente**: non rexistrado. Inv. 6.8.1 §27.1 xa sinala que non se rexistrou o nome do sistema do laboratorio |

### A1.2 H-01 e P-00 (revisados na v0.3)

**H-01 (formulada na v0.2; sen cambios na v0.3):** *Ningún alias, perfil ou configuración por defecto do ambiente de desenvolvemento debe apuntar a SISTEMA-APP.*
- Na data da v0.3, estaba vulnerado: unha configuración do ambiente (`ALIAS-SSH-A`) apuntaba a SISTEMA-APP.
- Proposta: aliases inequívocos por máquina (`sistema-lab`, `sistema-app-ro`) e retirar `ALIAS-SSH-A` ou deixalo sen uso (porta G-2, B9.2). É un cambio na configuración do ambiente de desenvolvemento, non no IBM i.
- A ferramenta non acepta un alias como identidade.

**P-00 (revisado):** *Rexistrar, só con lectura, os identificadores de cada máquina, cada un coa súa fonte, e comparar só identificadores do mesmo tipo.*

#### A1.2.1 Identificadores distintos

| ID | Identificador | Que identifica | Fonte candidata | Etiqueta |
|---|---|---|---|---|
| ID-SYS | **Nome do sistema IBM i** (atributo de rede SYSNAME) | O sistema ou partición IBM i a efectos de rede SNA/APPN e de nomes do sistema | Ordes de atributos de rede (DSPNETA/RTVNETA). Servizo SQL `QSYS2.NETWORK_ATTRIBUTE_INFO`, que require 7.4 SF99704 nivel 25 / 7.5 SF99950 nivel 4 | Atributo e descrición: Confirmado (Doc 7.3). Requisito PTF da vista: Confirmado (Doc). Nome da columna que contén SYSNAME: **Pendente** |
| ID-RDB | **Nome da base de datos relacional local** (\*LOCAL) | A entrada \*LOCAL do directorio RDB de Db2 for i | `CURRENT SERVER` / `DATABASE()` | Por defecto coincide co nome do sistema, pero pódese asignar outro: Confirmado (Doc 7.4). Se falta a entrada \*LOCAL, o sistema pode creala co "Current system name" de DSPNETA: Confirmado (Doc). `DATABASE()` devolve o mesmo que CURRENT SERVER: Confirmado (Doc 7.1) |
| ID-HOST | **Hostname TCP/IP** | O nome de host da configuración TCP/IP | Configuración TCP/IP; en PASE, unha orde tipo `uname -n` | **Pendente**: fonte e relación con SYSNAME sen verificar. **Non se compara con ID-SYS** |
| ID-SER | **Número de serie** | A máquina física (servidor) | `QSYS2.SYSTEM_STATUS_INFO.SERIAL_NUMBER`, engadida en 7.4 SF99704 nivel 7 | Confirmado (Doc). Que varias particións do mesmo servidor compartan o número de serie: Inferido. **Por iso non identifica unha partición por si só** |
| ID-VSER | Número de serie virtual | Asignación de serie virtual, se existe | `SYSTEM_STATUS_INFO`, desde 7.5 SF99950 nivel 5 / 7.4 SF99704 nivel 26 | Confirmado (Doc). Nome da columna: Pendente |
| ID-PART | **Identificador da partición** | A partición lóxica dentro do servidor | `SYSTEM_STATUS_INFO.PARTITION_UUID`, desde 7.5 SF99950 nivel 12 (e 7.6). **Non hai referencia para 7.4** | Confirmado (Doc) para 7.5. Número ou nome de partición noutra columna: Pendente |
| ID-SSH | **Chave de host SSH** (impresión dixital (fingerprint) do servidor SSH) | O servidor SSH ao que nos conectamos | Cliente SSH do PC (known_hosts) | Proposta. Identifica a canle, non o sistema IBM i |
| — | Enderezo IP ou nome DNS usado para conectar | Unha ruta de rede | Configuración do cliente | **Non é identidade.** Só se rexistra |

#### A1.2.2 Regras de comparación (Proposta)

1. **Comparación entre canles:** só se compara o **mesmo identificador** obtido por canles distintas. Exemplos:
   - ID-SYS lido pola vista SQL a través de JDBC e pola mesma vista a través de Qshell `db2`;
   - ID-SER polas dúas canles.
   Unha discrepancia no mesmo identificador → **deter**.
2. **Identificadores distintos non se comparan para igualdade.** Que ID-HOST ≠ ID-SYS ou ID-RDB ≠ ID-SYS é un dato normal, e rexístrase sen ser un erro.
3. **Identidade esperada dun perfil** (`expected_identity`). É un conxunto, non un nome:
   - **Obrigatorios:** ID-SYS e ID-SER, se as capacidades o permiten.
   - **Discriminador de partición:** ID-PART se está dispoñible (7.5 co PTF). En 7.4, ID-SYS actúa como discriminador ata coñecer outra fonte. Rexístrase a debilidade.
   - **De canle:** ID-SSH para as canles SSH.
   - **Informativos:** ID-RDB, ID-HOST, ID-VSER.
4. **Separación entre máquinas:** os perfís SISTEMA-LAB e SISTEMA-APP deben diferir polo menos en ID-SYS. Se coinciden en ID-SYS (dous sistemas co mesmo nome) e non hai outro discriminador que difira, **deter** e decidir con intervención humana.
5. **Capacidade insuficiente:** se un identificador obrigatorio non se pode obter (por exemplo, falta o PTF), a garda rexístrao como `UNAVAILABLE`. Úsase o resto e **declárase** a identidade como debilitada. Non se substitúe por outro identificador en silencio.
6. **Cambio dun identificador obrigatorio** entre sesións do mesmo perfil → deter. Non se actualiza `expected_identity` automaticamente.

#### A1.2.3 Pasos de P-00

| Paso | Máquina | Canle | Contido | Etiqueta |
|---|---|---|---|---|
| P-00a | SISTEMA-APP | SSH actual | Lectura de ID-SYS, ID-SER e ID-PART pola vía que se valide primeiro no laboratorio; impresión dixital (fingerprint) SSH | Pendente. **Non se executa** ata ter os aliases separados (H-01) e o método validado en SISTEMA-LAB |
| P-00b | SISTEMA-LAB | ACS (JDBC) | Lectura dos identificadores dispoñibles e do nivel de PTF que condiciona cada servizo | Pendente |
| P-00c | SISTEMA-LAB | SSH, se existe | O mesmo que P-00b, para comparar canles | Pendente (F-05) |
| P-00d | — | — | Aplicar as regras de A1.2.2 e fixar `expected_identity` de cada perfil | Pendente |

Orde recomendada: P-00b → P-00c → P-00d (laboratorio) → P-00a (SISTEMA-APP, cando o permitan as portas de B9).

## A2. Contradicións e tensións

| ID | Contradición | Estado | Tratamento |
|---|---|---|---|
| C-01 | A documentación previa do proxecto fala de CLIENTE-A; a especificación nova, de SISTEMA-APP/LIB-APP-\* | **Aberta** | Tratar SISTEMA-APP como perfil propio. `PROJECT_SPECIFICATION.md` debe engadir SISTEMA-APP sen identificalo con CLIENTE-A |
| C-02 | SSH dá un shell; a especificación pide unha lista controlada de operacións | Mantense | A allowlist só controla o noso cliente. O límite real é a autoridade do perfil de usuario empregado na conexión (§B6.4) |
| C-03 | "Só lectura" vs operacións que crean obxectos | **Reformulada** | §B6: catro clases de efecto e dous modos |
| C-04 | "Inventario completo" vs autorización | Mantense | Cobertura como entidade de primeira clase (§B5.7) |
| C-05 | "Regras de negocio" vs determinismo | Mantense | Só regras candidatas, fóra do MVP |
| C-06 | Alcance do MVP pegado vs `PROJECT_SPECIFICATION.md` | Mantense | Detección de capacidades dentro; CL fóra da primeira vertical |
| C-07 | Java vs Node | Mantense, desacoplada do transporte | §B8 |
| **C-09** | O único alias SSH probado apunta a SISTEMA-APP, pero o desenvolvemento debe facerse no laboratorio | **Nova** | H-01, P-00 e perfís separados (§B2) |
| **C-10** | O método de captura do laboratorio (R-SQL-HEX) crea un alias SQL **persistente** na biblioteca analizada; en SISTEMA-APP iso está prohibido | **Nova** | Na ferramenta, R-SQL-HEX só é válido en modo LAB. En SISTEMA-APP necesítase un método que non cree obxectos e que demostre a mesma fidelidade (§B3) |
| **C-11** | Modelo da v0.1 vs GOLD-FULL/6.8.1 | **Nova, resolta** | §B5 adopta a nomenclatura existente |
| **C-12** | A v0.2 creaba `CAPTURE_METHOD_VALIDATED_ELSEWHERE`, en contradición co alcance do PASS de Inv. 6.8.1 §26.4–26.4.5 | **Nova (v0.3), resolta** | Retírase o estado; ver 0.3 e B5.3 |

## A3. Riscos

Complementan R1–R9 de `DECISIONS_AND_OPEN_QUESTIONS.md`.

| ID | Risco | Mitigación |
|---|---|---|
| R10 | Execución na máquina equivocada (C-09) | Garda de identidade obrigatoria; perfís sen valor por defecto; o perfil SISTEMA-APP en modo `STRICT_READ_ONLY` (§B2) |
| R11 | O transporte escollido no laboratorio non está dispoñible en SISTEMA-APP (portos, servizos) | PoC-T mide tamén os prerrequisitos. A arquitectura admite un provedor por capacidade (§B3.5) |
| R12 | Saídas de texto de Qshell ou PASE sen formato contractual | Medido en PoC-T (criterio K-5) |
| R13 | Reproducibilidade imposible se a análise le do IBM i | Snapshot inmutable (§B1) |
| R14 | Diferenzas 7.4/7.5 en servizos e columnas | Perfil de capacidades por execución; P0 (como en Inv. 6.8.1 §26.3) antes de cada catálogo |
| R15 | Asumir que o laboratorio representa SISTEMA-APP | Validación final en SISTEMA-APP só con operacións autorizadas de modo estrito |
| R16 | Fontes do cliente fóra do seu ámbito | Snapshots de SISTEMA-APP fóra de Git e da documentación compartida do proxecto |
| **R17** | Un método válido no laboratorio non o é en SISTEMA-APP porque crea obxectos (C-10) | Requisito de *pegada cero* medido en PoC-T (K-1) |
| **R18** | Efectos secundarios non obvios: paquetes SQL, spool, historial do shell, entradas de auditoría, bloqueos sobre membros en uso | Inventario de operacións (§B6.7) e proba de pegada (§B6.5) |
| **R19** | A lectura dun membro abre o ficheiro e pode competir cun traballo de produción que necesite acceso exclusivo | Hipótese de baixo impacto. Pendente: rexistrar bloqueos e mensaxes; xanelas de extracción acordadas para SISTEMA-APP |

## A4. Decisións técnicas

| ID | Decisión | Estado (formulado na v0.2, vixente na v0.3) |
|---|---|---|
| D-01 | Linguaxe do backend | Proposta: Java 21. Independente de D-02 (§B8) |
| **D-02** | Transporte cara a IBM i | **Non se pecha.** Substitúese por PoC-T (§B3). Pódese escoller un transporte distinto por capacidade |
| D-03 | Definición de "só lectura" | **Proposta reformulada:** dous modos, LAB e STRICT_READ_ONLY. En STRICT, nin sequera QTEMP (§B6.3) |
| **D-04** | Método de lectura de membros | **Non se pecha.** Candidatos M1–M5 en PoC-T. R-SQL-HEX segue sendo o método de referencia do laboratorio segundo F1-01 |
| D-05 | Parser RPG | Sen cambios: depende da PoC de parsers de Inv. 6.8.1 |
| D-06 | Persistencia | Proposta: SQLite |
| D-07/D-08 | Frontend e grafos | Proposta: React + TS + Vite; Cytoscape.js |
| D-09 | Credenciais | Proposta: pedilas en cada sesión e gardalas só en memoria; chave SSH distinta por máquina |
| **D-10** | Identidade de sistema | Proposta: `SystemId` lóxico asignado por nós + identidade observada verificada (§B5.1) |
| **D-11** | Encarnación de obxectos | Proposta: distinguir un obxecto borrado e recreado co mesmo nome (§B5.2) |

---

# FASE B — Arquitectura

## B1. Principio estrutural (mantense da v0.1)

Hai dous momentos separados:
- **En liña:** só no módulo de extracción, só operacións permitidas polo modo do perfil, e o resultado é sempre un **snapshot inmutable**.
- **Fóra de liña:** normalización, parsing, resolución e grafo. Traballan sobre o snapshot e **nunca** se conectan ao IBM i.

Isto concorda co principio de Inv. 6.8.1 de conservar as saídas nativas íntegras e normalizar despois cunha regra versionada (§7.2.1). Etiqueta: Proposta.

## B2. Perfís de conexión e separación de máquinas

### B2.1 Contido dun perfil (Proposta)

| Campo | Laboratorio | SISTEMA-APP |
|---|---|---|
| `profile_id` | `LAB-SISTEMA-LAB` | `TGT-SISTEMA-APP` |
| `system_id` (lóxico) | `SISTEMA-LAB` | `SISTEMA-APP` |
| `expected_identity` | Resultado de P-00b/c | Resultado de P-00a |
| `expected_release` | 7.4 | 7.5 |
| `mode` | `LAB` | `STRICT_READ_ONLY` |
| `transports` | Os que gañen PoC-T | Só os que pasen K-1 en modo estrito |
| `ssh_host_alias` | `sistema-lab` (se existe SSH) | `sistema-app-ro` |
| `allowed_libraries` | `LIB-LAB` e as bibliotecas de laboratorio autorizadas | LIB-APP-01, LIB-APP-02, LIB-APP-03, LIB-APP-04, LIB-APP-05 |
| `snapshot_root` | Cartafol de laboratorio | **Cartafol separado**, excluído de Git |
| Credenciais | Non se gardan no perfil | Non se gardan no perfil; chave SSH propia |

### B2.2 Regras (Proposta)

1. Non hai perfil por defecto. Cada orde indica o perfil.
2. Despois de conectar, e antes de calquera operación, compróbase a identidade observada contra `expected_identity`. Se non coincide, a sesión péchase e o intento rexístrase.
3. Un snapshot leva o `profile_id` e a identidade observada. Non se poden mesturar snapshots de perfís distintos nunha mesma `AnalysisRun`.
4. O modo vai no perfil, non nun parámetro da orde. Para pasar SISTEMA-APP a LAB hai que editar o perfil, non abonda cunha opción.
5. A biblioteca permitida compróbase antes de enviar a operación.

## B3. Conectividade: proba comparativa PoC-T (laboratorio)

**Obxectivo:** escoller, con evidencia, o transporte para cada **capacidade** (metadatos de catálogo, lectura de membros e, en modo LAB, referencias compiladas), e saber cales se poden usar en modo estrito. **Só en SISTEMA-LAB.**

### B3.1 Candidatos de transporte

| ID | Transporte | Que se executa | Prerrequisitos | Etiqueta |
|---|---|---|---|---|
| T-1 | SSH + Qshell `db2` | SQL de catálogo como orde non interactiva | Servidor SSH en SISTEMA-LAB (F-05) | A utilidade `db2` executa sentenzas SQL mediante CLI: Confirmado (Doc 7.1). Vixencia en 7.4 e formato da saída: Pendente |
| T-2 | JDBC JTOpen | SQL de catálogo | Portos do host server accesibles (F-08) | Os portos están documentados: Confirmado (Doc). Que funcione desde o noso proceso: Pendente |
| T-ref | ACS Run SQL Scripts | Mesmas consultas, manualmente | Xa funciona (F-06) | **Referencia de comparación, non candidato** |

### B3.2 Métodos de lectura de membros

| ID | Método | Crea obxectos? | Etiqueta |
|---|---|---|---|
| M-1 | **R-SQL-HEX** con alias persistente na biblioteca (método F1-01) | **Si**: alias en `LIB-LAB` | Probado (transcrito) en MBR-LAB-01 do laboratorio; validación do método pendente (F1-01b) |
| M-1q | R-SQL-HEX con alias en **QTEMP** | Si, temporal do traballo | Hipótese: require que a creación e a consulta vaian na mesma sesión de servidor |
| M-2 | `Rfile -r` por SSH; variante con `-s` para conservar secuencia e data | Non (Inferido) | Sen `-s`, Rfile elimina os 12 primeiros bytes de cada rexistro (secuencia e data): Confirmado (Doc 7.4). Conversión de CCSID da saída: Pendente |
| M-3 | `QSYS2.IFS_READ_BINARY` sobre `/QSYS.LIB/LIB.LIB/FICH.FILE/MBR.MBR` | Non (Inferido) | A función documenta requisitos de autoridade específicos para obxectos do sistema de ficheiros QSYS.LIB: Confirmado (Doc 7.4). Que devolva os bytes de `SRCDTA` e onde corta as liñas: **Pendente** |
| M-4 | JTOpen, acceso por rexistro (record-level) ao membro | Non (Inferido) | Pendente: clases, servidor e portos sen verificar durante a elaboración do documento |
| M-5 | JTOpen, lectura IFS do membro como fluxo | Non (Inferido) | Pendente |
| M-ref | `DSPPFM` en hexadecimal (5250) | Non | Interface de referencia de F1-01b (Inv. 6.8.1 §26.4) |
| — | `CPYTOSTMF` ou calquera copia a IFS | Si (ficheiro no IFS) | **Descartado** en ambos os modos |

### B3.3 Que se mide

| ID | Criterio | Como se mide | Tipo |
|---|---|---|---|
| K-1 | **Pegada:** obxectos, ficheiros, spool, paquetes SQL ou historial creados no IBM i | Proba de pegada antes/despois (§B6.5) | **Porta obrigatoria** para modo estrito |
| K-2 | **Fidelidade de bytes** de `SRCDTA` | Comparación co membro de validación e `DSPPFM`, coa mesma regra de bytes coñecidos KB-1..KB-5 de Inv. 6.8.1 §26.4.3 | **Porta obrigatoria** para lectura de membros |
| K-3 | Conservación de `SRCSEQ` e `SRCDAT` | Presenza e valor por rexistro, comparados con M-1/M-ref | Obrigatorio para H-RECORD-IMAGE; desexable no resto |
| K-4 | **Determinismo:** dúas lecturas seguidas dan o mesmo H-SOURCE-BYTES | Regra de hash de Inv. 6.8.1 §26.5.1 | Porta obrigatoria |
| K-5 | **Estrutura da saída:** tipada (columnas, tipos, NULL) ou texto que hai que analizar | Comprobar NULL, valores con espazos finais, separadores dentro dos datos e truncamentos | Ponderado |
| K-6 | **Observabilidade de erros e avisos** (SQLSTATE 01548, mensaxes CPF, código de saída) | Provocar unha autorización parcial cun perfil restrinxido e unha biblioteca inexistente | Porta obrigatoria: un aviso que non se poida observar fai imposible declarar a cobertura |
| K-7 | **Control do CCSID** da sesión ou do traballo, e posibilidade de rexistralo | Obter o CCSID efectivo por cada canle | Obrigatorio |
| K-8 | Prerrequisitos no IBM i (portos, servizos, instalacións) e se existen en SISTEMA-APP | Lista; para SISTEMA-APP só confirmación mediante declaración expresa, incluída a do responsable do sistema | Ponderado; un prerrequisito non dispoñible en SISTEMA-APP descarta a opción para ese perfil |
| K-9 | Rendemento (tempo por consulta de inventario; tempo e bytes por membro; por 100 membros) | Medición repetida, mediana e máximo | Ponderado (non decide por si só) |
| K-10 | Seguridade da canle (cifrado, credenciais, posibilidade de restrinxir ordes) | Revisión | Ponderado |
| K-11 | Complexidade de implementación e dependencias no PC | Revisión | Ponderado |

### B3.4 Regra de decisión (Proposta)

1. Para cada **capacidade**, descártase todo método que non pase as portas obrigatorias aplicables (K-2, K-4 e K-6; K-1 se se quere propoñer para modo estrito). **v0.3:** a pegada observada en SISTEMA-LAB é condición necesaria, non suficiente; o uso nun destino require a autorización de B6.6.
2. Entre os que pasan, prefírese o de **saída tipada** (K-5) e **menos prerrequisitos en SISTEMA-APP** (K-8). Rendemento e complexidade só desempatan.
3. Se ningún método de lectura de membros pasa K-1 e K-2 á vez, a capacidade "lectura de fontes en modo estrito" queda `UNAVAILABLE_BY_POLICY` ata unha nova decisión. **Non se relaxa o modo para cubrir a lagoa.**
4. Pódense escoller transportes distintos por capacidade (por exemplo, catálogos por un e membros por outro). Iso non complica a arquitectura, porque cada capacidade ten o seu provedor detrás dun contrato (§B3.5).

### B3.5 Implicación arquitectónica

Hai un contrato por **capacidade**, non por transporte:
- `CatalogQueryProvider`
- `MemberReadProvider`
- `CompiledReferenceProvider` (só en modo LAB, §B6)

Cada provedor declara o seu modo permitido e a súa pegada medida (K-1). O perfil escolle un provedor por capacidade. Etiqueta: Proposta.

### B3.6 Relación co protocolo F1-01

- PoC-T **non substitúe** F1-01 nin as súas decisións pendentes (B-16, `ALIAS-LAB-01`).
- O membro de validación con bytes coñecidos é o mesmo concepto que `PGM-LAB-01` (F1-01b), que **non está iniciado**. **Decisión PENDING:** reutilizar `PGM-LAB-01` cando exista, ou crear un membro propio de PoC-T. Este documento non a resolve.
- PoC-T executaríase despois do paso 0 de F1-01 (illamento de `LIB-LAB`), porque crea obxectos no laboratorio.

## B4. Alcance exacto do primeiro inventario determinista

Columna **Fonte**: **CAT** = catálogo ou servizo SQL; **OP** = outra operación (comando, API ou lectura); **NV** = sen validar.

### B4.1 Bibliotecas

| Feito | Fonte | Detalle | Etiqueta |
|---|---|---|---|
| Lista de bibliotecas do sistema | CAT | `OBJECT_STATISTICS('*ALLSIMPLE', '*LIB')` | Confirmado (Doc: IBM Support recomenda esta consulta para obter a lista de bibliotecas) |
| Atributos das bibliotecas do ámbito (texto, tipo, ASP, datas) | CAT | `OBJECT_STATISTICS('QSYS', '*LIB')` filtrado polas bibliotecas do perfil, ou un servizo específico de bibliotecas | Columnas exactas: Pendente (P0) |
| Bibliotecas en IASP | — | Fóra do primeiro inventario | Proposta: rexistrar como `UNSUPPORTED` se aparece |

### B4.2 Obxectos

| Feito | Fonte | Detalle | Etiqueta |
|---|---|---|---|
| Nome, tipo, atributo, texto, propietario, datas de creación e cambio | CAT | `OBJECT_STATISTICS(lib, '*ALL')` | Táboa de función documentada: Confirmado (Doc). Columnas en 7.4 e 7.5: Pendente (P0) |
| Detalle completo vs parcial | CAT | Con \*EXECUTE sobre a biblioteca e \*OBJOPR + \*READ sobre o obxecto devólvese detalle completo; se non, información parcial co aviso SQL 01548 | Confirmado (Doc 7.2). Vixencia en 7.4/7.5: Inferido |
| Fonte declarado do obxecto (`SOURCE_FILE`, `SOURCE_LIBRARY`, `SOURCE_MEMBER`, `SOURCE_TIMESTAMP`) | CAT | `SOURCE_TIMESTAMP` é a data da última actualización do membro **no momento de crear o obxecto** | Confirmado (Doc 7.4). **Limitación:** devolve NULL para obxectos compilados con CRTBNDxxx, e IBM remite a `BOUND_MODULE_INFO` (Confirmado, Db2 for i team en IBM Ideas) |

### B4.3 Ficheiros fonte

| Feito | Fonte | Detalle | Etiqueta |
|---|---|---|---|
| Que ficheiros son fonte | CAT | `QSYS2.SYSFILES`, `FILE_TYPE = 'SOURCE'` | Confirmado (Doc 7.4). En LIBLAB/QRPGLESRC observouse `FILE_TYPE = SOURCE`: Probado (transcrito). Dispoñibilidade da vista por PTF: Pendente (marcada "Start of change") |
| Lonxitude de rexistro, CCSID común, número de membros | CAT | `SYSFILES` (`RECORD_LENGTH`, `COMMON_CCSID`, `CONTAINS_MULTIPLE_CCSIDS`, `NUMBER_MEMBERS`) | Probado (transcrito) en LIBLAB/QRPGLESRC: 110 / 284 / NO / 6 |
| Definición dos campos (`SRCSEQ`, `SRCDAT`, `SRCDTA`) | CAT | `SYSCOLUMNS` | Confirmado (Doc 7.4) para as columnas. Valores: Pendente (F1-01 Q2) |
| Ficheiros fonte fóra das bibliotecas do ámbito (p. ex. copias en QGPL) | — | Non se inventarían automaticamente. Unha referencia a eles quedará `EXTERNAL` ou `UNRESOLVED` | Proposta |

### B4.4 Membros fonte

| Feito | Fonte | Detalle | Etiqueta |
|---|---|---|---|
| Lista de membros por ficheiro fonte | CAT | `SYSPARTITIONSTAT` (dispoñible) ou `SYSMEMBERSTAT` | `SYSMEMBERSTAT` require 7.5 PTF Group nivel 7 / 7.4 PTF Group nivel 28: Confirmado (Doc). Columnas de `SYSPARTITIONSTAT` no laboratorio: Probado (transcrito). Documentación 7.4 de `SYSPARTITIONSTAT`: CD-R |
| Filas válidas e eliminadas | CAT | `NUMBER_ROWS`, `NUMBER_DELETED_ROWS` | Igual. Se a estatística está sempre actualizada: Pendente |
| Última actualización do fonte | CAT | `LAST_SOURCE_UPDATE_TIMESTAMP` (NULL se non é ficheiro fonte) | Columna confirmada en `SYSMEMBERSTAT` (Doc 7.6). Que operacións a actualizan: Pendente (Inv. 6.8.1 §26.3.1, nivel 3) |
| Autoridade necesaria | CAT | \*EXECUTE sobre a biblioteca e \*OBJOPR sobre o ficheiro. Sen outra autoridade de datos, a información do membro é parcial | Confirmado (Doc, `SYSMEMBERSTAT`) |
| **Contido do membro** | **OP** | Método de B3.2 | **Pendente** (PoC-T, F1-01) |

### B4.5 Tipos de fonte

| Feito | Fonte | Detalle | Etiqueta |
|---|---|---|---|
| Tipo declarado do membro (`SOURCE_TYPE`, p. ex. RPGLE) | CAT | `SYSPARTITIONSTAT`/`SYSMEMBERSTAT` | Probado (transcrito): MBR-LAB-01 = RPGLE (baixo a interpretación I-2 de B-16) |
| **Dialecto real** (RPG III, RPG IV fixed/free/mixto, CLP, CLLE) | **Análise** | Detector fóra de liña sobre os bytes capturados | **Non é inventario.** O tipo declarado é unha evidencia, non a verdade (H-05 da v0.1) |

### B4.6 Programas compilados

| Feito | Fonte | Detalle | Etiqueta |
|---|---|---|---|
| Lista de \*PGM e \*SRVPGM | CAT | `OBJECT_STATISTICS(lib, '*PGM *SRVPGM')` | Confirmado (Doc) |
| OPM ou ILE, atributo (RPG, RPGLE, CLP…), creación, release obxectivo, release de creación | CAT | `PROGRAM_INFO`: `PROGRAM_TYPE`, `PROGRAM_ATTRIBUTE`, `CREATE_TIMESTAMP`, `TARGET_RELEASE`, `RELEASE_CREATED_ON` | Confirmado (Doc 7.4) |
| Fonte do programa | CAT | `PROGRAM_INFO.SOURCE_FILE_LIBRARY`, `SOURCE_FILE`, `SOURCE_FILE_MEMBER`, `SOURCE_FILE_CHANGE_TIMESTAMP` **só para OPM** | Confirmado (Doc 7.4) |
| Opcións de creación dispoñibles | CAT | `OPTIMIZATION`, `LOG_COMMANDS`, `FIX_DECIMAL_DATA`, `SORT_SEQUENCE*`, `LANGUAGE_ID`, `COMPILER_ID`… e, para OPM con SQL, `SQL_NAMING`, `SQL_DEFAULT_SCHEMA`, `SQL_PACKAGE*`… | Confirmado (Doc 7.4). Selección para o MVP: Proposta (§B4.8) |
| Autoridade | CAT | \*EXECUTE sobre a biblioteca e \*READ sobre o programa | Confirmado (Doc 7.4) |

### B4.7 Módulos e programas de servizo

| Feito | Fonte | Detalle | Etiqueta |
|---|---|---|---|
| Módulos ligados a cada \*PGM/\*SRVPGM ILE, co seu fonte | CAT | `BOUND_MODULE_INFO`: `SOURCE_FILE_LIBRARY`, `SOURCE_FILE`, `SOURCE_FILE_MEMBER`, `SOURCE_STREAM_FILE_PATH`, `SOURCE_CHANGE_TIMESTAMP` | Columnas confirmadas (Doc 7.4 e Db2 for i team). Base en 7.5; **SF99704 nivel 4 en 7.4**: Confirmado (Doc) |
| \*SRVPGM ligados a cada programa | CAT | `BOUND_SRVPGM_INFO` | Mesmo requisito de PTF: Confirmado (Doc) |
| Exportacións e importacións | CAT | `PROGRAM_EXPORT_IMPORT_INFO` | 7.4 SF99704 nivel 4: Confirmado (Doc). Fóra do primeiro inventario (Proposta) |
| Importacións resoltas | CAT | `PROGRAM_RESOLVED_IMPORTS` | **Non soportado en 7.4 nin en 7.5** (só 7.6): Confirmado (Doc). Non se usa |
| \*MODULE soltos en biblioteca (non ligados) | CAT + NV | Aparecen en `OBJECT_STATISTICS`. O seu detalle de fonte **non está nas vistas `BOUND_*`** (Inferido: só describen módulos ligados) | Detalle: Pendente (comando ou API de módulo sen verificar) |

### B4.8 Metadatos de compilación

| Feito | Dispoñible por catálogo? | Etiqueta |
|---|---|---|
| Release obxectivo e de creación, data de creación | Si (`PROGRAM_INFO`) | Confirmado (Doc) |
| Fonte declarado e a súa data **no momento da compilación** | Si, con matices: OPM por `PROGRAM_INFO`; ILE por `BOUND_MODULE_INFO`; `OBJECT_STATISTICS` NULL con CRTBNDxxx | Confirmado (Doc) |
| Texto íntegro da orde de compilación, defines, library list e current library, PTF do compilador, opcións de listing | **Non identificados en catálogos** | Pendente (= PV-19 de GOLD-FULL). Sen eles, ningunha vista de SISTEMA-APP pode ser `EVIDENCED` (GOLD-FULL 10.1) |
| Listing da compilación | Non, salvo que se conservase en spool ou noutro sitio | Fóra do inventario |

### B4.9 Referencias compiladas (non entran no primeiro inventario de SISTEMA-APP)

| Feito | Fonte | Modo | Etiqueta |
|---|---|---|---|
| Ficheiros, programas e áreas de datos referenciados por un obxecto compilado | **OP**: `DSPPGMREF` con OUTPUT(\*OUTFILE) ou \*PRINT | Só LAB | Non hai API para obter a saída de DSPPGMREF (petición aberta en IBM Ideas, nov. 2025) |
| Equivalente sen crear obxectos | **Non identificado** | — | Pendente. Mentres non exista: `UNAVAILABLE_BY_POLICY` en SISTEMA-APP |

### B4.10 Cobertura e erros de autorización

Para **cada** operación de inventario rexístrase:

| Dato | Orixe |
|---|---|
| SQLSTATE e SQLCODE finais, e todos os avisos (`01548` e outros) | Canle (K-6) |
| Filas devoltas | Canle |
| Ámbito pedido (biblioteca, tipos) | Orde |
| Estado de cobertura (§B5.7) | Derivado |
| Mensaxe literal | Canle |

Regras (Proposta):
- Un aviso 01548 marca a operación como `PARTIAL`. Nunca se presenta como completa.
- Unha biblioteca que non aparece **non** se rexistra como inexistente se a consulta podería ter omitido filas por autoridade: `UNKNOWN`.
- O mesmo aviso 01548 tamén pode aparecer cando unha función do sistema consulta esquemas aos que o usuario non ten acceso, sen afectar ao ámbito pedido (Confirmado, Doc IBM Support). Por iso **o aviso non indica que obxecto falta**: rexístrase e a cobertura queda parcial, sen atribución.

### B4.11 Resumo do alcance

| Inclúese no primeiro inventario | Exclúese |
|---|---|
| B4.1–B4.8 e B4.10, sobre as bibliotecas do perfil | Contido dos membros (vai na capacidade de lectura, despois de PoC-T) |
| Perfil de capacidades: release, grupos PTF, existencia de cada vista e columna (P0) | Referencias compiladas en SISTEMA-APP (B4.9) |
| — | IASP, IFS fóra de QSYS.LIB, DDS, \*CMD, áreas de datos (salvo como obxectos do inventario xeral) |


### B4.12 Incrementos de implementación do inventario (novo na v0.3)

O alcance funcional de B4.1–B4.11 non cambia. Divídese en incrementos.

Cada incremento ten:
- unha **verificación local**, con datos sintéticos, que se pode facer xa;
- unha **verificación real**, que só se pode facer cando se abran as portas de B9;
- un **criterio de saída**.

Ningún incremento declara soporte dunha capacidade sen a súa verificación real.

| Inc. | Contido | Depende de | Verificación local (sintética) | Verificación real (laboratorio) | Criterio de saída |
|---|---|---|---|---|---|
| **I-1** | **Identidade** (A1.2), **perfil de capacidades** (release, grupos PTF, existencia de vistas e columnas: P0), **bibliotecas** (B4.1), **obxectos** (B4.2, con todas as columnas en bruto), **snapshot**, **cobertura** e **erros e avisos** (B4.10) | Pista local de B9 | Gravacións sintéticas de resultados de catálogo. Inclúen casos con aviso 01548, columnas ausentes, biblioteca inexistente e erro de conexión. Test de reproducibilidade: o mesmo snapshot dá a mesma forma canónica | G-1..G-4 para a capacidade de catálogo | Snapshot de LIB-LAB reproducible; cobertura e avisos coherentes coa observación manual en ACS (T-ref); ningunha operación fóra da allowlist no rexistro |
| I-2 | Ficheiros e membros fonte: **só metadatos** (B4.3–B4.5) | I-1 | Gravacións con `SYSPARTITIONSTAT` e `SYSMEMBERSTAT`, ausente ou presente segundo o perfil de capacidades | Contraste co número de membros de `SYSFILES` (6 en LIBLAB/QRPGLESRC, valor transcrito) e coa descrición 5250 | Membros inventariados sen ler contido; o tipo declarado gárdase como evidencia, non como dialecto |
| I-3 | Programas e metadatos de compilación dispoñibles por catálogo (B4.6, B4.8) | I-1 | Gravacións OPM e ILE: as columnas de fonte só se usan para OPM | Programas compilados no laboratorio (MBR-LAB-01 e os da Fase 1) | Ningún dato de fonte atribuído a ILE desde `PROGRAM_INFO` |
| I-4 | Módulos e programas de servizo (B4.7) e **correspondencia de catálogo** fonte↔obxecto (B5.8b) | I-2, I-3 | Casos sintéticos para cada estado de B5.8b, tamén `TIMESTAMP_NOT_COMPARABLE` | Laboratorio, con obxectos de orixe coñecida | Cada estado alcanzado polo menos unha vez cun caso coñecido. Ningún estado eleva `compiled_version_link` |
| I-5 | **Contido dos membros** (capacidade de lectura) | PoC-T, F1-01, I-2 | Vectores de hash de Inv. 6.8.1 §26.5.1; gravacións de bytes sintéticos | PoC-T (K-2, K-4) | Método escollido e validado segundo F1-01b ou equivalente; estados de identidade de 6.8.1 respectados |
| I-6 | Referencias compiladas (B4.9) | I-3; **só modo LAB** | Gravación sintética do formato do outfile (o formato QWHDRPPR é Confirmado Doc; o contido é sintético) | Laboratorio | Capacidade marcada `UNAVAILABLE_BY_POLICY` en calquera perfil estrito |

**Regra para os datos sintéticos (Proposta):**
- As gravacións sintéticas proban **a nosa lóxica**: parseo de resultados, cobertura, snapshot e hash. **Non proban o comportamento do IBM i.**
- Cada gravación leva un identificador de suposto, por exemplo "a columna X existe" = PV-xx, para que un test verde non se lea como validación dese suposto.
- Ningunha gravación se crea a partir de datos de SISTEMA-APP.

## B5. Modelo de dominio (detallado)

**Principio:** adóptase a nomenclatura de GOLD-FULL v0.1.3 §2 e de Inv. 6.8.1 §21–22. Só se engade o que esas especificacións non cobren. Cada entidade indica a súa orixe.

### B5.1 Identidade do sistema

| Concepto | Definición | Orixe | Etiqueta |
|---|---|---|---|
| `SystemId` | Identificador **lóxico** asignado por nós (`SISTEMA-LAB`, `SISTEMA-APP`). Estable aínda que o sistema cambie de nome ou de enderezo | Novo | Proposta |
| `ObservedSystemIdentity` | O que devolve o sistema nunha sesión: nome do sistema e, se está dispoñible, número de serie e partición. Cada valor leva a canle e a orde que o obtiveron | Novo | Fonte concreta: Pendente. Candidatos: `QSYS2.SYSTEM_STATUS_INFO`, que devolve número de serie e número de serie virtual desde 7.5 SF99950 nivel 5 / 7.4 SF99704 nivel 26 (Confirmado, Doc); nome de host ou nome de RDB (Pendente) |
| `SystemProfile` | Release, grupos PTF instalados (p. ex. `QSYS2.GROUP_PTF_INFO`), CCSID do traballo, servizos e columnas dispoñibles. Pertence a unha `ExtractionRun` | RESEARCH_BASELINE §2.4 | Proposta |
| `Capability` | (capacidade, estado ∈ {AVAILABLE, UNAVAILABLE, UNAUTHORIZED, UNAVAILABLE_BY_POLICY, UNKNOWN}, evidencia) | RESEARCH_BASELINE §2.4 + `UNAVAILABLE_BY_POLICY` | Proposta |

**Regra:** a identidade observada non substitúe ao `SystemId`; compróbao. Se un sistema se reinstala co mesmo nome e outro número de serie, iso é unha discrepancia de identidade que debe decidir unha persoa.

### B5.2 Identidade dos obxectos

| Concepto | Definición | Orixe | Etiqueta |
|---|---|---|---|
| `ObjectKey` | (SystemId, namespace/ASP, biblioteca, nome, tipo). Identidade lóxica | Coherente co UnitId de GOLD-FULL 2.2 | Proposta |
| `ObjectIncarnation` | `ObjectKey` + data de creación observada. Distingue un obxecto borrado e recreado co mesmo nome | Novo | Proposta. Que a recreación cambie a data de creación: Inferido. Que unha restauración a conserve: **Pendente** (unha restauración podería producir a mesma encarnación con contido distinto) |
| `ObjectObservation` | Atributos observados dunha encarnación nunha `ExtractionRun` (texto, propietario, data de cambio, atributo, fonte declarado…) | Novo | Proposta |

**Regras:**
- Dúas observacións coa mesma encarnación e datos distintos non se fusionan: son dúas observacións.
- O nome non é identidade global: o mesmo nome en dúas bibliotecas son dous obxectos (VALIDATION_AND_TEST_PLAN §5).

### B5.3 Identidade dos membros fonte e das súas versións

Reutilízase o modelo de Inv. 6.8.1 §22.1 e GOLD-FULL 2.2, sen cambios:

| Concepto | Definición | Orixe |
|---|---|---|
| `UnitId` | Enderezo lóxico do membro (sistema, namespace/ASP, biblioteca, ficheiro, membro) | GOLD-FULL 2.2 |
| `SourceCapture` (`CaptureId`) | Evento de captura: UnitId, método e versión, ferramenta, data e hora, CCSID do traballo, resultado | Inv. 6.8.1 §22.1 (B-10) |
| `UnitVersionId` | H-SOURCE-BYTES dos bytes de `SRCDTA` capturados, coa regra `HSB-FIXED-L` ou `HSB-LENPREFIX-U32BE` incluída na entrada do hash | Inv. 6.8.1 §26.5.1 |
| Estados de identidade | `CAPTURE_METHOD_UNVALIDATED`, `PROVISIONAL_LENGTH_UNKNOWN`, `ENCODING_UNVALIDATED` | Inv. 6.8.1 §22.1.1, §26.5.1 |

**Engádese (Proposta):**

| Concepto | Definición |
|---|---|
| `MemberObservation` | Metadatos de catálogo do membro nunha `ExtractionRun` (tipo, filas, eliminadas, datas). **Non é unha versión do contido**: dúas observacións co mesmo `LAST_SOURCE_UPDATE_TIMESTAMP` non proban os mesmos bytes |
| `CaptureMethodValidation` | Ligazón entre un método de captura (por exemplo M-2 ou M-3), o sistema, o CCSID e o resultado da súa validación (C-1/C-4 de F1-01b ou K-2/K-4 de PoC-T). Un método validado en SISTEMA-LAB **non** queda validado en SISTEMA-APP: hai que repetir a validación alí só se o permite o modo |

**Consecuencia para SISTEMA-APP (corrixida na v0.3, C-12):**
- En modo estrito non se pode crear un membro de bytes coñecidos en SISTEMA-APP.
- Polo tanto, as capturas de SISTEMA-APP conservan o estado `CAPTURE_METHOD_UNVALIDATED` de Inv. 6.8.1.
- A `SourceCapture` pode ligar unha `CaptureMethodValidation` feita **noutro sistema**, como atributo informativo, indicando sistema, release, CCSID e resultado.
- Esa ligazón **non** cambia o estado da identidade nin amplía o alcance do PASS de F1-01b (§26.4).
- O estado `CAPTURE_METHOD_VALIDATED_ELSEWHERE` da v0.2 retírase.

### B5.4 Extracción e snapshot

| Concepto | Definición | Etiqueta |
|---|---|---|
| `ExtractionRun` | Unha sesión de extracción: perfil, identidade observada, modo, versión da ferramenta, provedores usados, inicio e fin, estado | Proposta |
| `ExtractionStep` | Unha operación permitida: tipo, parámetros, texto exacto enviado, canle, resultado literal, avisos, duración | Proposta |
| `Snapshot` | Conxunto inmutable de artefactos dunha `ExtractionRun`: un manifesto con hash de cada artefacto e un hash do manifesto | Proposta |
| `RawArtifact` | Saída nativa sen normalizar (resultado de catálogo, saída de orde, bytes de captura), co seu hash | Equivalente a H-HEXDUMP para capturas (Inv. 6.8.1 §26.5) |

**Regras:**
- Un snapshot non se modifica. Unha corrección é unha `ExtractionRun` nova.
- A normalización produce artefactos derivados que referencian o `RawArtifact` e a versión da regra (Inv. 6.8.1 §7.2.1). Nunca o substitúen.
- Un `ExtractionStep` fallido consérvase igual que un correcto.

### B5.5 Evidencias

| Atributo | Valores | Etiqueta |
|---|---|---|
| `kind` | `CATALOG_ROW`, `COMMAND_OUTPUT`, `SOURCE_SPAN`, `COMPILED_REFERENCE`, `COMPILER_LISTING`, `HUMAN_DECLARATION`, `DERIVED` | Proposta |
| `preservation` | `PRIMARY_PRESERVED` (artefacto orixinal con hash) / `TRANSCRIBED` (copiado por unha persoa) / `DECLARED` (afirmación sen artefacto) | Proposta, tirada da lección de B-16 (27.1) |
| `locator` | Para `SOURCE_SPAN`: SourcePos en bytes de GOLD-FULL 2.2 (UnitId, UnitVersionId, segmentos). Para catálogos: `ExtractionStep` + fila + columnas | GOLD-FULL 2.2 + Proposta |
| `produced_by` | Proceso, regra e versión | GOLD-FULL 3.2 |

**Regra:** ningún resultado `RESOLVED` pode apoiarse só en evidencias `TRANSCRIBED` ou `DECLARED`. Etiqueta: Proposta.

### B5.6 Referencias, dependencias e estados de resolución

Cinco capas que **nunca** se mesturan (RESEARCH_BASELINE §4.1):

| Capa | Entidade | Exemplo | Orixe |
|---|---|---|---|
| 1. Referencia declarada | `SourceReference`: feito do fonte, con SubjectLocator/InstancePos | `CALL 'PGMX'` no membro M, liña L | GOLD-FULL (CALL_SITE, INCLUDE_DIRECTIVE…) |
| 2. Relación de catálogo | `CatalogRelation`: feito do catálogo | O módulo MOD está ligado ao programa P (`BOUND_MODULE_INFO`) | Novo (Proposta) |
| 3. Referencia compilada | `CompiledReference`: o que rexistra o obxecto | P referencia o ficheiro F (`DSPPGMREF`) | Novo (Proposta). Só en modo LAB |
| 4. Dependencia resolta | `Dependency`: aresta entre dous nodos do inventario, cun estado e as súas evidencias | P → \*PGM `LIB/PGMX` | Proposta |
| 5. Destino en execución | **Non se modela** | — | — |

**Estados de resolución** (aplícanse só á capa 4):

| Estado | Condición precisa | Exemplo |
|---|---|---|
| `RESOLVED` | Un destino único no inventario, demostrado con evidencias admisibles **e** baixo un contexto de resolución explícito | `CALL 'LIB/PGMX'` cualificado e `LIB/PGMX` existe no inventario |
| `AMBIGUOUS` | Varios candidatos posibles segundo o contexto | Nome non cualificado presente en dúas bibliotecas do ámbito |
| `UNRESOLVED` | Destino estático coñecido, pero sen candidato no inventario | `CALL 'PGMZ'` sen ningún PGMZ visible |
| `EXTERNAL` | O destino está fóra do ámbito declarado (outra biblioteca, sistema) | Referencia a QSYS ou a unha biblioteca non inventariada |
| `DYNAMIC` | O destino depende dun valor en tempo de execución | `CALL VARPGM` |
| `UNSUPPORTED` | A construción non a soporta o parser nin o resolver | Dialecto ou construción fóra da matriz de soporte |
| `INFERRED` | Resultado dunha regra non demostrativa (heurística). **Nunca** se presenta como RESOLVED nin entra en consultas incondicionais | Reservado; no MVP non hai ningunha regra deste tipo |
| `UNKNOWN` | Non se puido determinar por falta de datos (autoridade, cobertura parcial, extracción fallida) | Biblioteca con 01548 que podería conter o destino |

**Contexto de resolución (Proposta):**
- Cada `Dependency` leva un `ResolutionContext`: ámbito de bibliotecas e, se se usa, unha **library list suposta** e declarada.
- Un `RESOLVED` baixo unha library list suposta é **condicional**: nunca se mostra igual que un cualificado.
- Isto aplica á resolución a mesma idea que `SOURCE_VALIDITY` aplica á estrutura (GOLD-FULL 10.1–10.2): as condicións van no resultado e as consultas incondicionais exclúen os condicionais.

### B5.7 Cobertura da análise

| Concepto | Definición | Etiqueta |
|---|---|---|
| `CoverageRecord` | (ExtractionRun ou AnalysisRun, ámbito, capacidade, estado, contas, evidencias). **v0.3:** os estados levan o prefixo `SCOPE_` na implementación para non mesturalos con GOLD-FULL 4.4 (B5.10) | Proposta |
| Estados | `COMPLETE`, `PARTIAL`, `UNAUTHORIZED`, `UNAVAILABLE`, `UNAVAILABLE_BY_POLICY`, `FAILED`, `NOT_ATTEMPTED` | Proposta (aliñado co vocabulario de cobertura de GOLD-FULL 4.4) |
| Ámbitos | Sistema → biblioteca → ficheiro → membro; capacidades: inventario, metadatos de programa, módulos, lectura de membro, parsing, resolución | Proposta |

**Regras:**
- A cobertura dun nivel non pode ser `COMPLETE` se algún fillo non o é.
- A UI mostra a cobertura xunto a cada lista e a cada grafo.
- Unha dependencia non pode dar por demostrada a ausencia dunha aresta (por exemplo, "ninguén chama a P") se a cobertura das orixes posibles non é `COMPLETE`. Isto é a forma, no grafo, de "ausencia ≠ negación" (GOLD-FULL 3.4).

### B5.8 Relación entre fonte e obxecto compilado

Dous niveis distintos, que non se confunden:

**(a) Ligazón por protocolo** (GOLD-FULL e Inv. 6.8.1 §21.11), sen cambios:

| Estado | Onde se pode conseguir |
|---|---|
| `ESTABLISHED_BY_PROTOCOL` | Só nunha compilación **futura** controlada por nós: captura antes e despois. **Só no laboratorio** |
| `RETROSPECTIVELY_CONSISTENT` | Con evidencia posterior coherente, sen demostración (Inv. 6.8.1 §26.7.6) |
| `UNLINKED` | Sen evidencia |

**(b) Correspondencia de catálogo** (nova, Proposta) para obxectos que non compilamos nós, como todos os de SISTEMA-APP:

| Estado | Condición |
|---|---|
| `NO_SOURCE_RECORDED` | O obxecto non rexistra fonte (ou NULL, como con CRTBNDxxx en `OBJECT_STATISTICS`), e non hai alternativa (`PROGRAM_INFO` para OPM, `BOUND_MODULE_INFO` para ILE) |
| `DECLARED_SOURCE_MISSING` | Rexistra un fonte que non está no inventario (borrado, outra biblioteca, sen autoridade → distinguir por cobertura) |
| `DECLARED_SOURCE_TIMESTAMP_MATCH` | O fonte declarado existe e a súa data actual de última actualización coincide coa rexistrada no obxecto |
| `DECLARED_SOURCE_CHANGED_AFTER` | O fonte existe e a súa data actual é posterior á rexistrada no obxecto |
| `TIMESTAMP_NOT_COMPARABLE` | Falta algunha das dúas datas ou non se pode establecer que sexan comparables (mesma base temporal: Inv. 6.8.1 §26.7.5, CT-1..CT-4) |
| `SOURCE_WITHOUT_OBJECT` | Membro sen ningún obxecto que o declare (estado do membro, non do obxecto) |

**Límites (Inferido, coherente con Inv. 6.8.1 §26.7.6):**
- `DECLARED_SOURCE_TIMESTAMP_MATCH` **non** demostra identidade de bytes: unha modificación seguida dunha reversión, ou unha vía de cambio que non actualice a data, non se detectan.
- Que as datas comparadas teñan a mesma semántica (a data do obxecto vén da última actualización do membro no momento da compilación; a do membro, de `LAST_SOURCE_UPDATE_TIMESTAMP`) está documentado para `OBJECT_STATISTICS` (Doc 7.4). Para `PROGRAM_INFO` e `BOUND_MODULE_INFO` é **Pendente**.
- En SISTEMA-APP o máximo alcanzable é (b). Ningunha vista de SISTEMA-APP será `EVIDENCED` mentres PV-19 estea aberto (GOLD-FULL 10.1).

### B5.9 Diagrama de relacións

```
SystemId ──< ExtractionRun >── Snapshot ──< RawArtifact
   │              │  └──< ExtractionStep ──< Evidence(CATALOG_ROW | COMMAND_OUTPUT)
   │              ├──< SystemProfile, Capability, CoverageRecord
   │              ├──< ObjectObservation >── ObjectIncarnation >── ObjectKey
   │              └──< MemberObservation >── UnitId
   │                         SourceCapture ──> UnitVersionId (+ estado do método)
   │
AnalysisRun (sobre un Snapshot; versión do analizador, parsers e configuración)
   ├──< SourceReference (SubjectLocator / InstancePos)        ─┐
   ├──< CatalogRelation                                         ├─> Dependency (estado + ResolutionContext) ──< Evidence
   ├──< CompiledReference (só LAB)                             ─┘
   ├──< SourceObjectCorrespondence (catálogo)   /  compiled_version_link (protocolo, só LAB)
   └──< CoverageRecord, Diagnostic
```

### B5.10 Invariantes das entidades novas (novo na v0.3)

**Relación con GOLD-FULL e 6.8.1.** Estas entidades **non** substitúen nada de GOLD-FULL v0.1.3 nin de Inv. 6.8.1:

| Entidade v0.3 | Nivel | Non debe confundirse con | Relación |
|---|---|---|---|
| `Evidence` | Almacenamento dos artefactos de procedencia (que se observou, onde e como se conservou) | `FactProduction` e a súa valoración E/R/U/C (GOLD-FULL 3.2–3.3); canles SOURCE / COMPILED_OBJECT / CATALOG (GOLD-FULL 3.1) | A *procedencia* dunha `FactProduction` referencia `Evidence`. A `Evidence` non valora nada. `kind` concreta a canle de GOLD-FULL 3.1, sen crear canles novas |
| `CoverageRecord` | Cobertura dunha **extracción ou análise** sobre un ámbito (biblioteca, ficheiro, membro, capacidade) | Cobertura **do atributo dunha produción** (`COMPLETE`, `PARTIAL`, `NOT_SUPPORTED`… en GOLD-FULL 4.4) | Vocabularios separados: os valores de `CoverageRecord` levan o prefixo `SCOPE_` na implementación (por exemplo `SCOPE_PARTIAL`) para que non se mesturen cos de GOLD-FULL 4.4 |
| `SourceObjectCorrespondence` (B5.8b) | Comparación de metadatos de catálogo entre un obxecto e o seu fonte declarado | `compiled_version_link` (6.8.1 §21.11) e `SOURCE_VALIDITY` (GOLD-FULL 10.1) | Ningún estado de B5.8b produce nin eleva `compiled_version_link` nin `SOURCE_VALIDITY` |
| `ObjectIncarnation` | Distinción entre obxectos co mesmo `ObjectKey` | `UnitId`/`UnitVersionId` (membros) | Só para obxectos; os membros seguen o modelo de 6.8.1 |

#### B5.10.1 `ObjectIncarnation`

- **INV-OI-1:** unha encarnación é (ObjectKey, data de creación **observada**). A data é un **discriminador observado, non unha garantía de identidade**.
- **INV-OI-2:** se dúas observacións do mesmo ObjectKey teñen datas de creación distintas, son encarnacións distintas. **Non** se afirma que o obxecto fose borrado e recreado: a causa (recreación, restauración, outra) non se atribúe.
- **INV-OI-3:** se teñen a mesma data de creación, son **a mesma encarnación candidata**. Non se afirma que o contido sexa o mesmo nin que non houbese unha restauración intermedia que conservase a data (Pendente, B5.2).
- **INV-OI-4:** se falta a data de creación (autorización parcial, 01548), a encarnación é `UNKNOWN`. Esa observación non se agrupa con ningunha encarnación.
- **INV-OI-5:** as relacións do grafo apuntan a unha **encarnación observada nunha ExtractionRun**, nunca ao ObjectKey só. A comparación entre execucións faise sobre ObjectKey e informa do cambio de encarnación.
- **INV-OI-6:** a orde temporal entre encarnacións só se afirma se as datas son comparables. Usa o mesmo criterio de base temporal que Inv. 6.8.1 §26.7.5 (CT-1..CT-4), sen duplicalo: cítase.

#### B5.10.2 `SourceObjectCorrespondence`

- **INV-SOC-1:** cada correspondencia referencia unha encarnación concreta do obxecto, un `UnitId` do membro declarado e as evidencias de catálogo usadas (filas e ExtractionStep).
- **INV-SOC-2:** a fonte do "fonte declarado" depende do tipo de obxecto:
  - OPM: `PROGRAM_INFO`;
  - ILE: unha correspondencia **por módulo** desde `BOUND_MODULE_INFO`;
  - `OBJECT_STATISTICS` só cando non é NULL.
  
  Un programa ILE con varios módulos ten varias correspondencias, nunca unha agregada.
- **INV-SOC-3:** `DECLARED_SOURCE_TIMESTAMP_MATCH` require que as dúas datas teñan semántica documentada como comparable **para esa vista**. Para `PROGRAM_INFO` e `BOUND_MODULE_INFO`, mentres siga Pendente (B5.8), o estado máximo é `TIMESTAMP_NOT_COMPARABLE`.
- **INV-SOC-4:** ningún estado de B5.8b implica identidade de bytes, `compiled_version_link ≠ UNLINKED` nin `SOURCE_VALIDITY = EVIDENCED`.
- **INV-SOC-5:** `DECLARED_SOURCE_MISSING` só se asigna se a cobertura do ámbito do membro declarado é `SCOPE_COMPLETE`. Noutro caso o estado é `UNKNOWN`. Así, falta de autoridade e inexistencia non se confunden (GOLD-FULL 3.4).
- **INV-SOC-6:** o estado calcúlase **dentro dunha mesma ExtractionRun**. Non se combinan metadatos do obxecto dunha execución con metadatos do membro doutra.

#### B5.10.3 `CoverageRecord`

- **INV-COV-1:** cada `ExtractionStep` produce exactamente un `CoverageRecord` para o seu ámbito e capacidade. Isto inclúe os pasos fallidos (`SCOPE_FAILED`) e os non intentados (`SCOPE_NOT_ATTEMPTED`).
- **INV-COV-2 (monotonía):** a cobertura dun ámbito pai é `SCOPE_COMPLETE` só se todos os fillos esperados o son. Os fillos esperados son os que se coñecen pola enumeración do pai. Se a enumeración do pai é parcial, o pai **non** pode ser `SCOPE_COMPLETE`.
- **INV-COV-3:** un aviso 01548 (ou outro aviso de autorización) nun paso fai o seu `CoverageRecord` como mínimo `SCOPE_PARTIAL`. Nunca se rebaixa a un aviso ignorable sen unha regra versionada e rexistrada.
- **INV-COV-4:** `SCOPE_UNAVAILABLE_BY_POLICY` só o asigna a configuración do perfil. Non se usa para encubrir un erro.
- **INV-COV-5:** as consultas de ausencia ("non hai ningún X") só devolven unha resposta negativa se a cobertura de todo o ámbito consultado é `SCOPE_COMPLETE`. Noutro caso a resposta é `UNKNOWN`.
- **INV-COV-6:** a cobertura dunha `AnalysisRun` non pode superar a da `ExtractionRun` da que procede.

#### B5.10.4 `Evidence`

- **INV-EV-1:** unha `Evidence` é inmutable e referencia un `RawArtifact` polo seu hash, ou unha declaración humana rexistrada (`DECLARED`).
- **INV-EV-2:** `preservation` non se pode elevar. Unha evidencia `TRANSCRIBED` non pasa a `PRIMARY_PRESERVED`. Se aparece o artefacto orixinal, créase unha evidencia nova, e a transcrición consérvase e pódese comparar con ela (como na Proposta B-16).
- **INV-EV-3:** os resultados en estado `RESOLVED`, ou en estados de identidade non provisionais, requiren polo menos unha evidencia `PRIMARY_PRESERVED` (reforza B5.5).
- **INV-EV-4:** unha `Evidence` de `SOURCE_SPAN` usa SourcePos en bytes (GOLD-FULL 2.2). Ten sentido só xunto coa `UnitVersionId` que referencia, e cambiar de versión require outra evidencia.
- **INV-EV-5:** a evidencia de sistema leva o `SystemId` e a identidade observada da súa ExtractionRun. Unha evidencia de SISTEMA-LAB nunca se usa como evidencia dun feito de SISTEMA-APP. Como moito pode citarse como **antecedente** (por exemplo, unha validación doutro sistema, B5.3).
- **INV-EV-6:** a normalización produce evidencia `DERIVED` que referencia a orixinal e a regra versionada (Inv. 6.8.1 §7.2.1). Nunca a substitúe.


## B6. Seguridade: capas de control, operacións e modo estrito (reescrita na v0.3)

### B6.1 Tres capas distintas

| Capa | Que é | Onde actúa | Que pode impedir | Que **non** pode impedir |
|---|---|---|---|---|
| **L1 — Control da ferramenta** | Perfil, modo, allowlist de operacións tipadas, garda de identidade, rexistro local | **No PC**, no noso código | Que a *ferramenta* envíe por erro unha operación non clasificada ou a un sistema equivocado | Calquera uso das mesmas credenciais fóra da ferramenta (shell SSH, ACS, outro cliente); erros do noso propio código; efectos que o servidor produza por conta propia |
| **L2 — Autoridades do perfil IBM i** | Autoridades sobre obxectos e bibliotecas, autoridades especiais, atributos do perfil; controis de servidor administrados por SISTEMA-APP (por exemplo, programas de saída nos servidores, se existen) | **No IBM i** | Modificar obxectos sobre os que o perfil non ten autoridade, para calquera cliente | Accións que o perfil si pode facer. Inferido: un perfil sen autoridade sobre LIB-APP-\* pode seguir creando obxectos no seu QTEMP, xerar spool ou escribir no seu directorio persoal se ten acceso a el. Ademais, os efectos E0 do sistema (traballos, auditoría) |
| **L3 — Política de operación** | Autorizacións escritas, xanelas de execución, persoa responsable, revisión dos rexistros, retención dos snapshots, autorización de métodos por destino (B6.6) | **Na organización** | Que se use un método ou se faga unha extracción sen acordo previo | Fallos técnicos de L1 ou L2 |

**Consecuencia:** ningunha capa por si soa garante "só lectura" no servidor. A única fronteira técnica no servidor é L2. L1 reduce o erro propio e L3 establece responsabilidade e acordo.

### B6.2 `STRICT_READ_ONLY`: definición reformulada

`STRICT_READ_ONLY` é un **modo da ferramenta (L1)**. Neste modo a ferramenta:
1. só emite operacións clasificadas como E0 (B6.3);
2. só usa métodos con autorización vixente para ese destino (B6.6);
3. rexeita calquera operación de tipo non pechado ou con parámetros non validados;
4. rexistra cada operación.

**O que o modo non garante:**
- Non garante que o servidor non produza efectos: os E0 internos existen e non se controlan.
- Non garante que unha operación clasificada como E0 o sexa en todos os sistemas: a clasificación procede dunha observación limitada (B6.5).
- Non garante nada sobre o que se faga coas mesmas credenciais fóra da ferramenta.
- Non substitúe L2 nin L3.

A UI e a documentación do produto deben usar esta definición, non a expresión "garante só lectura". Proposta.

### B6.3 Clases de efecto

Clasificación formulada na v0.2 e mantida sen cambios na v0.3. Etiqueta: Proposta.

| Clase | Definición | LAB | STRICT_READ_ONLY |
|---|---|---|---|
| E0 | Sen obxectos nin ficheiros creados por nós. Efectos internos do sistema que non controlamos (traballo, rexistro do traballo, auditoría, caché de plans) | Permitido | Permitido; os efectos internos declárase que existen |
| E1 | Crea obxectos temporais só no **QTEMP** do propio traballo | Permitido | **Prohibido** |
| E2 | Crea artefactos fóra de bibliotecas, pero no sistema: spool, ficheiros IFS, paquetes SQL, historial | Permitido se se rexistra | **Prohibido** |
| E3 | Crea ou modifica obxectos en bibliotecas persistentes | Só en bibliotecas de laboratorio autorizadas | **Prohibido** |

A v0.1 permitía QTEMP en SISTEMA-APP se se autorizaba. Desde a v0.2, por indicación expresa, non se permite en modo estrito (D-03).

Precisión: a clase dunha operación é unha **clasificación nosa**, con etiqueta:
- *Confirmado (Doc)* se a documentación o di;
- *Observado no laboratorio* se o di B6.5;
- *Inferido* noutro caso.

Unha operación só se considera E0 en modo estrito se a súa clasificación non é só *Inferida*.

### B6.4 Requisitos mínimos de L2 para SISTEMA-APP (decisión nova, Proposta)

Antes de calquera conexión da ferramenta a SISTEMA-APP, coñécense e rexístranse, sen modificar nada:
1. as autoridades especiais do perfil usado (o perfil de usuario empregado ou un perfil técnico dedicado);
2. se o perfil ten autoridade de modificación sobre algún obxecto de LIB-APP-\*;
3. os controis de servidor que existan (só se informan; non se instalan nin se cambian).

Se o perfil ten autoridades especiais amplas (por exemplo, \*ALLOBJ), o **risco residual** rexístrase e decídese en L3 se se acepta. A ferramenta non pode compensalo.

Obter estes datos é unha lectura que, en SISTEMA-APP, só pode facer o responsable ou alguén autorizado. Queda Pendente.

### B6.5 Proba de pegada en SISTEMA-LAB (reformulada)

O procedemento formulouse na v0.2 e mantense sen cambios. Para cada método candidato fanse estas comprobacións en SISTEMA-LAB, antes e despois da súa execución:

| Comprobación | Antes e despois de cada método | Etiqueta |
|---|---|---|
| Obxectos nas bibliotecas do ámbito e en QGPL (paquetes SQL) | `OBJECT_STATISTICS` e comparación de listas | Proposta |
| Ficheiros no directorio persoal do usuario e en /tmp | Listaxe do IFS (servizo SQL do IFS ou orde) | Proposta; método Pendente |
| Spool do usuario | Servizo SQL ou orde de traballo co spool | Proposta; método Pendente |
| QTEMP | Non é observable desde outro traballo. Por iso, para M-1q, a pegada E1 dedúcese da definición, non da observación | Inferido |
| Auditoría | Fóra da proba (efecto E0 declarado) | — |

Un resultado sen pegada **non demostra** ausencia absoluta de efectos, só que non se observaron nas comprobacións feitas.

Na v0.3 cambia o que significa o resultado:

| Resultado no laboratorio | Significado |
|---|---|
| `NO_FOOTPRINT_OBSERVED` | Non se observou pegada **en SISTEMA-LAB**, nesta versión do método, co release, PTF, perfil e configuración rexistrados, e só nas comprobacións feitas. **Non** demostra ausencia de efectos nin di nada de SISTEMA-APP |
| `FOOTPRINT_OBSERVED(lista)` | O método non é E0. Descártase para modo estrito en calquera destino |
| `NOT_OBSERVABLE(motivo)` | Sen conclusión. Non pode chegar a modo estrito |

Contexto que se rexistra con cada resultado: versión do método e da ferramenta, release e grupos PTF, identidade do sistema, perfil de usuario e os seus atributos relevantes (directorio persoal, shell), versión do controlador ou cliente SSH, e data.

### B6.6 Autorización dun método para un destino (nova)

| Campo | Contido |
|---|---|
| Método e versión | Por exemplo, M-3 v1 |
| Destino | `SystemId` e `expected_identity` |
| Evidencia de laboratorio | Referencia ao resultado `NO_FOOTPRINT_OBSERVED` e ao seu contexto (B6.5) |
| Diferenzas coñecidas laboratorio ↔ destino | Release (7.4 ↔ 7.5), grupos PTF, perfil, configuración SSH, controlador… Cada diferenza indica se pode afectar á pegada: *Inferido* ou *Pendente* |
| Decisión | Autorizado / non autorizado, por quen e cando (L3) |
| Condicións | Ámbito (bibliotecas), xanelas, número máximo de execucións iniciais, observación posterior |
| Vixencia | Revogable. Caduca automaticamente se cambia a versión do método, o release ou o perfil do destino |

**Regras:**
1. Un resultado de SISTEMA-LAB é **condición necesaria e non suficiente**. Sen unha autorización explícita para o destino, a ferramenta rexeita o método nese perfil.
2. A autorización **non** converte a pegada en "demostrada en SISTEMA-APP". O estado da operación en SISTEMA-APP segue sendo "autorizada por política con evidencia de laboratorio".
3. Se a política permite observar a pegada en SISTEMA-APP con lecturas E0 autorizadas (por exemplo, listar obxectos antes e despois), o resultado rexístrase como evidencia **propia de SISTEMA-APP**, separada da do laboratorio.
4. Non hai herdanza automática entre destinos nin entre versións do método.

### B6.7 Inventario de operacións

Inventario formulado na v0.2 e mantido sen cambios na v0.3. Na data da v0.3, o estado de autorización en SISTEMA-APP (B6.6) era **non autorizado** para todas as operacións.

| Operación | Clase | Detalle | Etiqueta | Como evitala en modo estrito |
|---|---|---|---|---|
| SELECT sobre catálogos e servizos (`OBJECT_STATISTICS`, `SYSFILES`, `SYSPARTITIONSTAT`, `PROGRAM_INFO`, `BOUND_*`) | E0 | Lectura | Inferido | Non require evitala |
| Conexión JDBC (JTOpen) | E0 ou **E2** | Pode crear paquetes SQL se o *extended dynamic* está activo | Pendente: o valor por defecto de *extended dynamic* non se verificou durante a elaboración do documento | Fixar explicitamente *extended dynamic* desactivado e comprobalo coa proba de pegada |
| `CREATE ALIAS` na biblioteca analizada (R-SQL-HEX) | **E3** | Obxecto persistente. Xa existe `LIBLAB/ALIASLAB01` | Probado (transcrito) | Prohibido. Usar M-2, M-3, M-4 ou M-5 se pasan K-1/K-2 |
| `CREATE ALIAS` en QTEMP (M-1q) | E1 | Desaparece ao rematar o traballo | Inferido | Prohibido. Mesma alternativa |
| `DSPPGMREF … OUTPUT(*OUTFILE) OUTFILE(QTEMP/…)` | E1 | Ficheiro temporal | Confirmado (Doc: o formato do outfile é QWHDRPPR) | **Non hai alternativa coñecida sen obxectos**: capacidade `UNAVAILABLE_BY_POLICY` |
| `DSPPGMREF … OUTPUT(*PRINT)` | E2 | Spool | Confirmado (Doc) | Prohibido |
| `DSPFD`, `DSPOBJD` a outfile | E1 | — | Confirmado (Doc) | Substituír por catálogos (§B4) |
| `Rfile -r` por SSH (M-2) | E0 (Inferido) | Lectura por rexistro | Pendente: proba de pegada | — |
| `IFS_READ_BINARY` sobre QSYS.LIB (M-3) | E0 (Inferido) | Lectura | Pendente | — |
| JTOpen record-level ou fluxo IFS (M-4, M-5) | E0 (Inferido) | Lectura | Pendente | — |
| Sesión SSH **interactiva** | **E2** (Hipótese) | Pode escribir historial no directorio persoal (IFS) | Pendente | Usar só ordes non interactivas e comprobalo coa proba de pegada |
| Ordes CL que só mostran información por SSH (`system "…"`) | Depende da orde | Moitas ordes de visualización escriben en spool se non son interactivas | Inferido | Non se usan en modo estrito salvo validación individual |
| Compilar, crear membros, `PGM-LAB-01` | E3 | — | — | Só no laboratorio |

## B7. Que construímos, que reutilizamos e que require probas reais

*Nota editorial: a táboa B9 da v0.1 non se inclúe nesta versión. O documento orixinal da v0.1 non se conserva (o ficheiro do arquivo só contén un marcador; ver `docs/IMPORT_STATUS.md`), e nin a v0.2 nin a v0.3 reproducían esa táboa. Para incorporala cómpre recuperar o documento orixinal. A táboa de probas desta sección pertence á v0.3 e non substitúe a táboa B9.*

A v0.3 mantén vixente a táboa B9 da v0.1 (non incluída; ver a nota anterior), con estes cambios:
- A conectividade pasa a ser "un provedor por capacidade, decidido por PoC-T".
- O modelo de identidade e evidencia **reutiliza GOLD-FULL e 6.8.1**.

| Proba | Máquina | Depende de |
|---|---|---|
| P-00a..d (identidade) | Ambas, só lectura | — |
| P0 de catálogos (columnas dispoñibles) | SISTEMA-LAB; despois SISTEMA-APP | P-00 |
| PoC-T (B3) | SISTEMA-LAB | P-00; paso 0 de F1-01; decisión sobre o membro de validación |
| Proba de pegada (B6.5) | SISTEMA-LAB | PoC-T |
| Inventario completo de LIB-LAB (= Q1 de F1-01) | SISTEMA-LAB | P0 |
| Inventario de LIB-APP-\* en modo estrito | SISTEMA-APP | Todo o anterior + autorización |

## B8. Pila tecnolóxica (sen cambios de fondo)

| Elemento | Proposta | Cambio respecto da v0.1 |
|---|---|---|
| Backend | Java 21, monólito modular | Xa non depende de JTOpen. Se gaña SSH, Java segue sendo válido: cliente SSH externo (OpenSSH do PC) ou unha libraría SSH de Java (sen avaliar, Pendente) |
| Persistencia | SQLite | — |
| Frontend / grafos | React + TS + Vite / Cytoscape.js | — |
| Parsers | Segundo a PoC de Inv. 6.8.1 | — |
| Node | Só se un parser o require | — |

## B9. Condicións de implementación: pista local e portas da conexión real (reescrita na v0.3)

### B9.1 Pista L — desenvolvemento local, permitida antes de PoC-T (Proposta)

Contido que se pode desenvolver e probar só no PC, sen conexión a ningún IBM i:

| Elemento | Proba local | Restrición |
|---|---|---|
| Modelo de dominio (B5, coas invariantes de B5.10) | Tests de invariantes | Sen tipos de JTOpen nin de ningún cliente SSH no modelo |
| Persistencia (SQLite) | Migracións, consultas, reproducibilidade | — |
| Formato do snapshot e manifesto | Inmutabilidade e verificación de hashes | — |
| Hashes H-SOURCE-BYTES | Vectores de Inv. 6.8.1 §26.5.1 | Valida o script e a nosa implementación, **non** o IBM i |
| Evidencias e cobertura | Casos de INV-EV e INV-COV | — |
| **Interfaces dos provedores** (`CatalogQueryProvider`, `MemberReadProvider`, `CompiledReferenceProvider`) e a garda de identidade | Con **provedores de reprodución**, que serven gravacións sintéticas (B4.12) | Os provedores reais **non se implementan** ata abrir G-4 para a súa capacidade. A garda de identidade próbase con identidades sintéticas |
| Allowlist e validación de nomes e parámetros | Tests de rexeitamento | — |
| UI de exploración sobre snapshots sintéticos | Revisión manual | A UI mostra que os datos son sintéticos |

**Garantías desta pista:**
- Ningún módulo da pista L abre conexións de rede cara a IBM i. Compróbase revisando as dependencias do build (Proposta).
- Os datos sintéticos levan os identificadores de suposto (B4.12).
- Unha capacidade só pasa a "soportada" despois da verificación real do seu incremento.

### B9.2 Portas da conexión real

| Porta | Condición | Aplica a | Estado |
|---|---|---|---|
| G-1 | P-00b..d completados no laboratorio; `expected_identity` fixada (A1.2) | SISTEMA-LAB | Pendente |
| G-2 | Aliases SSH separados e `ALIAS-SSH-A` retirado ou sen uso (H-01) | Ambos | Pendente |
| G-3 | P0 de catálogos executado en SISTEMA-LAB | SISTEMA-LAB | Pendente (en parte transcrito en B-16) |
| G-4 | PoC-T completada **para a capacidade** que se vai usar, coa decisión D-02/D-04 tomada para ela | Por capacidade | Pendente |
| G-5 | Proba de pegada `NO_FOOTPRINT_OBSERVED` do método (B6.5) | Para usalo en modo estrito | Pendente |
| G-6 | Requisitos L2 coñecidos (B6.4), autorización do método para o destino (B6.6) e P-00a executado | **Só SISTEMA-APP** | Pendente |

**Orde:** SISTEMA-LAB pode conectarse coa ferramenta cando G-1..G-4 estean abertas para a capacidade en cuestión. Por exemplo, I-1 só necesita a capacidade de catálogo. SISTEMA-APP require G-1..G-6.

**Aclaración:** as execucións manuais xa previstas noutros documentos (F1-01, P0 en ACS) seguen o seu propio protocolo e **non** son conexións da ferramenta. B9 non as modifica.

## Cuestións abertas (pendentes de probas, non bloquean a revisión v0.3)

1. Transporte e método de lectura por capacidade (PoC-T).
2. Columnas exactas de identidade dispoñibles en SISTEMA-LAB 7.4 e en SISTEMA-APP 7.5 (P-00, P0).
3. Reutilizar `PGM-LAB-01` ou crear un membro propio de PoC-T. Pódese decidir cando se prepare PoC-T.
4. Se en SISTEMA-APP se aceptan as referencias compiladas como `UNAVAILABLE_BY_POLICY` (só afecta a I-6).
5. SSH en SISTEMA-LAB (F-05) e acceso de base de datos a SISTEMA-APP (F-09).
6. Relación entre SISTEMA-APP/LIB-APP-\* e CLIENTE-A (C-01): sen confirmar e sen asumir.

## Decisións sometidas a aprobación na v0.3

Estado na data da v0.3: **PROPOSED** (pendentes de aprobación). Este documento non recolle o estado posterior destas decisións.

1. **Modelo B5 + invariantes B5.10** como extensión, e non substitución, de GOLD-FULL v0.1.3 e Inv. 6.8.1. Inclúe a corrección C-12 (retirar `CAPTURE_METHOD_VALIDATED_ELSEWHERE`).
2. **Abrir a pista L** (B9.1): desenvolvemento local con datos sintéticos e provedores de reprodución, sen conexión real.
3. **Orde de incrementos I-1..I-6** (B4.12), con I-1 = identidade, capacidades, bibliotecas, obxectos, snapshot, cobertura e erros.
4. **Modelo de seguridade en tres capas** (B6.1–B6.2) e a regra de **autorización por método e destino** (B6.6). Quen outorga as autorizacións para SISTEMA-APP pódese decidir máis adiante, antes de G-6.
5. **Regras de identidade** de A1.2.2: comparar só o mesmo identificador entre canles; `expected_identity` como conxunto. A elección final dos identificadores obrigatorios queda para despois de P-00.

O resto (transporte, método de lectura, `PGM-LAB-01`, `DSPPGMREF` en SISTEMA-APP) **queda aberto ata as probas**.

## Estado do proxecto na data da v0.3

- **Novos feitos confirmados (Doc, 27-11-2026):**
  - o nome do sistema é o atributo de rede SYSNAME;
  - `NETWORK_ATTRIBUTE_INFO` require 7.4 SF99704 nivel 25 / 7.5 SF99950 nivel 4;
  - o nome da RDB local coincide por defecto co nome do sistema, pero pode ser outro;
  - `DATABASE()` equivale a CURRENT SERVER;
  - `SYSTEM_STATUS_INFO`: `SERIAL_NUMBER` desde 7.4 SF99704 nivel 7, número de serie virtual desde 7.5 SF99950 nivel 5 / 7.4 SF99704 nivel 26, `PARTITION_UUID` desde 7.5 SF99950 nivel 12, sen referencia para 7.4.
- **Decisións PROPOSED:** V3-1..V3-6 (táboa 0.3). Nota: a táboa 0.3 chega a V3-7. Consérvase a enumeración orixinal da v0.3.
- **Decisión corrixida (PROPOSED, incluída na decisión 1 da sección anterior):** C-12. Retírase `CAPTURE_METHOD_VALIDATED_ELSEWHERE` (v0.2 B5.3).
- **Decisión REJECTED na proposta v0.3 (descartada e rexistrada):** v0.2 B6.5 "só `NO_FOOTPRINT_OBSERVED` permite o uso en modo estrito", porque permitía extrapolar do laboratorio ao destino. Substitúese por B6.5 + B6.6.
- **Hipóteses novas:** o número de serie é compartido entre particións (Inferido); un perfil sen autoridade sobre LIB-APP-\* pode xerar efectos E1/E2 (Inferido).
- **Ficheiros a actualizar:** a v0.3 non modificou ningún outro documento. Tras a súa aprobación, deben actualizarse os mesmos que xa indicaba a v0.2: `PROJECT_SPECIFICATION.md`, `DECISIONS_AND_OPEN_QUESTIONS.md`, `VALIDATION_AND_TEST_PLAN.md`.
- **Seguinte paso previsto na v0.3:** aprobar ou corrixir as cinco decisións da sección anterior. Despois, iniciar a pista L e, en paralelo, preparar P-00b no laboratorio.

## Fontes (consultadas o 27-11-2026)

- IBM Documentation 7.4 — *PROGRAM_INFO view*: https://www.ibm.com/support/knowledgecenter/ssw_ibm_i_74/rzajq/rzajqviewprograminfo.htm
- IBM Documentation 7.4 — *OBJECT_STATISTICS table function*: https://www.ibm.com/support/knowledgecenter/ssw_ibm_i_74/rzajq/rzajqudfobjectstat.htm
- IBM Documentation 7.2 — *OBJECT_STATISTICS* (autoridade e 01548): https://www.ibm.com/support/knowledgecenter/ssw_ibm_i_72/rzajq/rzajqudfobjectstat.htm
- IBM Support — *IBM i SQL Services information* (lista de bibliotecas con `*ALLSIMPLE`): https://www.ibm.com/support/pages/node/7235711
- IBM Support — 01548 en funcións do sistema: https://www.ibm.com/support/pages/node/687139
- IBM Ideas IBMI-I-3676 — fonte en `OBJECT_STATISTICS` e `BOUND_MODULE_INFO` (resposta do Db2 for i team): https://ibm-power-systems.ideas.ibm.com/ideas/IBMI-I-3676
- IBM Documentation 7.4 — *BOUND_MODULE_INFO view*: https://www.ibm.com/support/knowledgecenter/ssw_ibm_i_74/rzajq/rzajqviewboundmodule.htm
- IBM Support — *IBM i Services (SQL)* (dispoñibilidade por release e PTF): https://www.ibm.com/support/pages/ibm-i-services-sql
- IBM Documentation 7.6 — *SYSMEMBERSTAT view*: https://www.ibm.com/support/knowledgecenter/ssw_ibm_i_76/rzajq/rzajqviewsysmemberstat.htm
- IBM Ideas IBMI-I-3946 — PTF de `SYSMEMBERSTAT`: https://ibm-power-systems.ideas.ibm.com/ideas/IBMI-I-3946
- IBM Documentation 7.4 — *SYSFILES view*: https://www.ibm.com/support/knowledgecenter/ssw_ibm_i_74/rzajq/rzajqviewsysfiles.htm
- IBM Support — *QSYS2.SYSTEM_STATUS_INFO*: https://www.ibm.com/support/pages/qsys2systemstatusinfo
- IBM Documentation 7.4 — *IFS_READ table functions*: https://www.ibm.com/support/knowledgecenter/ssw_ibm_i_74/rzajq/rzajqudfifsread.htm
- IBM Documentation 7.4 — *Rfile*: https://www.ibm.com/support/knowledgecenter/ssw_ibm_i_74/rzahz/rzahzrfile.htm
- IBM Documentation 7.1 — *Qshell db2 utility*: https://www.ibm.com/support/knowledgecenter/ssw_ibm_i_71/rzahz/rzahzdb2utility.htm
- IBM Documentation 7.4 — *DSPPGMREF*: https://www.ibm.com/docs/hu/ssw_ibm_i_74/cl/dsppgmref.htm
- IBM Ideas IBMI-I-4732 — petición de API para DSPPGMREF: https://ibm-power-systems.ideas.ibm.com/ideas/IBMI-I-4732
- IBM Documentation 7.4 — *Port numbers for host servers*: https://www.ibm.com/support/knowledgecenter/ssw_ibm_i_74/rzajr/rzajrservicesandports.htm
- IBM Toolbox for Java — *JDBC properties* (o valor por defecto de *extended dynamic* está pendente de cotexo): https://jt400.sourceforge.net/com/ibm/as400/access/doc-files/JDBCProperties.html
- IBM Documentation 7.3 — *Network attributes* (SYSNAME): https://www.ibm.com/support/knowledgecenter/ssw_ibm_i_73/rzakz/rzakzneta.htm
- IBM Support — *QSYS2.NETWORK_ATTRIBUTE_INFO*: https://www.ibm.com/support/pages/node/6981867
- IBM Documentation 7.4 — *Relational database* (nome da RDB do sistema): https://www.ibm.com/docs/ssw_ibm_i_74/db2/rbafzrelationaldb.htm
- IBM Support — entrada \*LOCAL do directorio RDB: https://www.ibm.com/support/pages/node/643485
- IBM Documentation 7.1 — *DATABASE* (equivalente a CURRENT SERVER): https://www.ibm.com/support/knowledgecenter/ssw_ibm_i_71/db2/rbafzscadatabase.htm
- IBM Support — *QSYS2.SYSTEM_STATUS_INFO* (número de serie e partición; lido o 27-11-2026): https://www.ibm.com/support/pages/qsys2systemstatusinfo