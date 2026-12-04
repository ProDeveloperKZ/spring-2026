-- Version 1: core tables for projects and tasks.
-- Sequences use INCREMENT BY 50 to match Hibernate's allocationSize = 50 for batched inserts.
CREATE SEQUENCE projects_seq START WITH 100 INCREMENT BY 50;
CREATE SEQUENCE tasks_seq START WITH 100 INCREMENT BY 50;

CREATE TABLE projects (
    id          BIGINT       PRIMARY KEY,
    version     BIGINT       NOT NULL DEFAULT 0,
    code        VARCHAR(16)  NOT NULL UNIQUE,
    name        VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    created_at  TIMESTAMPTZ  NOT NULL
);

CREATE TABLE tasks (
    id          BIGINT       PRIMARY KEY,
    version     BIGINT       NOT NULL DEFAULT 0,
    project_id  BIGINT       NOT NULL REFERENCES projects (id),
    title       VARCHAR(120) NOT NULL,
    description VARCHAR(1000),
    priority    VARCHAR(20)  NOT NULL,
    status      VARCHAR(20)  NOT NULL,
    assignee    VARCHAR(80),
    start_at    TIMESTAMPTZ  NOT NULL,
    due_at      TIMESTAMPTZ  NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL,
    updated_at  TIMESTAMPTZ  NOT NULL,
    CHECK (due_at > start_at)
);

-- Labels belong strictly to the Task aggregate (LAZY @ElementCollection).
CREATE TABLE task_labels (
    task_id BIGINT      NOT NULL REFERENCES tasks (id) ON DELETE CASCADE,
    label   VARCHAR(32) NOT NULL,
    PRIMARY KEY (task_id, label)
);

CREATE INDEX idx_tasks_project_status ON tasks (project_id, status);
CREATE INDEX idx_tasks_due_at ON tasks (due_at);
