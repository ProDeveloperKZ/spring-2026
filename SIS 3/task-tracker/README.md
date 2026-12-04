# Task Tracker — INFT3132 Course Project (SIS 3)

Spring Boot 3.3.5 · Java 21 · PostgreSQL 16 · Flyway 10 · MapStruct 1.6 · Spring AOP & Caffeine · Springdoc OpenAPI / Swagger UI · `RestClient` + Resilience4j · Apache Kafka (KRaft) with Idempotent Consumer & Dead-Letter Topic · JUnit 5 / Mockito / MockMvc / Testcontainers / EmbeddedKafka · JaCoCo.

## Architecture Overview

```text
kz.kbtu.tasktracker
├── task/         Hexagonal core (domain, app, infra, web) + MapStruct mappers
├── project/      Layered CRUD catalog + Caffeine @Cacheable / @CacheEvict
├── aop/          Pointcuts + ExecutionTimeAspect (@Around service-layer timing)
├── directory/    Resilient outbound RestClient (timeouts, @Retry, @CircuitBreaker, fallback)
├── events/       TaskDomainEvent, @TransactionalEventListener(AFTER_COMMIT), Kafka producer,
│                 idempotent TaskAuditListener (processed_events + task_audit_log), DLT error handler
├── notify/       TaskNotifier + conditional WebhookTaskNotificationSender
├── config/       TaskTrackerProperties, CacheConfig, OpenApiConfig, StartupConfigLogger
└── common/       ClockConfig, AppInfoController, ApiErrorHandler (RFC 9457 ProblemDetail)
```

## Starting PostgreSQL and Kafka Locally

`docker-compose.yml` starts PostgreSQL 16 (`localhost:5432`) and single-node Apache Kafka 3.8 in KRaft mode (`localhost:29092`, no ZooKeeper required):

```bash
# 1. Start PostgreSQL + Kafka
docker compose up -d

# 2. Verify both containers are healthy
docker compose ps

# 3. Run the application (dev profile: Flyway V1..V4 + dev seed, Kafka listener active)
./mvnw spring-boot:run
```

## Live Demo Checklist (SIS 3)

1. **Swagger UI / OpenAPI**
   * Open `http://localhost:8080/swagger-ui.html` (raw spec: `http://localhost:8080/v3/api-docs/v1`).
   * In production (`--spring.profiles.active=prod`), `application-prod.yml` disables both Swagger UI and `/v3/api-docs`.
2. **AOP Timing Aspect + Bounded Caffeine Cache**
   * Call `GET /api/v1/projects` twice: first call executes SQL (visible in `org.hibernate.SQL` logs), second call serves from Caffeine (`maximumSize=500,expireAfterWrite=10m`) with zero SQL.
   * Every service call logs execution time via `ExecutionTimeAspect` (`timing` logger).
3. **Resilient Outbound `RestClient` (Timeouts, Retry, Circuit Breaker, Fallback)**
   * With no external directory server running on `localhost:9090`, call `GET /api/v1/assignees/rassul`.
   * The client retries transient failures with exponential backoff within configured connect (`1s`) / read (`2s`) timeouts, opens the circuit breaker after repeated faults, and returns a degraded `200 OK` profile with `"source": "FALLBACK"`.
4. **Kafka Domain Events + Idempotent Consumer**
   * Watch `tasks.events` (including partition keys):
     ```bash
     docker compose exec kafka /opt/kafka/bin/kafka-console-consumer.sh \
       --bootstrap-server localhost:9092 \
       --topic tasks.events \
       --from-beginning \
       --property print.key=true --property key.separator=" => "
     ```
   * Create or transition a task (`POST /api/v1/tasks`, `PATCH /api/v1/tasks/{id}/status`), then call `GET /api/v1/audit-events`.
   * Each event uses `key = taskId` and is deduplicated atomically via `processed_events (event_id PRIMARY KEY)` in the same DB transaction as `task_audit_log`.
5. **Poison Message → Dead-Letter Topic (`tasks.events.DLT`)**
   * Watch the DLT topic:
     ```bash
     docker compose exec kafka /opt/kafka/bin/kafka-console-consumer.sh \
       --bootstrap-server localhost:9092 \
       --topic tasks.events.DLT \
       --from-beginning \
       --property print.key=true --property print.headers=true
     ```
   * Trigger a poison message: `POST http://localhost:8080/api/v1/events/poison` (or run the request in `http/api.http`).
   * `TaskAuditListener` rejects it with `InvalidTaskEventException` (marked non-retryable), and `DefaultErrorHandler` + `DeadLetterPublishingRecoverer` park it in `tasks.events.DLT` with exception headers.

## Tests & Coverage

```bash
./mvnw clean verify
```

* Unit tests: `TaskWindowTest`, `TaskTest`, `TaskServiceTest`, `ProjectServiceTest`
* Web slices (`@WebMvcTest` + `MockMvc`): `TaskControllerTest`, `ProjectControllerTest`
* Outbound HTTP client slice (`@RestClientTest` + `MockRestServiceServer`): `AssigneeDirectoryClientTest`
* Resilience4j timeout/retry/circuit-breaker/fallback test: `AssigneeDirectoryResilienceTest`
* Repository IT on real PostgreSQL 16 (Testcontainers + Flyway `V1..V4` + N+1 + `@Version`): `TaskPersistenceTest`
* End-to-end Kafka + idempotency + DLT test (`@EmbeddedKafka` + PostgreSQL 16): `TaskKafkaIntegrationTest`
* OpenAPI + AOP + Caffeine cache + profile test: `TaskTrackerApplicationTests`
* JaCoCo report: `target/site/jacoco/index.html`
