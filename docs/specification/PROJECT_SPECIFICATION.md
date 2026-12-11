# Especificación e contexto do proxecto

**Nome de traballo:** IBM i Application Intelligence  
**Estado:** fase de investigación e deseño; non existe aínda unha arquitectura de implementación pechada.  
**Obxectivo xeral:** construír unha ferramenta xenérica para descubrir, analizar, relacionar e documentar aplicacións IBM i mediante análise estática determinista, metadatos do sistema e evidencias verificables.

## 1. Contexto

O proxecto nace da necesidade de comprender aplicacións IBM i existentes, especialmente aplicacións legacy que poden combinar linguaxes, xeracións de RPG, fontes, obxectos compilados, ficheiros DDS, SQL e programas CL.

O primeiro caso de uso previsto é unha aplicación de cliente, denominada aquí **CLIENTE-A** (aplicación `APLICACION-LEGACY-A`), aínda sen acceso confirmado. A aplicación coñecida como referencia de deseño está organizada en varias bibliotecas e contén RPG III e código ILE. Estímase que o servidor é IBM i 7.5, pero esa estimación non debe tratarse como dato confirmado. O deseño debe contemplar polo menos IBM i 7.4 e 7.5, con detección de capacidades e PTF.

A ferramenta debe ser xenérica: o caso do cliente servirá para validar e aplicar a solución, non para definir artificialmente os seus límites.

## 2. Problema que se quere resolver

En aplicacións IBM i antigas, o coñecemento técnico e funcional pode estar distribuído entre:
- fontes RPG de distintos formatos e xeracións;
- fontes CL/CLLE;
- DDS de ficheiros físicos, lóxicos e pantallas/informes;
- membros de ficheiros fonte;
- obxectos compilados (`*PGM`, `*MODULE`, `*SRVPGM`, `*FILE`, etc.);
- metadatos Db2 for i;
- configuración do sistema, bibliotecas e library lists;
- chamadas estáticas e dinámicas;
- SQL embebido e SQL dinámico;
- overrides de ficheiros e contexto de execución;
- documentación existente, ás veces incompleta ou desactualizada.

Unha inspección manual ou unha simple busca textual non abonda para reconstruír con fiabilidade as relacións e o comportamento. Tampouco abonda con consultar só metadatos ou referencias de obxectos compilados.

## 3. Obxectivos funcionais

A visión funcional inicial inclúe:

### 3.1 Inventario e extracción
- Descubrir bibliotecas e obxectos relevantes.
- Identificar tipos de obxecto, atributos, membros e fontes.
- Extraer metadatos de programas, módulos, service programs e ficheiros.
- Obter referencias dispoñibles dos obxectos compilados.
- Ler os membros fonte conservando información de codificación/CCSID e procedencia.
- Rexistrar que se puido extraer, que fallou e por que.

### 3.2 Análise de fontes
- Analizar RPG III, RPG IV fixed, RPG IV free e ILE RPG.
- Contemplar SQLRPGLE e, como linguaxes auxiliares, CL/CLLE e DDS.
- Construír unha representación intermedia canónica independente do parser.
- Detectar procedementos, subrutinas, programas, módulos, ficheiros, chamadas, operacións e referencias.
- Manter posicións de fonte, diagnósticos e fragmentos de evidencia.

### 3.3 Resolución de dependencias
- Resolver chamadas a programas e procedementos cando a información permita facelo.
- Resolver `/COPY` e inclusións.
- Relacionar programas cos ficheiros físicos/lóxicos e cos obxectos correspondentes.
- Analizar chamadas CL e comandos relevantes.
- Resolver referencias SQL estáticas e conservar as dinámicas como tales.
- Considerar library list, cualificación de nomes, configuración de compilación e contexto.
- Distinguir dependencia directa, transitiva, compilada, declarada e potencial.

### 3.4 Arquitectura técnica e mapa da aplicación
- Construír un catálogo de compoñentes.
- Representar relacións entre programas, módulos, service programs, ficheiros, táboas, vistas, membros e outros obxectos.
- Mostrar dependencias e camiños de relación.
- Permitir navegar desde unha entidade ao seu código fonte e á evidencia que xustifica cada relación.
- Permitir identificar zonas non resoltas e elementos externos.

### 3.5 Arquitectura funcional e regras de negocio
- Analizar fluxo de control e fluxo de datos.
- Identificar condicións, cálculos, validacións, transicións de estado, autorizacións e actualizacións.
- Extraer **regras candidatas** con condición, acción, entradas, saídas, entidades afectadas e evidencia.
- Relacionar regras con instrucións, procedementos, programas e datos.
- Documentar procesos que atravesan varios programas cando a evidencia permita reconstruílos.
- Distinguir comportamento do código de interpretación empresarial: un nome de campo ou un literal non demostra por si só unha política de negocio.

### 3.6 Visualización e documentación
- Interface web para explorar inventario, dependencias, compoñentes, regras e evidencias.
- Diagramas e vistas filtrables.
- Exportación/documentación técnica e funcional.
- Posible asistencia de IA para explicar e redactar documentación a partir de resultados deterministas.

## 4. Obxectivos non funcionais

- **Determinismo:** o mesmo corpus, configuración e versión de análise debe producir resultados equivalentes.
- **Trazabilidade:** cada resultado debe conservar fonte e evidencia.
- **Transparencia:** incerteza, ambigüidade e falta de permisos deben ser visibles.
- **Compatibilidade:** arquitectura extensible a releases, PTF e dialectos diferentes.
- **Seguridade:** extracción read-only por defecto; mínimo privilexio; protección de fontes e credenciais.
- **Reproducibilidade:** cada análise debe ter versión, configuración, instante, capacidades detectadas e estado por fase.
- **Rendemento:** poder analizar varias bibliotecas e grandes volumes de membros sen bloquear a UI.
- **Mantibilidade:** parsers substituíbles, IR estable e módulos separados.
- **Incrementalidade:** poder detectar fontes/obxectos modificados e reanalizar só o necesario, mantendo a consistencia.

## 5. Ámbito lingüístico e técnico inicial

| Área | Ámbito desexado | Observación |
|---|---|---|
| RPG III / OPM RPG | Incluír | Especial atención a especificacións H/F/E/I/C/O, indicadores, ciclo RPG, subrutinas e formato de fonte |
| RPG IV fixed | Incluír | Sintaxe tradicional e operacións de columna |
| RPG IV free | Incluír | Sintaxe free e estruturas modernas |
| ILE RPG / RPGLE | Incluír | Módulos, procedementos, prototipos, chamadas e binding |
| SQLRPGLE | Incluír | SQL embebido e variables host |
| CL / CLP | Incluír | Chamadas, overrides, library lists, comandos e execución |
| CLLE | Incluír | ILE CL e relación con módulos/programas |
| DDS | Incluír | PF/LF e, se procede, DSPF/PRTF/ICF |
| SQL Db2 for i | Incluír | Catálogos, dependencias e SQL embebido |
| Outros linguaxes | Por avaliar | Non ampliar o alcance sen un caso de uso e unha estratexia de parser |

O soporte debe expresarse por capacidade concreta, non cun único selo “compatible”. Por exemplo: un parser pode recoñecer a sintaxe RPG III pero non representar correctamente todas as súas semánticas; unha ferramenta pode extraer metadatos de módulos sen poder reconstruír o fluxo funcional.

## 6. Delimitación do MVP

O MVP debe demostrar unha cadea vertical útil:
1. conectar a un IBM i de laboratorio con permisos limitados;
2. detectar release, PTF e capacidades;
3. inventariar bibliotecas/obxectos/membros;
4. extraer fontes e metadatos básicos;
5. analizar polo menos un subconxunto representativo de RPG e CL;
6. crear IR con posicións e diagnósticos;
7. resolver algunhas dependencias estáticas con estados explícitos;
8. persistir resultados e evidencias;
9. expoñer unha API e unha UI básica de exploración.

A extracción de regras de negocio avanzada e a documentación asistida por IA deben chegar despois de demostrar a corrección do parsing, da resolución e do fluxo de control/datos.

## 7. Elementos inicialmente fóra do alcance ou non priorizados

Nunha primeira formulación quedaron fóra:
- data lineage completo;
- health check;
- métricas operativas avanzadas.

Poden revisarse se se demostra que son necesarios, pero non deben entrar no MVP por inercia.

Non se pretende:
- executar ou modificar programas do cliente;
- substituír ARCAD Discover nin outros produtos comerciais;
- prometer unha reconstrución perfecta do comportamento dinámico;
- inferir políticas empresariais sen evidencia;
- converter o sistema nunha plataforma RAG que invente dependencias.

## 8. Papel da IA

A análise central debe ser determinista:
- lexer/parser;
- AST/IR;
- resolución semántica;
- análise de fluxo;
- extracción de patróns;
- grafo de dependencias;
- persistencia de evidencias.

A IA pode:
- explicar unha regra candidata;
- agrupar regras relacionadas;
- suxerir nomes e descricións;
- resumir compoñentes;
- elaborar documentación técnica/funcional;
- propoñer preguntas para revisión humana.

A IA non pode:
- crear dependencias confirmadas;
- resolver silenciosamente nomes dinámicos;
- afirmar que unha condición é política empresarial sen evidencia;
- ocultar que unha relación é ambigua ou inferida.

Toda saída de IA debe referenciar IDs existentes de regras/evidencias e pasar validación estrutural.

## 9. Perfil da desenvolvedora e implicacións de acompañamento

A desenvolvedora ten experiencia junior en backend e traballa con Java, Spring, SQL, DB2, RPGLE e IBM i. A arquitectura debe explicarse progresivamente e con exemplos. Non asumir experiencia profunda en compiladores, teoría de grafos ou semántica de RPG III. Evitar solucións innecesariamente complexas ou tecnoloxías de moda sen xustificación.

## 10. Criterio de éxito

A ferramenta será útil se pode producir unha representación navegable e verificable dunha aplicación IBM i, deixando claro:
- que compoñentes existen;
- como se relacionan;
- que dependencias están demostradas;
- que regras candidatas se poden extraer;
- de que evidencia procede cada resultado;
- que partes non se puideron resolver e por que.

A calidade non se mide polo número de arestas ou regras que produce, senón pola proporción de resultados correctos, explicables e verificables.
