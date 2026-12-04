-- Version 4: idempotent Kafka event deduplication and task audit log (Week 11 / SIS 3).
CREATE SEQUENCE task_audit_seq START WITH 1 INCREMENT BY 50;

CREATE TABLE processed_events (
    event_id     UUID         PRIMARY KEY,
    topic        VARCHAR(100) NOT NULL,
    processed_at TIMESTAMPTZ  NOT NULL
);

CREATE TABLE task_audit_log (
    id            BIGINT       PRIMARY KEY,
    event_id      UUID         NOT NULL UNIQUE,
    task_id       BIGINT       NOT NULL,
    project_code  VARCHAR(16)  NOT NULL,
    event_type    VARCHAR(40)  NOT NULL,
    payload_title VARCHAR(120) NOT NULL,
    recorded_at   TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_task_audit_task_id ON task_audit_log (task_id);
