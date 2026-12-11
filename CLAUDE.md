# Instrucións para Claude Code

## Principios
- O núcleo debe ser determinista, reproducible e baseado en evidencias.
- A IA non pode inventar dependencias nin substituír parsing/resolución deterministas.
- Non declarar capacidades soportadas sen tests e evidencia.
- Distinguir resultados completos, parciais, ambiguos, non resoltos e descoñecidos.
- Non interpretar ausencia de resultados como ausencia real se a cobertura é incompleta.

## Documentación
- Comeza por `docs/IMPORT_STATUS.md`.
- Especificación: `docs/specification/`.
- Arquitectura: `docs/architecture/`.
- Investigación: `docs/research/`.
- Decisións: `docs/decisions/`.
- Validación: `docs/testing/`.
- Os marcadores `DOCUMENTO ORIXINAL PENDENTE` non son fontes técnicas.
- Non inventes documentos ausentes nin substitúas unha versión por outra.
- Non modifiques investigacións nin protocolos sen autorización explícita.

## Seguridade
- Non conectar ao sistema da aplicación (SISTEMA-APP) nin executar operacións contra sistemas reais sen autorización explícita.
- I-1 debe funcionar localmente con datos sintéticos.
- Non gardar credenciais nin datos reais de cliente no repositorio.
- Respectar as gardas de identidade e as capas de seguridade da arquitectura.

## Fluxo de traballo
- Antes de implementar, inspecciona o repositorio e presenta un plan.
- Traballa en incrementos pequenos e verificables.
- Engade tests para cada comportamento.
- Executa a suite relevante e informa dos resultados reais.
- Non afirmes que un test ou integración pasou se non foi executado.
