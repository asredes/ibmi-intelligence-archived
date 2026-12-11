-- V001: esquema relacional dos snapshots de I-1 (B5.4, B5.5, B5.7, B5.2; decisións D-3, D-5, D-11).
-- As sentenzas sepáranse con liñas "-- @@" (MigrationRunner). Non modificar unha migración xa aplicada:
-- o seu SHA-256 gárdase en schema_migration e compróbase en cada apertura.

-- D-5: orixe única da base de datos (SYNTHETIC ou REAL). Non se mesturan orixes.
CREATE TABLE database_info (
    key   TEXT PRIMARY KEY,
    value TEXT NOT NULL
);
-- @@
CREATE TABLE snapshot (
    snapshot_id     TEXT PRIMARY KEY,
    state           TEXT NOT NULL CHECK (state IN ('WRITING', 'FINALIZED')),
    data_origin     TEXT NOT NULL CHECK (data_origin IN ('SYNTHETIC', 'REAL')),
    content_hash    TEXT NOT NULL,
    manifest_hash   TEXT NOT NULL,
    manifest_json   TEXT NOT NULL,
    canon_rule      TEXT NOT NULL,
    manifest_rule   TEXT NOT NULL,
    identity_status TEXT NOT NULL CHECK (identity_status IN ('MATCH', 'WEAKENED', 'MISMATCH')),
    has_system_profile INTEGER NOT NULL CHECK (has_system_profile IN (0, 1)),
    release_raw     TEXT,
    job_ccsid_raw   TEXT,
    CHECK (has_system_profile = 1 OR (release_raw IS NULL AND job_ccsid_raw IS NULL))
);
-- @@
CREATE TABLE extraction_run (
    snapshot_id  TEXT PRIMARY KEY REFERENCES snapshot (snapshot_id),
    run_id       TEXT NOT NULL UNIQUE,
    system_id    TEXT NOT NULL,
    profile_id   TEXT NOT NULL,
    mode         TEXT NOT NULL CHECK (mode IN ('LAB', 'STRICT_READ_ONLY')),
    data_origin  TEXT NOT NULL CHECK (data_origin IN ('SYNTHETIC', 'REAL')),
    tool_version TEXT NOT NULL,
    started_at   TEXT NOT NULL,
    ended_at     TEXT NOT NULL,
    state        TEXT NOT NULL CHECK (state IN ('FINISHED', 'ABORTED'))
);
-- @@
CREATE TABLE run_provider (
    snapshot_id TEXT NOT NULL REFERENCES snapshot (snapshot_id),
    provider_id TEXT NOT NULL,
    version     TEXT NOT NULL,
    kind        TEXT NOT NULL,
    footprint   TEXT NOT NULL,
    PRIMARY KEY (snapshot_id, provider_id)
);
-- @@
CREATE TABLE raw_artifact (
    snapshot_id TEXT NOT NULL REFERENCES snapshot (snapshot_id),
    hash        TEXT NOT NULL,
    media_type  TEXT NOT NULL,
    size        INTEGER NOT NULL,
    bytes       BLOB NOT NULL,
    PRIMARY KEY (snapshot_id, hash),
    CHECK (length(bytes) = size)
);
-- @@
CREATE TABLE evidence (
    snapshot_id         TEXT NOT NULL REFERENCES snapshot (snapshot_id),
    evidence_id         TEXT NOT NULL,
    system_id           TEXT NOT NULL,
    kind                TEXT NOT NULL CHECK (kind IN ('CATALOG_ROW', 'COMMAND_OUTPUT', 'HUMAN_DECLARATION', 'DERIVED')),
    preservation        TEXT NOT NULL CHECK (preservation IN ('PRIMARY_PRESERVED', 'TRANSCRIBED', 'DECLARED')),
    artifact_hash       TEXT,
    locator_step        INTEGER,
    locator_row         INTEGER,
    produced_by_process TEXT NOT NULL,
    produced_by_rule    TEXT,
    produced_by_version TEXT NOT NULL,
    declaration_text    TEXT,
    PRIMARY KEY (snapshot_id, evidence_id),
    FOREIGN KEY (snapshot_id, artifact_hash) REFERENCES raw_artifact (snapshot_id, hash),
    -- INV-EV-1
    CHECK ((preservation = 'DECLARED') = (artifact_hash IS NULL))
);
-- @@
CREATE TABLE evidence_column (
    snapshot_id TEXT NOT NULL,
    evidence_id TEXT NOT NULL,
    ordinal     INTEGER NOT NULL,
    column_name TEXT NOT NULL,
    PRIMARY KEY (snapshot_id, evidence_id, ordinal),
    FOREIGN KEY (snapshot_id, evidence_id) REFERENCES evidence (snapshot_id, evidence_id)
);
-- @@
CREATE TABLE evidence_source (
    snapshot_id        TEXT NOT NULL,
    evidence_id        TEXT NOT NULL,
    source_evidence_id TEXT NOT NULL,
    PRIMARY KEY (snapshot_id, evidence_id, source_evidence_id),
    FOREIGN KEY (snapshot_id, evidence_id) REFERENCES evidence (snapshot_id, evidence_id),
    FOREIGN KEY (snapshot_id, source_evidence_id) REFERENCES evidence (snapshot_id, evidence_id)
);
-- @@
CREATE TABLE profile (
    snapshot_id             TEXT PRIMARY KEY REFERENCES snapshot (snapshot_id),
    profile_id              TEXT NOT NULL,
    system_id               TEXT NOT NULL,
    mode                    TEXT NOT NULL CHECK (mode IN ('LAB', 'STRICT_READ_ONLY')),
    provider_id             TEXT NOT NULL,
    declaration_evidence_id TEXT,
    FOREIGN KEY (snapshot_id, declaration_evidence_id) REFERENCES evidence (snapshot_id, evidence_id)
);
-- @@
CREATE TABLE profile_allowed_library (
    snapshot_id TEXT NOT NULL REFERENCES snapshot (snapshot_id),
    library     TEXT NOT NULL,
    PRIMARY KEY (snapshot_id, library)
);
-- @@
CREATE TABLE expected_identifier (
    snapshot_id TEXT NOT NULL REFERENCES snapshot (snapshot_id),
    ordinal     INTEGER NOT NULL,
    type        TEXT NOT NULL,
    role        TEXT NOT NULL CHECK (role IN ('MANDATORY', 'PARTITION_DISCRIMINATOR', 'CHANNEL', 'INFORMATIVE')),
    value       TEXT NOT NULL,
    PRIMARY KEY (snapshot_id, ordinal),
    UNIQUE (snapshot_id, type)
);
-- @@
CREATE TABLE observed_identifier (
    snapshot_id  TEXT NOT NULL REFERENCES snapshot (snapshot_id),
    ordinal      INTEGER NOT NULL,
    type         TEXT NOT NULL,
    availability TEXT NOT NULL CHECK (availability IN ('OBSERVED', 'UNAVAILABLE')),
    value        TEXT,
    channel      TEXT NOT NULL,
    source       TEXT NOT NULL,
    evidence_id  TEXT,
    PRIMARY KEY (snapshot_id, ordinal),
    FOREIGN KEY (snapshot_id, evidence_id) REFERENCES evidence (snapshot_id, evidence_id),
    -- A1.2.2, regra 5: un identificador non dispoñible non se substitúe por un valor.
    CHECK ((availability = 'OBSERVED') = (value IS NOT NULL))
);
-- @@
CREATE TABLE identity_finding (
    snapshot_id TEXT NOT NULL REFERENCES snapshot (snapshot_id),
    ordinal     INTEGER NOT NULL,
    code        TEXT NOT NULL,
    type        TEXT NOT NULL,
    detail      TEXT NOT NULL,
    PRIMARY KEY (snapshot_id, ordinal)
);
-- @@
CREATE TABLE ptf_group (
    snapshot_id TEXT NOT NULL REFERENCES snapshot (snapshot_id),
    group_id    TEXT NOT NULL,
    level_raw   TEXT NOT NULL,
    status_raw  TEXT,
    PRIMARY KEY (snapshot_id, group_id)
);
-- @@
CREATE TABLE system_profile_evidence (
    snapshot_id TEXT NOT NULL,
    evidence_id TEXT NOT NULL,
    PRIMARY KEY (snapshot_id, evidence_id),
    FOREIGN KEY (snapshot_id, evidence_id) REFERENCES evidence (snapshot_id, evidence_id)
);
-- @@
CREATE TABLE capability (
    snapshot_id TEXT NOT NULL REFERENCES snapshot (snapshot_id),
    name        TEXT NOT NULL,
    state       TEXT NOT NULL CHECK (state IN ('AVAILABLE', 'UNAVAILABLE', 'UNAUTHORIZED', 'UNAVAILABLE_BY_POLICY', 'UNKNOWN')),
    policy_rule TEXT,
    detail      TEXT,
    PRIMARY KEY (snapshot_id, name),
    CHECK ((state = 'UNAVAILABLE_BY_POLICY') = (policy_rule IS NOT NULL))
);
-- @@
CREATE TABLE capability_evidence (
    snapshot_id TEXT NOT NULL,
    name        TEXT NOT NULL,
    evidence_id TEXT NOT NULL,
    PRIMARY KEY (snapshot_id, name, evidence_id),
    FOREIGN KEY (snapshot_id, name) REFERENCES capability (snapshot_id, name),
    FOREIGN KEY (snapshot_id, evidence_id) REFERENCES evidence (snapshot_id, evidence_id)
);
-- @@
CREATE TABLE assumption (
    snapshot_id   TEXT NOT NULL REFERENCES snapshot (snapshot_id),
    assumption_id TEXT NOT NULL CHECK (assumption_id LIKE 'PV-%'),
    statement     TEXT NOT NULL,
    PRIMARY KEY (snapshot_id, assumption_id)
);
-- @@
-- D-3: un paso non iniciado non ten texto enviado, resultado, duración nin artefacto; un executado tenos todos.
CREATE TABLE extraction_step (
    snapshot_id          TEXT NOT NULL REFERENCES snapshot (snapshot_id),
    ordinal              INTEGER NOT NULL CHECK (ordinal >= 1),
    operation            TEXT NOT NULL,
    capability           TEXT NOT NULL,
    scope_kind           TEXT NOT NULL CHECK (scope_kind IN ('SYSTEM', 'LIBRARY')),
    scope_library        TEXT,
    execution_kind       TEXT NOT NULL CHECK (execution_kind IN ('NOT_ATTEMPTED', 'EXECUTED')),
    not_attempted_reason TEXT CHECK (not_attempted_reason IN ('POLICY', 'PRIOR_FAILURE', 'CAPABILITY_UNAVAILABLE', 'RUN_ABORTED')),
    policy_rule          TEXT,
    detail               TEXT,
    channel              TEXT,
    sent_text            TEXT,
    outcome              TEXT CHECK (outcome IN ('COMPLETED', 'COMPLETED_WITH_WARNINGS', 'UNAUTHORIZED', 'UNAVAILABLE', 'FAILED')),
    classification_rule  TEXT,
    sql_state            TEXT,
    sql_code             INTEGER,
    row_count            INTEGER CHECK (row_count IS NULL OR row_count >= 0),
    started_at           TEXT,
    duration_ms          INTEGER CHECK (duration_ms IS NULL OR duration_ms >= 0),
    artifact_hash        TEXT,
    PRIMARY KEY (snapshot_id, ordinal),
    FOREIGN KEY (snapshot_id, artifact_hash) REFERENCES raw_artifact (snapshot_id, hash),
    CHECK ((scope_kind = 'SYSTEM') = (scope_library IS NULL)),
    CHECK (
        (execution_kind = 'NOT_ATTEMPTED'
            AND not_attempted_reason IS NOT NULL AND detail IS NOT NULL
            AND channel IS NULL AND sent_text IS NULL AND outcome IS NULL AND classification_rule IS NULL
            AND sql_state IS NULL AND sql_code IS NULL AND row_count IS NULL
            AND started_at IS NULL AND duration_ms IS NULL AND artifact_hash IS NULL)
        OR
        (execution_kind = 'EXECUTED'
            AND not_attempted_reason IS NULL AND policy_rule IS NULL AND detail IS NULL
            AND channel IS NOT NULL AND sent_text IS NOT NULL AND outcome IS NOT NULL
            AND classification_rule IS NOT NULL AND started_at IS NOT NULL AND duration_ms IS NOT NULL
            AND artifact_hash IS NOT NULL)
    ),
    -- INV-COV-4
    CHECK ((COALESCE(not_attempted_reason, '') = 'POLICY') = (policy_rule IS NOT NULL))
);
-- @@
CREATE TABLE step_parameter (
    snapshot_id  TEXT NOT NULL,
    step_ordinal INTEGER NOT NULL,
    key          TEXT NOT NULL,
    value        TEXT NOT NULL,
    PRIMARY KEY (snapshot_id, step_ordinal, key),
    FOREIGN KEY (snapshot_id, step_ordinal) REFERENCES extraction_step (snapshot_id, ordinal)
);
-- @@
CREATE TABLE step_assumption (
    snapshot_id   TEXT NOT NULL,
    step_ordinal  INTEGER NOT NULL,
    assumption_id TEXT NOT NULL,
    PRIMARY KEY (snapshot_id, step_ordinal, assumption_id),
    FOREIGN KEY (snapshot_id, step_ordinal) REFERENCES extraction_step (snapshot_id, ordinal),
    FOREIGN KEY (snapshot_id, assumption_id) REFERENCES assumption (snapshot_id, assumption_id)
);
-- @@
CREATE TABLE step_warning (
    snapshot_id           TEXT NOT NULL,
    step_ordinal          INTEGER NOT NULL,
    ordinal               INTEGER NOT NULL,
    code_kind             TEXT NOT NULL CHECK (code_kind IN ('SQLSTATE', 'SQLCODE', 'MESSAGE_ID', 'TOOL')),
    code                  TEXT NOT NULL,
    message               TEXT NOT NULL,
    authorization_related INTEGER NOT NULL CHECK (authorization_related IN (0, 1)),
    classification_rule   TEXT,
    PRIMARY KEY (snapshot_id, step_ordinal, ordinal),
    FOREIGN KEY (snapshot_id, step_ordinal) REFERENCES extraction_step (snapshot_id, ordinal),
    -- INV-COV-3
    CHECK (authorization_related = 0 OR classification_rule IS NOT NULL)
);
-- @@
CREATE TABLE coverage_record (
    snapshot_id   TEXT NOT NULL REFERENCES snapshot (snapshot_id),
    ordinal       INTEGER NOT NULL,
    scope_kind    TEXT NOT NULL CHECK (scope_kind IN ('SYSTEM', 'LIBRARY')),
    scope_library TEXT,
    capability    TEXT NOT NULL,
    state         TEXT NOT NULL CHECK (state IN ('SCOPE_COMPLETE', 'SCOPE_PARTIAL', 'SCOPE_UNAUTHORIZED', 'SCOPE_UNAVAILABLE',
                                                 'SCOPE_UNAVAILABLE_BY_POLICY', 'SCOPE_FAILED', 'SCOPE_NOT_ATTEMPTED')),
    basis         TEXT NOT NULL CHECK (basis IN ('STEP', 'AGGREGATE')),
    step_ordinal  INTEGER NOT NULL,
    row_count     INTEGER,
    reason        TEXT NOT NULL,
    PRIMARY KEY (snapshot_id, ordinal),
    FOREIGN KEY (snapshot_id, step_ordinal) REFERENCES extraction_step (snapshot_id, ordinal),
    CHECK ((scope_kind = 'SYSTEM') = (scope_library IS NULL))
);
-- @@
CREATE TABLE coverage_child (
    snapshot_id       TEXT NOT NULL,
    coverage_ordinal  INTEGER NOT NULL,
    child_scope_kind  TEXT NOT NULL CHECK (child_scope_kind IN ('SYSTEM', 'LIBRARY')),
    child_library     TEXT NOT NULL DEFAULT '',
    PRIMARY KEY (snapshot_id, coverage_ordinal, child_scope_kind, child_library),
    FOREIGN KEY (snapshot_id, coverage_ordinal) REFERENCES coverage_record (snapshot_id, ordinal)
);
-- @@
CREATE TABLE object_observation (
    snapshot_id      TEXT NOT NULL,
    step_ordinal     INTEGER NOT NULL,
    row_index        INTEGER NOT NULL CHECK (row_index >= 0),
    system_id        TEXT NOT NULL,
    namespace        TEXT NOT NULL,
    library          TEXT NOT NULL,
    name             TEXT NOT NULL,
    object_type      TEXT NOT NULL,
    incarnation_kind TEXT NOT NULL CHECK (incarnation_kind IN ('KNOWN', 'UNKNOWN')),
    created_raw      TEXT,
    incarnation_id   TEXT NOT NULL,
    evidence_id      TEXT NOT NULL,
    PRIMARY KEY (snapshot_id, step_ordinal, row_index),
    FOREIGN KEY (snapshot_id, step_ordinal) REFERENCES extraction_step (snapshot_id, ordinal),
    FOREIGN KEY (snapshot_id, evidence_id) REFERENCES evidence (snapshot_id, evidence_id),
    -- INV-OI-4
    CHECK ((incarnation_kind = 'KNOWN') = (created_raw IS NOT NULL))
);
-- @@
CREATE INDEX ix_object_observation_library ON object_observation (snapshot_id, library, object_type, name);
-- @@
CREATE TABLE object_attribute (
    snapshot_id  TEXT NOT NULL,
    step_ordinal INTEGER NOT NULL,
    row_index    INTEGER NOT NULL,
    column_name  TEXT NOT NULL,
    value_kind   TEXT NOT NULL CHECK (value_kind IN ('PRESENT', 'NULL', 'COLUMN_ABSENT')),
    raw_value    TEXT,
    PRIMARY KEY (snapshot_id, step_ordinal, row_index, column_name),
    FOREIGN KEY (snapshot_id, step_ordinal, row_index) REFERENCES object_observation (snapshot_id, step_ordinal, row_index),
    CHECK ((value_kind = 'PRESENT') = (raw_value IS NOT NULL))
);
-- @@
CREATE TABLE diagnostic (
    snapshot_id   TEXT NOT NULL REFERENCES snapshot (snapshot_id),
    diagnostic_id TEXT NOT NULL,
    severity      TEXT NOT NULL CHECK (severity IN ('ERROR', 'WARNING', 'INFO')),
    code_kind     TEXT CHECK (code_kind IN ('SQLSTATE', 'SQLCODE', 'MESSAGE_ID', 'TOOL')),
    code          TEXT,
    message       TEXT NOT NULL,
    step_ordinal  INTEGER,
    evidence_id   TEXT,
    rule          TEXT,
    PRIMARY KEY (snapshot_id, diagnostic_id),
    FOREIGN KEY (snapshot_id, step_ordinal) REFERENCES extraction_step (snapshot_id, ordinal),
    FOREIGN KEY (snapshot_id, evidence_id) REFERENCES evidence (snapshot_id, evidence_id),
    CHECK ((code_kind IS NULL) = (code IS NULL))
)
