-- @foreign-keys-off
-- Migración de PROBA (só MigrationTest): deixa unha clave foránea rota. foreign_key_check debe impedir o commit.
CREATE TABLE fk_parent (id INTEGER PRIMARY KEY)
-- @@
CREATE TABLE fk_child (parent_id INTEGER REFERENCES fk_parent (id))
-- @@
INSERT INTO fk_child VALUES (42)
