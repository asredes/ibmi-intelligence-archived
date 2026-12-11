-- @foreign-keys-off
-- Migración de PROBA (só V004MigrationTest): deixa unha clave foránea rota cara a snapshot. foreign_key_check debe
-- impedir o commit.
CREATE TABLE run_interruption (snapshot_id TEXT PRIMARY KEY REFERENCES snapshot (snapshot_id))
-- @@
INSERT INTO run_interruption VALUES ('snapshot-que-non-existe')
