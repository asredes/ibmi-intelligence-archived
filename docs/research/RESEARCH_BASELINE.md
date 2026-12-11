# Liña base da investigación técnica — Investigacións 1 a 5

**Estado:** síntese do traballo documental realizado ata o momento.  
**Advertencia:** non equivale a probas empíricas nun IBM i nin a unha auditoría exhaustiva de cada produto/parser. Antes de implementar, verificar as afirmacións contra documentación primaria actualizada e probar no ambiente correspondente.

## 0. Como interpretar este documento

Usar estas etiquetas:
- **Documentado:** aparece na documentación oficial ou do proxecto correspondente.
- **Candidato:** tecnoloxía/opción que merece unha proba, non decisión final.
- **Provisional:** conclusión de deseño razoable aínda non validada.
- **Pendiente:** require documentación adicional ou proba empírica.
- **Non soportado / descoñecido:** non afirmar capacidade.

Os identificadores de citas das conversas orixinais de ChatGPT non son ligazóns reutilizables por si sós. Claude debe volver localizar e citar as fontes primarias antes de converter estes puntos en requisitos finais.

---

# Investigación 1 — Parsers e linguaxes

## 1.1 Necesidade

A ferramenta non debe depender dun parser monolítico que só entenda un dialecto. Debe poder incorporar parsers diferentes e normalizar a súa saída nunha IR común.

Cobertura desexada:
- RPG III / OPM RPG;
- RPG IV fixed;
- RPG IV free;
- ILE RPG;
- SQLRPGLE;
- CL/CLLE;
- DDS.

## 1.2 Candidatos revisados

### `rpgleparser/rpgleparser`
- Parser ANTLR 4.6 en Java.
- Orientado a ILE RPG fixed/free.
- Non se demostrou cobertura de RPG III.
- Java 8/Maven e licenza LGPL 2.1 segundo o repositorio revisado.
- Runtime antigo e evidencia de corpus/cobertura insuficiente para adoptalo como fundamento sen PoC.
- **Conclusión:** candidato para experimento, non decisión de arquitectura.

Repositorio: https://github.com/rpgleparser/rpgleparser

### Code for IBM i — `vscode-rpgle`
- O proxecto inclúe parsers diferenciados para ILE e OPM.
- O parser OPM en TypeScript recoñece especificacións C/F/E/I/O, `**`, subrutinas, PLIST/KLIST, CALL/PARM/KFLD, agrupación de SQL e callbacks para `/COPY`, entre outros elementos.
- É valioso como referencia práctica para RPG tradicional.
- Limitacións observadas na revisión: o parser pode deter o procesamento en certos marcadores `**`; a resolución de definicións de ficheiros depende de integración externa; SQL embebido pode quedar agrupado sen análise semántica completa; hai tests incompletos ou placeholders.
- Licenza MIT segundo o repositorio revisado.
- **Conclusión:** candidato forte para PoC/referencia OPM; non equivale a un motor completo de análise de aplicacións.

Repositorio: https://github.com/halcyon-tech/vscode-rpgle (verificar URL e estado actual do proxecto antes de uso; o código pode estar integrado/renomeado dentro do ecosistema Code for IBM i).

### Strumenta RPG & DDS parser
- Solución comercial para analizar RPG e DDS.
- A documentación/revisión declara cobertura de RPG III e RPG IV fixed/free, SQLRPGLE e varios tipos DDS.
- Para RPG III: especificacións C/F/E/I e `**` declaradas completas; O parcial; H/L consumidas pero non necesariamente representadas nun AST completo; RPG II non soportado.
- Inclúe AST Kotlin/JVM con posicións de fonte e diagnósticos, CLI offline, extracción de SQL embebido/host variables e resolución de determinados vínculos DDS.
- Non resolve automaticamente `*LIBL` en todos os contextos.
- Licenzas comerciais con modalidades distintas (uso interno, distribución/servizo); confirmar dereitos e custo.
- **Conclusión:** candidato comercial prometedor, pero as declaracións de cobertura non substitúen unha proba propia co corpus real e unha revisión contractual.

### Strumenta CL parser
- Parser comercial CL/CLLE.
- A revisión indica nodos tipados para comandos coñecidos e fallback xenérico para comandos descoñecidos/personalizados.
- Non resolve automaticamente strings dinámicas de `QCMDEXC` nin simula todo o comportamento de comandos/contexto, como overrides.
- As definicións de comandos IBM (por exemplo, información de comandos do sistema) poden axudar a coñecer parámetros, pero non substitúen unha gramática e unha análise semántica.
- **Conclusión:** candidato, suxeito a PoC e licenza.

### Gramáticas TextMate de linguaxes IBM i
- `barrettotte/vscode-ibmi-languages` contén gramáticas para resaltado de sintaxe RPG III/RPG400, CL e DDS.
- Non é un parser semántico nin produce por si só AST fiable.
- **Conclusión:** útil para editor/resaltado, non para o núcleo de análise.

## 1.3 Arquitectura recomendada

Introducir adaptadores por linguaxe:
- `Rpg3ParserAdapter`
- `Rpg4FixedParserAdapter`
- `Rpg4FreeParserAdapter`
- `SqlRpgParserAdapter`
- `ClParserAdapter`
- `DdsParserAdapter`

Cada adaptador produce:
- nodos sintácticos normalizados;
- posicións de fonte;
- diagnósticos;
- elementos non soportados;
- referencias non resoltas;
- metadatos do parser e da súa versión.

A saída vai a unha **representación intermedia canónica (IR)**. A semántica e o motor de dependencias non deben depender do AST específico de Strumenta, ANTLR ou TypeScript.

## 1.4 Proba de concepto obrigatoria

Comparar polo menos:
1. parser RPG III/OPM;
2. parser RPG IV fixed/free;
3. parser SQLRPGLE;
4. parser DDS;
5. parser CL/CLLE.

Para cada candidato:
- compilabilidade/execución e instalación;
- licenza e dereitos de distribución;
- cobertura real por construción;
- posicións de fonte;
- recuperación tras erros;
- comportamento ante sintaxe non soportada;
- AST e facilidade de adaptación á IR;
- rendemento;
- corpus de tests e frecuencia de mantemento.

Non escoller un parser só porque parsea un exemplo feliz.

---

# Investigación 2 — Extracción de metadatos e fontes desde IBM i

## 2.1 Principio

A extracción debe combinar tres fontes complementarias:
1. IBM i Services / catálogos SQL de Db2 for i;
2. comandos e APIs nativos;
3. texto real dos membros fonte.

Ningunha das tres substitúe as outras.

## 2.2 Servizos e catálogos relevantes revisados

### `QSYS2.OBJECT_STATISTICS`
- Inventario de obxectos por biblioteca e tipo.
- Permisos importan: *EXECUTE sobre a biblioteca e permisos de lectura/obxecto para detalle.
- Pode haber resultados parciais ou avisos de autorización (por exemplo, SQL warning 01548).
- As columnas dispoñibles evolucionan por release/PTF.
- Preferir columnas explícitas e non `SELECT *`.

### `QSYS2.PROGRAM_INFO`
- Metadatos de programas e service programs.
- Complementa comandos como `DSPPGM`/`DSPSRVPGM` e APIs IBM.
- Non produce AST nin describe toda a lóxica interna.
- Permisos sobre biblioteca e obxecto poden limitar os datos visibles.

### `DSPPGMREF`
- Extrae referencias de obxectos compilados a ficheiros, programas, data areas e service programs, segundo tipo de programa.
- Pode producir outfile consultable.
- É unha evidencia moi útil para contrastar o fonte.
- Non resolve todas as chamadas dinámicas nin substitúe o parsing.
- O obxecto compilado pode non corresponder ao fonte actual.

### `QSYS2.BOUND_MODULE_INFO`
- Metadatos dos módulos ligados en programas ILE e service programs.
- Útil para reconstruír composición ILE.
- A dispoñibilidade depende de release/PTF; a revisión indicou 7.4 con SF99704 nivel 4 e base en 7.5, pero verificar a matriz oficial actual antes de codificar.

### `QSYS2.SYSFILES`
- Metadatos de ficheiros de base de datos e ficheiros fonte.
- Diferencia tipos nativos e tipos de obxecto SQL.
- A revisión destacou `BASED_ON_FILES` como columna con requisito de PTF en determinados niveis de 7.4/7.5.
- Permisos sobre biblioteca/obxecto afectan á visibilidade.

### `QSYS2.SYSTABLES` e `QSYS2.SYSCOLUMNS`
- Inventario de táboas/vistas/aliases e columnas.
- Deben conservarse nomes de sistema e nomes SQL longos cando existan.
- `TABLE_TYPE` diferencia varios tipos de obxecto (por exemplo, alias, logical file, physical file, SQL table e view).

### `QSYS2.SYSMEMBERSTAT`
- Metadatos por membro/partición, incluíndo membros de ficheiros fonte e outros ficheiros de base de datos.
- Dispoñibilidade de 7.4 depende de PTF; base en 7.5 segundo a revisión.
- Non devolve o contido do fonte.

### Catálogos SQL adicionais
- `SYSINDEXES`, `SYSKEYS`, `SYSCST`, `SYSCSTCOL`;
- `SYSROUTINES`, `SYSROUTINEDEP`;
- outros catálogos Db2 for i segundo a necesidade.

`SYSROUTINEDEP` é relevante para dependencias de rutinas SQL; non é un substituto universal para analizar SQL embebido en RPG.

## 2.3 Fonte e membros

- A listaxe de membros e os seus metadatos non equivalen á lectura do contido.
- A revisión da documentación JDBC indicou que o acceso SQL ordinario a un ficheiro con varios membros pode limitarse ao primeiro membro; un alias SQL pode seleccionar un membro concreto, pero crear alias modifica o sistema e require permisos.
- Avaliar JT400 record-level access, APIs nativas e/ou exportación IFS para ler membros.
- Preservar CCSID, bytes/texto orixinal, conversión, secuencia, membro, biblioteca e posición.
- Non asumir UTF-8 nin normalizar destrutivamente a fonte.

## 2.4 Release, PTF e capacidades

Non codificar a lóxica como un simple `if release == 7.4`. Detectar:
- release e versión;
- grupos PTF relevantes;
- servizos SQL existentes;
- columnas dispoñibles;
- permisos efectivos;
- capacidades por operación.

Modelo recomendado:
- `AVAILABLE`
- `UNAVAILABLE`
- `UNAUTHORIZED`
- `UNKNOWN`

A detección pode usar `SYSIBMADM.ENV_SYS_INFO`, `QSYS2.SERVICES_INFO`, `QSYS2.GROUP_PTF_INFO` e outras fontes oficiais, tras verificar dispoñibilidade exacta.

## 2.5 Arquitectura de extracción proposta

- `connection`: JDBC/JT400, xestión de sesión.
- `discovery`: release, PTF, servizos e perfil de capacidades.
- `inventory`: bibliotecas, obxectos, membros.
- `metadata`: programas, módulos, ficheiros e metadatos SQL.
- `references`: DSPPGMREF e referencias compiladas.
- `source`: lectura de membros e CCSID.
- `compatibility`: matriz de release/PTF/capacidades.

Usar IBM Toolbox for Java / JTOpen como candidato de conectividade, sen asumir que unha única API resolve todos os tipos de extracción.

Repositorio: https://github.com/IBM/JTOpen

## 2.6 Permisos e seguridade

- Perfil read-only por defecto.
- Non requirir *ALLOBJ como condición ordinaria.
- Documentar permisos por operación e por tipo de obxecto.
- Non interpretar “non aparece” como “non existe”: pode ser falta de autorización.
- Rexistrar extraccións incompletas e avisos SQL.
- Non gardar contrasinais en claro nin incluílos en logs.

## 2.7 Probas pendentes

- Consultas reais en IBM i 7.4 e 7.5.
- PTF mínimos para cada servizo/columna.
- Permisos mínimos por operación.
- Lectura de membros mediante JT400 e fidelidade CCSID.
- Comparación entre DSPPGMREF e análise do fonte.
- Rendemento con bibliotecas grandes.
- Comportamento ante obxectos sen fonte ou fontes desactualizadas.

---

# Investigación 3 — Modelo de información e catálogo técnico

Esta investigación foi tratada transversalmente nas conversas, pero aínda non se pechou unha especificación formal de dominio. As conclusións que deben preservarse son:

## 3.1 Entidades candidatas

- `AnalysisRun`: execución concreta de análise, versión/configuración e estado.
- `SystemProfile`: release, PTF, capacidades e información non sensible do sistema.
- `Library`: biblioteca IBM i.
- `Object`: obxecto IBM i, tipo, atributos e identidade.
- `SourceFile` / `SourceMember`: ficheiro fonte, membro, CCSID, secuencia, hash e contido/snapshot.
- `Program` / `Module` / `ServiceProgram`: compoñentes executables/ILE.
- `DatabaseFile` / `Table` / `View` / `Alias` / `Column`: estrutura de datos.
- `Dependency`: relación tipada e cualificada.
- `Evidence`: fragmento de fonte, metadato, resultado de comando ou catálogo.
- `Diagnostic`: erro, warning, limitación ou sintaxe non soportada.
- `BusinessRuleCandidate`: regra candidata extraída do código.
- `ParserRun`: parser/versión/configuración e resultado por membro.

Estas entidades son candidatas de modelado, non esquema de base de datos definitivo.

## 3.2 Evidencia obrigatoria

Toda relación ou regra debe poder apuntar a:
- AnalysisRun;
- sistema e perfil de capacidades;
- biblioteca/obxecto/ficheiro/membro;
- fonte e hash;
- liña/columna/offset ou rango;
- tipo de evidencia (fonte, metadato, comando, catálogo, compilado, inferencia);
- método que a produciu e versión;
- estado de resolución e confianza cualitativa.

## 3.3 Identidade e versionado

Non usar o nome do obxecto como identidade única global. Considerar biblioteca, tipo, nome de sistema, membro e contexto do sistema. Separar identidade lóxica da versión observada nunha análise. Un obxecto pode cambiar entre AnalysisRuns; non sobrescribir a historia sen control.

---

# Investigación 4 — Resolución de dependencias

## 4.1 Principio fundamental

“Que depende de que?” non ten unha única resposta. Cómpre distinguir:
1. referencia declarada no fonte;
2. candidato de destino;
3. resolución estática segundo regras de IBM i;
4. referencia observada no obxecto compilado;
5. destino efectivo en execución, se o contexto permite coñecelo.

Non mesturar estas capas.

## 4.2 Chamadas a programas

- Analizar `CALL` e variantes relevantes.
- Resolver nome cualificado cando sexa explícito.
- Para nomes non cualificados, considerar library list, biblioteca actual, configuración e contexto dispoñible.
- Se o destino se constrúe dinamicamente ou procede dunha variable non constante, conservar como dinámico/non resolto.
- Distinguir CALL a programa de chamadas a procedementos ILE (`CALLP`, prototipos, binding), que teñen semántica distinta.

Estados recomendados:
- `RESOLVED`
- `AMBIGUOUS`
- `DYNAMIC`
- `UNRESOLVED`
- `EXTERNAL`
- `UNSUPPORTED`

## 4.3 `/COPY` e inclusións

- Resolver ficheiro/membro e orde de busca.
- Considerar cualificación e contexto/library list.
- Permitir inclusións recursivas e detectar ciclos.
- Gardar a relación e o contido expandido sen perder a orixe.
- Non asumir que un `/COPY` se resolve igual en todos os ambientes de compilación.

## 4.4 Ficheiros e overrides

Unha declaración F-spec non determina necesariamente un único obxecto físico en runtime.

Distinguir:
- ficheiro declarado no RPG;
- ficheiro lóxico usado polo programa;
- ficheiro físico subxacente;
- override potencial;
- destino efectivo en execución.

`OVRDBF` pode ter ámbito e duración diferentes (`*CALLLVL`, `*ACTGRPDFN`, `*JOB`), orde, eliminación con `DLTOVR` e interacción co momento de apertura do ficheiro. Non aplicar un override globalmente a toda referencia. Sen secuencia/contexto de execución suficiente, indicar “posible override” ou “destino condicionado”, non destino efectivo confirmado.

## 4.5 PF/LF e DDS

- Un programa pode abrir un logical file, que á súa vez se basea nun physical file.
- Preservar as dúas arestas.
- Usar DDS (`PFILE`, `JFILE`, `REF`, `REFFLD` etc.) e metadatos de catálogo (`SYSFILES`, `SYSTABLES`, `SYSCOLUMNS`) para complementar.
- Permitir análise inversa de impacto desde PF/columna a LF/programas.

## 4.6 SQL embebido e dinámico

Analizar AST SQL para:
- SELECT;
- INSERT;
- UPDATE;
- DELETE;
- MERGE;
- CREATE VIEW;
- CALL;
- cursores e sentenzas relacionadas.

Considerar:
- SQL naming vs system naming;
- nomes cualificados e non cualificados;
- `DFTRDBCOL` e configuración de compilación;
- biblioteca/schema por defecto e contexto de autorización;
- host variables;
- SQL dinámico (`PREPARE`, `EXECUTE IMMEDIATE`).

Se o SQL é dinámico e non se pode coñecer a sentenza concreta, rexistrar unha referencia dinámica. Se unha sentenza é constante e se pode analizar, resolver só o que se demostre.

Contrastar con referencias SQL almacenadas no Object Information Repository e con `DSPPGMREF` cando corresponda, lembrando que fonte e obxecto compilado poden diverxer.

## 4.7 CL e comandos

Analizar, entre outros:
- `CALL`;
- `OVRDBF`;
- `SBMJOB`;
- `ADDLIBLE` / `RMVLIBLE`;
- `CHGCURLIB`;
- `RUNSQL`;
- `QCMDEXC`.

Un comando dinámico pasado a `QCMDEXC`, comandos personalizados ou parámetros construídos en variables poden non ser resolubles estaticamente. Non inventar o destino.

## 4.8 Arquitectura por fases

1. Extracción.
2. Normalización.
3. Resolución de contexto.
4. Busca de candidatos.
5. Resolución/validación.
6. Construción do grafo.

Resolvers candidatos:
- `ProgramCallResolver`
- `ProcedureResolver`
- `IncludeResolver`
- `FileResolver`
- `SqlResolver`
- `IleBindingResolver`
- `DdsResolver`
- `ClCommandResolver`

A extracción debe quedar separada da resolución, para poder mellorar os resolvers sen reler todo o sistema.

## 4.9 Directas, transitivas e ciclos

- Gardar arestas directas e calcular transitivas como vista/consulta derivada.
- Non atribuír a A acceso directo a un ficheiro só porque A chama B e B accede a el.
- Detectar ciclos de chamadas e inclusións.
- Mostrar camiños de dependencia e a evidencia de cada aresta.

## 4.10 Casos de proba mínimos

1. CALL cualificado.
2. CALL non cualificado e library list.
3. CALL con destino variable.
4. CALLP/procedemento ILE.
5. `/COPY` cualificado.
6. `/COPY` por orde de busca.
7. `/COPY` recursivo/ciclo.
8. F-spec + OVRDBF.
9. Override con ámbitos diferentes.
10. SQL cualificado.
11. SQL non cualificado.
12. SQL dinámico.
13. LF baseado en PF.
14. QCMDEXC dinámico.
15. ILE modules/service programs/binding.
16. Programa externo non incluído no ámbito.
17. Obxecto compilado e fonte diverxentes.

---

# Investigación 5 — Extracción de regras de negocio

## 5.1 Definición operativa

Unha regra candidata é unha condición, restrición, cálculo ou decisión do código que afecta ao comportamento funcional. Non toda instrución é unha regra de negocio.

Tipos candidatos:
- validación;
- cálculo;
- decisión;
- restrición;
- estado/transición;
- autorización;
- temporal;
- integridade;
- orquestración;
- excepción/tratamento de erro.

## 5.2 Modelo de regra

Campos candidatos:
- `id`;
- `application_id`;
- `rule_type`;
- `name`;
- `description`;
- `condition`;
- `action`;
- `inputs`;
- `outputs`;
- `affected_entities`;
- `code_elements`;
- `evidence_ids`;
- `analysis_status`;
- `interpretation_status`;
- notas e preguntas abertas.

Distinguir:
- regra detectada mecanicamente;
- regra candidata con interpretación;
- regra revisada por persoa;
- regra aceptada como regra funcional/empresarial.

## 5.3 Fluxo de control

Para extraer regras con condicións hai que construír un CFG (Control Flow Graph):
- nodos de instrución;
- arestas de fluxo;
- condicións de bifurcación;
- unión de rutas;
- loops;
- retornos e saltos.

En RPG IV considerar estruturas modernas (`IF`, `ELSE`, `ELSEIF`, `SELECT`, `WHEN`, `DOW`, `DOU`, `FOR`) e operacións tradicionais (`IFEQ`, `IFNE`, `ANDxx`, `ORxx`, etc.).

Non confundir recoñecemento sintáctico dunha condición con análise completa de todas as rutas.

## 5.4 RPG III e indicadores

RPG III require unha análise específica de indicadores:
- indicadores de rexistro;
- indicadores de control;
- indicadores de campo;
- indicadores de resultado;
- indicadores de overflow;
- indicadores especiais/ciclo.

Considerar `SETON`, `SETOFF`, `COMP`, operacións condicionadas, posicións de indicador e uso posterior. Non tratar todos os indicadores como variables booleanas ordinarias sen modelar o seu ciclo de vida e semántica.

## 5.5 Ciclo implícito RPG

Os programas RPG tradicionais poden ter fluxo implícito:
- inicialización;
- lectura de rexistros;
- procesamento de detalle;
- control break/totais;
- saída;
- condicións de fin (`LR`) e indicadores asociados.

O CFG debe representar tanto:
- fluxo explícito das instrucións;
- semántica implícita do ciclo RPG cando corresponda.

As subrutinas (`EXSR`, `BEGSR`, `ENDSR`) e saltos (`GOTO`, etiquetas) precisan representación e control de duplicación de regras.

## 5.6 Fluxo de datos

Construír relacións definition-use (def-use):
- asignacións;
- cálculos;
- variables globais;
- parámetros de entrada/saída;
- host variables SQL;
- valores lidos de ficheiros;
- data areas e outros recursos.

A análise interprocedemental é necesaria para seguir valores entre programas/procedementos, pero debe avanzar por fases. Se a orixe dun valor é externa ou descoñecida, conservar `UNKNOWN` en lugar de inventar un valor.

## 5.7 Operacións de datos

Recoñecer operacións de lectura/escritura:
- `READ`, `READE`, `READP`, `READPE`;
- `CHAIN`;
- `SETLL`, `SETGT`;
- `WRITE`, `UPDATE`, `DELETE`;
- `INSERT`, `SELECT`, `FETCH`, cursores SQL;
- bloqueo/desbloqueo cando corresponda.

Separar o feito técnico (“lee o rexistro”) da interpretación (“valida o cliente”). Un `CHAIN` seguido de `%FOUND` pode ser un patrón de validación candidato, non proba suficiente da intención empresarial.

## 5.8 Compilación condicional e listings

- Considerar `/IF`, `/ELSEIF`, `/ELSE`, `/ENDIF`.
- Distinguir texto existente de código incluído na compilación concreta.
- Gardar estado `INCLUDED`, `EXCLUDED` ou `UNKNOWN` segundo configuración e evidencias.
- Listings do compilador poden complementar a análise: fonte, `/COPY`, referencias cruzadas, directivas e liñas omitidas segundo opcións.
- Non depender dun listing como único mecanismo de extracción.

## 5.9 Arquitectura por fases

1. Parsing sintáctico.
2. Análise semántica.
3. CFG e fluxo de datos.
4. Extracción determinista de patróns.
5. Documentación/interpretación.

O motor determinista identifica condicións, operacións, valores e evidencias. A IA pode explicar e propoñer descricións, pero non crear unha regra confirmada.

## 5.10 Limitacións

- indicadores reutilizados;
- saltos;
- subrutinas;
- ciclo RPG implícito;
- parámetros externos;
- SQL dinámico;
- compilación condicional;
- diferenzas entre fonte e obxecto compilado;
- nomes opacos;
- dependencias externas non dispoñibles.

Distinguir instrución detectada, instrución alcanzable, condición demostrable, condición dependente de datos externos e comportamento observado en execución.

## 5.11 MVP progresivo

**Fase 1:** IF/ELSE/SELECT, condicións tradicionais, asignacións/cálculos, I/O básico, chamadas e evidencias.

**Fase 2:** indicadores RPG tradicional, SETON/SETOFF, COMP, CHAIN/READ/UPDATE, subrutinas/saltos e ciclo RPG.

**Fase 3:** def-use, parámetros, interprocedemental, SQL e integridade.

**Fase 4:** documentación, agrupación de regras, procesos multi-programa e asistencia de IA.

## 5.12 Corpus mínimo de probas

- IF/ELSE simple e anidado;
- condición tradicional RPG;
- indicador de resultado;
- SETON/SETOFF e indicador condicionado;
- EXSR;
- GOTO;
- ciclo RPG;
- cálculos;
- CHAIN + comprobación de resultado;
- UPDATE/WRITE;
- SQL embebido;
- parámetros externos;
- compilación condicional;
- regra distribuída entre programas.

**Nota:** os snippets ilustrativos usados durante a investigación non deben tratarse como código compilable. Crear exemplos válidos por dialecto e compilalos/probalos antes de usalos como golden tests.

---

# Síntese transversal

1. A ferramenta necesita máis que un parser: extracción + parsing + semántica + resolución + análise de fluxo + evidencias.
2. A IR canónica é unha peza arquitectónica central.
3. Fonte, metadatos e referencias compiladas son fontes de evidencia diferentes.
4. Release/PTF/permisos deben ser datos de primeira clase.
5. A incerteza debe estar modelada, non escondida.
6. O núcleo de dependencias e regras debe ser determinista.
7. A IA debe traballar sobre resultados estruturados e validados.
8. RPG III é un dos riscos técnicos principais, especialmente indicadores e ciclo implícito.
9. A selección de parser require PoC comparativa.
10. Aínda non se investigou en profundidade a arquitectura global de implementación, persistencia, API, frontend, despregamento e rendemento. Esa é unha das seguintes investigacións prioritarias.
