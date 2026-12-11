# Fixture de base de datos anterior a B′ (DATOS SINTÉTICOS)

`i1-b1-v002.dbfixture` é unha base de datos SQLite **sintética** creada co código da Etapa B, antes de aplicar
a Etapa B′: esquema V001 + V002 e modelo de contido `I1-B1`. Contén un único snapshot (`legacy-snap-1`) xerado
desde o fixture de dominio `TestSnapshots`. Non contén datos de ningún sistema IBM i real.

- Xerado o 2026-11-27 cun programa local que chama `SqliteDatabase.create` e `SqliteSnapshotRepository.save`
  das clases compiladas da Etapa B.
- SHA-256 do ficheiro: `ee56d39e08c49dd8136c4749d73563eecca6808b062400573321fc063b958b0e`.
- `i1-b1-v002.counts.properties`: número de filas por táboa no momento da xeración.

Uso: `LegacyUpgradeTest` copia o ficheiro a un directorio temporal, ábreo (aplícase V003) e comproba que non se
perdeu ningunha fila nin byte e que o snapshot I1-B1 se rexeita explicitamente ao cargalo co modelo I1-B2.
A extensión `.dbfixture` evita as regras `*.db` de `.gitignore`, pensadas para bases de datos locais e non para fixtures de test.

# Fixture de base de datos V003 con snapshots I1-B2 (C5c, DATOS SINTÉTICOS)

`i1-b2-v003.dbfixture` é unha base de datos SQLite **sintética** creada co código anterior a V004 (commit
`3817bbf`, migracións V001–V003 e modelo de contido `I1-B2`). Non contén datos de ningún sistema IBM i real.

- Xerado o 2026-12-04 cun programa local (`MakeV003Fixture`, fóra do repositorio) que, coas clases compiladas dese
  código, comproba que `MigrationRunner.MIGRATIONS` ten tres migracións, chama `SqliteDatabase.create` e garda con
  `SqliteSnapshotRepository.save` catro snapshots I1-B2 construídos con `TestSnapshots`:
  - `v003-standard`, `v003-extended` e `v003-unconfirmed`: os fixtures dos golden I1-B2. Os seus `content_hash`
    son os mesmos que os de `tests/golden/stage-b/` (o contido canónico non depende dos identificadores);
  - `v003-empty-artifact`: o fixture estándar cun paso máis que referencia un artefacto de 0 bytes.

  Cada snapshot cargouse de novo e comparouse co orixinal antes de pechar a base.
- SHA-256 do ficheiro: `5d368afcf52a258a7ac29583f5c793e9b961086b6007775279d642810ca38f29`.
- `i1-b2-v003.counts.properties`: número de filas por táboa no momento da xeración (sen `schema_migration`).
- `i1-b2-v003.hashes.properties`: `content_hash` e `manifest_hash` de cada snapshot.

Uso: `V003UpgradeTest` copia o ficheiro a un directorio temporal, ábreo (aplícase V004) e comproba que non se perdeu
ningunha fila nin byte, que as filas históricas quedan con `delivery_report` nulo e que os catro snapshots se cargan
e verifican como I1-B2 cos mesmos hashes.
