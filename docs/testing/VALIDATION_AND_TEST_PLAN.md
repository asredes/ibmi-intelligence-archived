# Plan de validación e calidade

## 1. Principio

Ningunha capacidade debe declararse “soportada” só porque existe unha clase, unha expresión regular ou un exemplo que parsea. O soporte debe estar demostrado por corpus, tests, versións e condicións de execución.

## 2. Matriz de soporte

Manter unha matriz por construción e contexto:

| Campo | Descrición |
|---|---|
| Linguaxe/dialecto | RPG III, RPG IV fixed, free, ILE, SQLRPGLE, CLP, CLLE, DDS |
| Construción | Ex. CALL, /COPY, CHAIN, indicador, OVRDBF |
| Parser | Nome e versión |
| Parseado | Si / parcial / non |
| Semántica | Completa / parcial / non |
| Resolución | Completa / contextual / non |
| Evidencia | Test ID e resultado |
| Ambiente | Release, PTF, compilador e configuración |
| Limitacións | Casos coñecidos non cubertos |

Non usar unha única etiqueta “RPG III soportado” se a cobertura é desigual.

## 3. Niveis de validación

### Nivel 1 — Unit tests
- Lexer/parser e adaptadores.
- Normalización AST → IR.
- Posicións de fonte.
- Diagnósticos.
- Resolvers e patróns semánticos.

### Nivel 2 — Golden tests
Cada exemplo de fonte ten:
- fonte orixinal;
- dialecto/formato/CCSID;
- resultado IR esperado;
- dependencias esperadas;
- regras candidatas esperadas;
- limitacións esperadas.

Os cambios de parser deben comparar o output co golden baseline.

### Nivel 3 — Integration tests
- IBM i real ou ambiente de laboratorio.
- Release e PTF documentados.
- Permisos e perfil de usuario coñecidos.
- Consultas SQL, comandos e APIs reais.
- Comparación entre saída da ferramenta e saída IBM i.

### Nivel 4 — End-to-end
- Conexión;
- descubrimento;
- extracción;
- parsing;
- resolución;
- persistencia;
- API;
- UI;
- exportación.

### Nivel 5 — Revisión experta
Unha persoa con coñecemento de RPG/IBM i revisa un conxunto de resultados, especialmente RPG III, indicadores, ciclo e overrides.

## 4. Corpus de probas por linguaxe

### RPG III / OPM
- Especificacións H/F/E/I/C/O.
- Indicadores de control e resultado.
- SETON/SETOFF.
- Operacións condicionadas.
- COMP.
- Subrutinas e EXSR.
- GOTO/etiquetas.
- Ciclo RPG e control breaks.
- Ficheiros e operacións de I/O.
- PLIST/KLIST, CALL/PARM.
- /COPY.
- SQL se procede no ambiente real.
- Variantes de formato/columnas e secuencias.

### RPG IV fixed/free e ILE
- IF/ELSE/ELSEIF/ENDIF.
- SELECT/WHEN/ENDSL.
- DOW/DOU/FOR.
- Prototipos e CALLP.
- Procedementos e módulos.
- Service programs e binding.
- Data structures e tipos.
- /COPY e directivas.
- Built-in functions relevantes.
- SQLRPGLE e host variables.

### CL/CLLE
- CALL e parámetros.
- OVRDBF/DLTOVR.
- ADDLIBLE/RMVLIBLE/CHGCURLIB.
- SBMJOB.
- RUNSQL.
- QCMDEXC dinámico e constante.
- Comandos definidos polo usuario.
- Variables e expresións CL.
- Ámbitos e secuencia de comandos.

### DDS
- PF e LF.
- PFILE/JFILE.
- REF/REFFLD.
- Claves e seleccións.
- DSPF/PRTF/ICF segundo alcance.
- Campos, tipos e referencias.

### SQL
- SQL naming/system naming.
- Nomes cualificados/non cualificados.
- SELECT/INSERT/UPDATE/DELETE/MERGE.
- JOINs e subconsultas.
- Cursors.
- CALL.
- SQL dinámico.
- Host variables.
- Vistas e dependencias de catálogos.

## 5. Corpus de resolución de dependencias

Como mínimo, cubrir os 17 escenarios enumerados en `RESEARCH_BASELINE.md`, Investigación 4. Engadir:
- mesmo nome de obxecto en dúas bibliotecas;
- library list con orde diferente;
- obxecto eliminado/inaccesible;
- fonte alterada despois da compilación;
- programa sen fonte;
- membro fonte sen obxecto compilado;
- permisos parciais;
- obxectos de sistema e externos.

## 6. Corpus de regras

Cubrir:
- condicións simples/anidadas;
- condicións tradicionais RPG;
- indicadores;
- loops;
- cálculos;
- fluxo de valores;
- lectura e validación;
- actualizacións;
- SQL;
- parámetros;
- chamadas interprocedementais;
- compilación condicional;
- código non alcanzable;
- excepcións e erros.

Para cada regra, definir:
- condición;
- acción;
- entradas/saídas;
- entidade afectada;
- fragmento fonte;
- ruta de control;
- supostos;
- estado de interpretación.

## 7. Métricas de calidade

Medir por tipo de resultado:
- precisión de parsing;
- taxa de recuperación tras erro;
- cobertura de construcións;
- precisión de resolución;
- recall de dependencias coñecidas;
- taxa de falsos positivos;
- taxa de falsos negativos;
- exactitude de posicións;
- proporción de resultados con evidencia;
- tempo e memoria por membro/obxecto/biblioteca;
- porcentaxe de extracción incompleta por permisos.

Para regras, usar un corpus revisado por persoas e medir precisión/recall por categoría. Non mesturar métricas de regra candidata con regras empresariais validadas.

## 8. Reproducibilidade

Cada AnalysisRun debe rexistrar:
- ID e instante;
- versión da ferramenta;
- versións dos parsers;
- configuración;
- identidade lóxica do sistema;
- release e PTF;
- perfil de capacidades;
- usuario técnico/rol sen gardar contrasinal;
- bibliotecas incluídas;
- hashes de fontes;
- estados por fase;
- erros e warnings.

## 9. Probas de seguridade

- Confirmar que a extracción non modifica obxectos nin fontes.
- Validar permisos mínimos.
- Comprobar logs e eliminación de segredos.
- Cifrar credenciais e datos en repouso/en tránsito.
- Probar separación entre clientes/ambientes.
- Comprobar que as fontes non se envían a servizos externos sen autorización.
- Probar exportacións para evitar filtración accidental.

## 10. Criterio para declarar unha función lista

Unha función só se considera lista cando:
1. ten alcance e limitacións definidos;
2. ten tests unitarios e golden tests;
3. ten polo menos unha validación de integración cando depende de IBM i real;
4. conserva evidencia e estados de resolución;
5. ten documentación de release/PTF/permisos;
6. non degrada casos xa soportados;
7. os falsos positivos coñecidos están documentados.
