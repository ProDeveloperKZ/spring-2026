-- Version 2: baseline reference projects present in every environment.
INSERT INTO projects (id, version, code, name, description, created_at) VALUES
    (1, 0, 'KBTU',  'KBTU Spring Course',      'Tasks for INFT3132 Spring assignments', '2026-09-01T04:00:00Z'),
    (2, 0, 'INFRA', 'Platform Infrastructure', 'Build, CI and container tasks',         '2026-09-01T04:00:00Z')
ON CONFLICT (code) DO NOTHING;
