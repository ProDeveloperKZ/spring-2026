-- Extra constraints and idempotency keys
-- No two active tasks with the same title in one project
CREATE UNIQUE INDEX uq_tasks_active_title
    ON tasks (project_id, LOWER(title))
    WHERE status NOT IN ('DONE', 'CANCELLED');

CREATE TABLE idempotency_keys (
    idempotency_key UUID        PRIMARY KEY,
    task_id         BIGINT      NOT NULL REFERENCES tasks (id) ON DELETE CASCADE,
    created_at      TIMESTAMPTZ NOT NULL
);
