-- @foreign-keys-off
-- Migración de PROBA (só V004MigrationTest): fai os mesmos tipos de cambio que V004 (borra triggers, reconstrúe
-- snapshot e crea unha táboa) e falla a metade. Todo debe desfacerse.
DROP TRIGGER trg_snapshot_no_delete
-- @@
DROP TRIGGER trg_snapshot_insert_writing_same_origin
-- @@
CREATE TABLE snapshot_rebuilt (snapshot_id TEXT PRIMARY KEY)
-- @@
INSERT INTO snapshot_rebuilt SELECT snapshot_id FROM snapshot
-- @@
CREATE TABLE run_interruption (snapshot_id TEXT PRIMARY KEY)
-- @@
INSERT INTO table_that_does_not_exist VALUES (1)
