-- Version 3: database-enforced invariants and persistent idempotency keys.
-- Partial functional unique index (PostgreSQL-specific): two active tasks in the same project
-- cannot share the same title, even under concurrent requests.
CREATE UNIQUE INDEX uq_tasks_active_title
    ON tasks (project_id, LOWER(title))
    WHERE status NOT IN ('DONE', 'CANCELLED');

CREATE TABLE idempotency_keys (
    idempotency_key UUID        PRIMARY KEY,
    task_id         BIGINT      NOT NULL REFERENCES tasks (id) ON DELETE CASCADE,
    created_at      TIMESTAMPTZ NOT NULL
);
