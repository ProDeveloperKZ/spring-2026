# INFT3132 · Backend Framework. Spring (2026)

Course project **Task Tracker** organized sequentially by SIS milestones (Spring Boot 3.3.5 · Java 21 · Maven).

## Milestones

| Stage | Folder | Topics Covered |
|---|---|---|
| **SIS 1** | [`SIS 1/task-tracker`](SIS%201/task-tracker) | Maven build & `dev`/`test` profiles, `@ConfigurationProperties`, constructor injection & `@ConditionalOnProperty` bean, CRUD REST API (`/api/v1/projects`, `/api/v1/tasks`), DTO records, Bean Validation + `@ValidTaskWindow`, RFC 9457 `ProblemDetail` (`@RestControllerAdvice`), IntelliJ HTTP Client collection (`http/api.http`). |
| **SIS 2** | [`SIS 2/task-tracker`](SIS%202/task-tracker) | PostgreSQL 16 + Spring Data JPA + Flyway (`V1`–`V3` + dev seed), `ddl-auto: validate`, `open-in-view: false`, pagination & N+1 prevention, hexagonal `task/` (`domain`/`app`/`infra`/`web`) + layered `project/`, MapStruct mappers, JUnit 5 + Mockito + `@WebMvcTest` MockMvc + `@DataJpaTest` Testcontainers + JaCoCo. |
| **SIS 3** | [`SIS 3/task-tracker`](SIS%203/task-tracker) | Spring AOP timing aspect (`@Around`) + bounded Caffeine `@Cacheable`/`@CacheEvict`, OpenAPI / Swagger UI (`springdoc`, disabled in `prod`), resilient outbound `RestClient` with timeouts, `@Retry`, `@CircuitBreaker` and fallback (Resilience4j), Spring `@TransactionalEventListener(AFTER_COMMIT)` + Apache Kafka (KRaft) producer, idempotent consumer (`processed_events` + `task_audit_log`), and Dead-Letter Topic (`tasks.events.DLT`). |

Each folder is a self-contained Maven project that can be opened directly in IntelliJ IDEA (JDK 21) and verified with `./mvnw clean verify`.
