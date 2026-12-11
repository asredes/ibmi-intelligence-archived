-- @foreign-keys-off
-- Migración de PROBA (só V005MigrationTest): fai os mesmos tipos de cambio que V005 (borra triggers que mencionan
-- extraction_step, reconstrúe extraction_step co CHECK ampliado e borra a táboa orixinal) e falla a metade. Todo debe
-- desfacerse.
DROP TRIGGER trg_extraction_step_insert_only_writing
-- @@
DROP TRIGGER trg_step_warning_sent_only
-- @@
CREATE TABLE extraction_step_rebuilt AS SELECT * FROM extraction_step
-- @@
DROP TABLE extraction_step
-- @@
INSERT INTO table_that_does_not_exist VALUES (1)
