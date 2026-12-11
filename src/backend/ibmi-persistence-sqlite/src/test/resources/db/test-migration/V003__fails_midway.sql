-- @foreign-keys-off
-- Migración de PROBA (só MigrationTest): fai cambios e falla a metade. Todo debe desfacerse.
DROP TRIGGER trg_snapshot_no_delete
-- @@
CREATE TABLE should_not_survive (x INTEGER)
-- @@
INSERT INTO table_that_does_not_exist VALUES (1)
