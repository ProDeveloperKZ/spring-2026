package kz.kbtu.tasktracker.task.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.EntityManagerFactory;
import kz.kbtu.tasktracker.task.app.IdempotencyPort;
import kz.kbtu.tasktracker.task.app.ProjectCatalog;
import kz.kbtu.tasktracker.task.app.TaskQueries;
import kz.kbtu.tasktracker.task.domain.ProjectId;
import kz.kbtu.tasktracker.task.domain.Task;
import kz.kbtu.tasktracker.task.domain.TaskId;
import kz.kbtu.tasktracker.task.domain.TaskPriority;
import kz.kbtu.tasktracker.task.domain.TaskRepository;
import kz.kbtu.tasktracker.task.domain.TaskStatus;
import kz.kbtu.tasktracker.task.domain.TaskWindow;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase.Replace;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Repository integration test against real PostgreSQL 16 via Testcontainers.
 * Flyway migrates V1..V3 automatically, verifying migrations, N+1 fixes, paging,
 * mapper round-trip, partial unique index, and @Version optimistic locking.
 */
@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
@Import({
        JpaTaskRepository.class,
        JpaTaskQueries.class,
        JpaIdempotencyAdapter.class,
        ProjectCatalogAdapter.class,
        TaskEntityMapperImpl.class
})
class TaskPersistenceTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    private static final ProjectId KBTU = new ProjectId(1);
    private static final Instant BASE = Instant.parse("2030-01-15T05:00:00Z");

    @Autowired TaskRepository tasks;
    @Autowired TaskQueries queries;
    @Autowired IdempotencyPort idempotency;
    @Autowired ProjectCatalog projectCatalog;
    @Autowired SpringDataTasks jpa;
    @Autowired TestEntityManager em;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManagerFactory emf;

    private Statistics stats;

    @BeforeEach
    void fiveTasksWithTwoLabelsEach() {
        stats = emf.unwrap(SessionFactory.class).getStatistics();
        for (int i = 0; i < 5; i++) {
            Instant start = BASE.plusSeconds(i * 3600L);
            Task task = Task.create(
                    KBTU,
                    "Persistence Task " + i,
                    "Seeded in test",
                    i % 2 == 0 ? TaskPriority.HIGH : TaskPriority.MEDIUM,
                    "rassul",
                    new TaskWindow(start, start.plusSeconds(7200)),
                    List.of("backend", "tag-" + i),
                    BASE);
            tasks.save(task);
        }
        em.flush();
        em.clear();
    }

    @Test
    void flywayAppliedAllVersionedMigrations() {
        var versions = jdbc.queryForList(
                "select version from flyway_schema_history where success order by installed_rank",
                String.class);
        assertThat(versions).containsExactly("1", "2", "3", "4");
    }

    @Test
    void naiveListingTriggersNPlusOneWhileEntityGraphAndProjectionAvoidIt() {
        stats.clear();
        var naive = queries.listNaive(KBTU.value());
        assertThat(naive).hasSize(5).allSatisfy(s -> assertThat(s.labelCount()).isEqualTo(2L));
        // 1 query for project code + 1 query for tasks + 5 queries for labels
        assertThat(stats.getPrepareStatementCount()).isEqualTo(1 + 1 + 5);

        em.clear();
        stats.clear();
        var graphed = queries.listWithEntityGraph(KBTU.value());
        assertThat(graphed).hasSize(5).allSatisfy(s -> assertThat(s.labelCount()).isEqualTo(2L));
        // 1 query for project code + 1 EntityGraph join query
        assertThat(stats.getPrepareStatementCount()).isEqualTo(2);

        em.clear();
        stats.clear();
        var projected = queries.listProjection(KBTU.value());
        assertThat(projected).hasSize(5).allSatisfy(s -> assertThat(s.labelCount()).isEqualTo(2L));
        // 1 single aggregated SQL query
        assertThat(stats.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void pagesAndSortsTasksByDueAt() {
        var page = queries.page(
                KBTU.value(),
                TaskStatus.TODO,
                TaskPriority.HIGH,
                PageRequest.of(0, 2, Sort.by("dueAt").descending()));

        assertThat(page.getTotalElements()).isEqualTo(3);
        assertThat(page.getContent()).hasSize(2);
        assertThat(page.getContent().get(0).dueAt()).isAfter(page.getContent().get(1).dueAt());
    }

    @Test
    void roundTripThroughMapperPreservesAggregateAndCatalogSnapshot() {
        var id = new TaskId(queries.listProjection(KBTU.value()).get(0).id());

        var loaded = tasks.findById(id).orElseThrow();
        var project = projectCatalog.find(KBTU).orElseThrow();

        assertThat(project.code()).isEqualTo("KBTU");
        assertThat(loaded.getTitle()).isEqualTo("Persistence Task 0");
        assertThat(loaded.getLabels()).containsExactlyInAnyOrder("backend", "tag-0");

        UUID key = UUID.randomUUID();
        idempotency.record(key, id, BASE);
        em.flush();
        em.clear();
        assertThat(idempotency.findTaskId(key)).contains(id);
    }

    @Test
    void databasePartialUniqueIndexRejectsDuplicateActiveTitle() {
        Task duplicate = Task.create(
                KBTU, "persistence task 0", null, TaskPriority.LOW, null,
                new TaskWindow(BASE, BASE.plusSeconds(3600)), List.of(), BASE);

        assertThatThrownBy(() -> jpa.saveAndFlush(new TaskEntityMapperImpl().toEntity(duplicate)))
                .isInstanceOfSatisfying(DataIntegrityViolationException.class, e ->
                        assertThat(e.getMostSpecificCause().getMessage()).contains("uq_tasks_active_title"));
    }

    @Test
    void staleCopyOfTaskIsRejectedByOptimisticLocking() {
        var id = new TaskId(queries.listProjection(KBTU.value()).get(0).id());
        var first = tasks.findById(id).orElseThrow();
        var stale = tasks.findById(id).orElseThrow();

        first.addLabel("fresh", BASE.plusSeconds(10));
        tasks.save(first);
        em.flush();

        stale.addLabel("stale", BASE.plusSeconds(20));
        assertThatThrownBy(() -> {
            tasks.save(stale);
            em.flush();
        }).isInstanceOf(OptimisticLockingFailureException.class);
    }
}
