-- @foreign-keys-off
-- Migración de PROBA (só V005MigrationTest): deixa unha clave foránea rota cara a extraction_step. foreign_key_check
-- debe impedir o commit.
CREATE TABLE step_probe (snapshot_id TEXT NOT NULL, step_ordinal INTEGER NOT NULL,
    FOREIGN KEY (snapshot_id, step_ordinal) REFERENCES extraction_step (snapshot_id, ordinal))
-- @@
INSERT INTO step_probe VALUES ('snapshot-que-non-existe', 1)
