-- Dev-only repeatable seed migration (loaded only when spring.profiles.active=dev).
-- High IDs (100001+) stay clear of tasks_seq (starts at 100).
INSERT INTO tasks (id, version, project_id, title, description, priority, status, assignee, start_at, due_at, created_at, updated_at)
VALUES
    (100001, 0, 1, 'Design REST API contract', 'Define endpoints, DTOs, Bean Validation and ProblemDetail errors',
     'HIGH', 'IN_PROGRESS', 'rassul', '2027-01-10T05:00:00Z', '2027-01-13T05:00:00Z', '2027-01-10T05:00:00Z', '2027-01-10T05:00:00Z'),
    (100002, 0, 1, 'Add Flyway migrations and Testcontainers', 'Version schema with Flyway and verify on PostgreSQL 16',
     'CRITICAL', 'TODO', 'rassul', '2027-01-11T05:00:00Z', '2027-01-15T05:00:00Z', '2027-01-11T05:00:00Z', '2027-01-11T05:00:00Z'),
    (100003, 0, 2, 'Configure Maven profiles and JaCoCo', 'Verify dev/test profiles and test coverage report',
     'MEDIUM', 'TODO', 'aigerim', '2027-01-12T05:00:00Z', '2027-01-18T05:00:00Z', '2027-01-12T05:00:00Z', '2027-01-12T05:00:00Z')
ON CONFLICT (id) DO NOTHING;

INSERT INTO task_labels (task_id, label) VALUES
    (100001, 'api'),
    (100001, 'sis-1'),
    (100002, 'persistence'),
    (100002, 'sis-2'),
    (100003, 'build')
ON CONFLICT DO NOTHING;
