# Decisións provisionais, riscos e cuestións abertas

## 1. Decisións de dirección xa establecidas

Estas son orientacións do proxecto, non todas decisións técnicas irreversibles:

1. Construír unha ferramenta xenérica, non unha solución ad hoc para CLIENTE-A.
2. Desenvolver primeiro a ferramenta e despois aplicala ao cliente.
3. Deseñar para RPG III/OPM e ILE, ademais de RPG IV fixed/free.
4. Considerar IBM i 7.4 e 7.5 como releases obxectivo iniciais, con detección real de PTF/capacidades.
5. Non esixir unha auditoría manual previa de todas as fontes para poder desenvolver a ferramenta.
6. Usar análise estática determinista como núcleo.
7. Usar IA como capa auxiliar de explicación/documentación, non como fonte de dependencias confirmadas.
8. Preservar evidencia e procedencia en cada resultado.
9. Read-only por defecto no IBM i.
10. Distinguir resultados resoltos, ambiguos, dinámicos e descoñecidos.

## 2. Decisións técnicas aínda non pechadas

| Tema | Alternativas | Recomendación provisional | Que falta |
|---|---|---|---|
| Arquitectura | Monólito modular / microservizos | Monólito modular inicial con workers asíncronos | Validar carga, despregamento e separación de procesos |
| Backend | Java/Spring ou outra opción | Java/Spring é coherente coas competencias e ecosistema | Definir módulos, versións e límites |
| Conectividade IBM i | JDBC/JT400, APIs nativas, comandos | Abstracción de providers; JT400/JDBC como candidatos | PoC con membros, CCSID, permisos e DSPPGMREF |
| Parsers RPG | Strumenta, rpgleparser, Code for IBM i, parser propio | PoC comparativa; non casar aínda cun só | Corpus común, cobertura e licenzas |
| Parser CL | Strumenta, parser propio, outros | Investigar e comparar | Semántica de comandos e QCMDEXC |
| DDS | Parser comercial ou propio | PoC; integrar metadatos IBM i | Cobertura PF/LF e outros DDS |
| IR | Modelo canónico propio | Necesaria | Especificación formal e versionado |
| Persistencia | Relacional / grafo | Relacional primeiro, arestas como entidades | Consultas e escala reais |
| UI | React/TS ou alternativa | Non decidir antes de pechar API/modelo | Prototipo de exploración |
| Visualización | Libraría de grafos | Avaliar segundo UX e volume | Proba con grafos grandes |
| Despregamento | Centralizado, on-prem, axente | Preferir mínimo footprint no IBM i; avaliar extractor remoto | Rede, firewall, credenciais e datos |
| IA | API LLM / local / ningunha no MVP | Fóra do núcleo e posterior ao MVP | Privacidade, custo, gobernanza e formato |

## 3. Riscos técnicos prioritarios

### R1 — Cobertura real RPG III
Un parser pode aceptar parte da sintaxe sen modelar correctamente indicadores, ciclo implícito, especificacións e control de fluxo.

**Mitigación:** corpus RPG III representativo, revisión por persoa experta e validación con compilador/ambiente IBM i.

### R2 — Confundir referencias de fonte e obxecto compilado
O fonte pode estar desactualizado ou non coincidir co programa instalado.

**Mitigación:** almacenar ambas as fontes de evidencia por separado, con timestamps/hash/identidade do obxecto e estado de consistencia.

### R3 — Resolución incorrecta de nomes
Library list, biblioteca actual, cualificación, overrides e contexto de execución cambian o destino.

**Mitigación:** motor de resolución por contexto, estados de ambigüidade e probas con escenarios.

### R4 — Permisos incompletos
Un inventario pode parecer completo aínda que o usuario non teña permiso para ver certos obxectos.

**Mitigación:** perfil de capacidades/permisos e avisos de cobertura incompleta.

### R5 — CCSID e conversión
A conversión de fontes pode corromper caracteres ou columnas.

**Mitigación:** preservar bytes e metadatos, probar CCSID diferentes e validar posicións.

### R6 — SQL dinámico e comandos dinámicos
Non sempre se pode resolver unha referencia estaticamente.

**Mitigación:** modelar expresión dinámica e non inferir destinos non demostrables.

### R7 — Exceso de alcance
Tentar soportar todo RPG/CL/DDS e extraer regras complexas desde o primeiro MVP pode bloquear o proxecto.

**Mitigación:** vertical slice e matriz de capacidades por construción, sen afirmar soporte global.

### R8 — Dependencia dun produto comercial
Un parser pode ter custos, restricións de redistribución ou dependencia do provedor.

**Mitigación:** revisión contractual e arquitectura de adaptadores; alternativa de saída.

### R9 — Exposición de código do cliente
As fontes IBM i poden conter lóxica empresarial e información sensible.

**Mitigación:** análise on-prem ou controlada, permisos mínimos, cifrado, retención limitada, non enviar fontes a servizos externos sen autorización.

## 4. Cuestións abertas para investigación

### A. Arquitectura global
- Monólito modular con workers separados ou procesos independentes?
- Como executar análises longas, cancelación, reintentos e recuperación?
- Como versionar IR e resultados?
- Como facer análise incremental sen perder reproducibilidade?
- Que datos gardar como snapshot e durante canto tempo?

### B. IBM i
- Cal é o método máis fiable para ler membros fonte multi-member?
- Que APIs/commands concretos se precisan para DSPPGMREF e extracción?
- Que permisos exactos require cada operación?
- Como detectar CCSID e preservar posicións?
- Como tratar membros fonte sen obxecto compilado e obxectos sen fonte?

### C. Parsers
- Que parser cobre RPG III real, non só RPG IV?
- Como comparar ASTs e diagnósticos?
- Como versionar e distribuír parsers comerciais?
- Que facer con sintaxe descoñecida e recuperación parcial?
- Como parsear SQL embebido sen mesturar gramáticas?

### D. Modelo e resolución
- Identidade estable para obxectos e membros ao longo de AnalysisRuns?
- Modelo de arestas e tipos de dependencia?
- Como expresar condicións contextuais de resolución?
- Como modelar overrides e library lists sen simular o job completo?
- Como representar referencia declarada, resolta, compilada e runtime?

### E. Regras
- Cal é o nivel mínimo útil de CFG para RPG III?
- Como modelar indicadores e ciclo RPG?
- Que subconxunto de análise def-use é viable inicialmente?
- Como evitar duplicación de regras en subrutinas compartidas?
- Como avaliar precisión/recall das regras extraídas?

### F. Produto
- Que vistas necesita a primeira UI?
- Que formatos de exportación son necesarios?
- Que usuarios/roles utilizarán a ferramenta?
- Que volume de fontes/obxectos se espera?
- Que requisito de instalación, rede e operación ten o cliente?

## 5. Preguntas para o cliente/mentor antes de integrar

Non bloquear o deseño xenérico á espera destas respostas, pero recollelas:
- Release exacto e grupos PTF.
- Número de bibliotecas, obxectos, membros e tamaño aproximado.
- Tipos e proporción de RPG III, RPG IV fixed/free, ILE, CL, DDS e SQLRPGLE.
- Dispoñibilidade de fontes e obxectos compilados.
- Convencións de compilación e library lists.
- Permisos que se poden conceder a unha ferramenta read-only.
- Se se permite instalar algo no IBM i ou se a extracción debe ser remota.
- Restricións de rede, firewall, VPN e almacenamento.
- Requisitos de confidencialidade e retención do código.
- Casos de uso prioritarios: documentación, impacto de cambios, onboarding, modernización, análise de regras, etc.
- Criterios cos que o cliente consideraría correcta/útil a ferramenta.

## 6. Próxima secuencia de traballo recomendada

1. Investigación 6: arquitectura global de implementación.
2. Especificación da IR e modelo de evidencia.
3. Deseño da capa de extracción IBM i e PoC de conectividade.
4. Corpus de linguaxes e PoC de parsers.
5. Motor de resolución de dependencias.
6. MVP vertical end-to-end.
7. CFG e regras candidatas.
8. API/UI.
9. IA auxiliar e documentación.
10. Validación co cliente.

A orde pode cambiar se unha proba técnica revela un bloqueante, pero cada cambio debe xustificarse.
