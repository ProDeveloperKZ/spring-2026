# Task Tracker - INFT3132 Course Project (SIS 2)

Spring Boot 3.3.5 · Java 21 · PostgreSQL 16 · Flyway 10 · MapStruct 1.6 · JUnit 5 / Mockito / MockMvc / Testcontainers · JaCoCo.

## Architecture (Package by Feature + Layers)

```text
kz.kbtu.tasktracker
├── task                 ← rich business rules: hexagonal layers
│   ├── domain           Task (aggregate root), TaskWindow, TaskId, ProjectId, TaskRepository (port) - no Spring/JPA
│   ├── app              TaskService (@Transactional), commands, TaskQueries, ProjectCatalog & IdempotencyPort
│   ├── infra            TaskEntity, SpringDataTasks, JpaTaskRepository, JpaTaskQueries, TaskEntityMapper (MapStruct)
│   └── web              TaskController, DTO records, @ValidTaskWindow, TaskApiMapper (MapStruct)
├── project              ← simple CRUD context: layered (ProjectController, ProjectService, ProjectRepository, ProjectApiMapper)
├── notify               TaskNotifier, LogTaskNotificationSender (@Primary), WebhookTaskNotificationSender (@ConditionalOnProperty)
├── config               TaskTrackerProperties (@ConfigurationProperties), StartupConfigLogger
└── common               ClockConfig, AppInfoController, ApiErrorHandler (RFC 9457 ProblemDetail)
```

## Database & Flyway Migrations

* `db/migration/V1__create_core_tables.sql` - `projects`, `tasks`, `task_labels`, pooled sequences (`INCREMENT BY 50`).
* `db/migration/V2__seed_projects.sql` - baseline reference projects (`KBTU`, `INFRA`).
* `db/migration/V3__task_integrity_and_idempotency.sql` - PostgreSQL partial unique index `uq_tasks_active_title` + `idempotency_keys`.
* `db/seed/R__demo_tasks.sql` - repeatable dev-only demo tasks (loaded only when `spring.profiles.active=dev`).
* `spring.jpa.hibernate.ddl-auto: validate` and `spring.jpa.open-in-view: false`.

## Run Locally

```bash
# 1. Start local PostgreSQL 16
docker compose up -d

# 2. Run the app in dev profile (runs Flyway V1..V3 + dev seed)
./mvnw spring-boot:run

# Toggle the conditional webhook bean OFF
./mvnw spring-boot:run -Dspring-boot.run.arguments="--tasktracker.notifications.webhook-enabled=false"
```

## Test Suite & Coverage Report

```bash
# Runs domain unit tests, Mockito service tests, @WebMvcTest MockMvc slices,
# @DataJpaTest + Testcontainers PostgreSQL 16 integration tests, and builds JaCoCo report
./mvnw verify
```

Open `target/site/jacoco/index.html` after `./mvnw verify` to inspect test coverage.

| Test class | Layer | Needs Docker? |
|---|---|---|
| `TaskWindowTest`, `TaskTest` | Domain invariants (plain JUnit 5) | No |
| `TaskServiceTest`, `ProjectServiceTest` | Service unit tests (Mockito, no Spring) | No |
| `TaskControllerTest`, `ProjectControllerTest` | Web slices (`@WebMvcTest` + `MockMvc` + error contract) | No |
| `TaskPersistenceTest` | Repository IT on real PostgreSQL 16 (`@DataJpaTest` + Testcontainers + Flyway + N+1 + `@Version`) | Yes (auto-skipped if absent) |
| `TaskTrackerApplicationTests` | Full Spring context + Flyway + `@ConfigurationProperties` | Yes (auto-skipped if absent) |
