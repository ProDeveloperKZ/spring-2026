# Task Tracker — INFT3132 Course Project (SIS 1)

Spring Boot 3.3.5 · Java 21 · Maven · REST API with DTOs, Bean Validation, RFC 9457 `ProblemDetail` errors, profiles, `@ConfigurationProperties`, and conditional beans.

## Project Structure

```text
kz.kbtu.tasktracker
├── TaskTrackerApplication.java
├── common/      Clock bean, AppInfoController (/api/v1/info), ApiErrorHandler, exceptions
├── config/      TaskTrackerProperties (@ConfigurationProperties), StartupConfigLogger, DevDataSeeder
├── notify/      TaskNotifier, LogTaskNotificationSender (@Primary), WebhookTaskNotificationSender (@ConditionalOnProperty)
├── project/     Project CRUD (/api/v1/projects), ProjectService, InMemoryProjectRepository
└── task/        Task CRUD & lifecycle (/api/v1/tasks), @ValidTaskWindow, IdempotencyStore, InMemoryTaskRepository
```

## Build and Run

```bash
# Run tests
./mvnw test

# Build executable jar
./mvnw clean package

# Run with the default dev profile (seeds sample projects & tasks, enables webhook channel)
java -jar target/task-tracker-0.0.1-SNAPSHOT.jar

# Run with the test profile (webhook channel disabled, maxTasksPerProject=10)
java -jar target/task-tracker-0.0.1-SNAPSHOT.jar --spring.profiles.active=test
```

## Toggling the Conditional Bean (`WebhookTaskNotificationSender`)

`WebhookTaskNotificationSender` is registered with `@ConditionalOnProperty(prefix = "tasktracker.notifications", name = "webhook-enabled", havingValue = "true")`:

* In `dev` profile (`application-dev.yml`), `tasktracker.notifications.webhook-enabled` is `true` → `GET /api/v1/info` shows `"activeNotificationChannels": ["log", "webhook"]`.
* In `test` profile (`application-test.yml`) or with `--tasktracker.notifications.webhook-enabled=false` → the bean is skipped and `GET /api/v1/info` shows `"activeNotificationChannels": ["log"]`.

```bash
# Start with conditional webhook bean turned OFF in dev profile
./mvnw spring-boot:run -Dspring-boot.run.arguments="--tasktracker.notifications.webhook-enabled=false"
```

## HTTP-Client Collection

Open `http/api.http` in IntelliJ IDEA and run requests in order. It covers:

* `GET /api/v1/info` (bound `@ConfigurationProperties` and active channels)
* Full CRUD for `/api/v1/projects` and `/api/v1/tasks` (including `Location` reuse and `Idempotency-Key`)
* Status transitions via `PATCH /api/v1/tasks/{id}/status`
* Error responses in unified `application/problem+json` format (`400`, `404`, `409`, `406`)
