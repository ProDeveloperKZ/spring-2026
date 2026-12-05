package kz.kbtu.tasktracker.config;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import kz.kbtu.tasktracker.project.CreateProjectRequest;
import kz.kbtu.tasktracker.project.ProjectResponse;
import kz.kbtu.tasktracker.project.ProjectService;
import kz.kbtu.tasktracker.task.CreateTaskRequest;
import kz.kbtu.tasktracker.task.TaskPriority;
import kz.kbtu.tasktracker.task.TaskService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

// loads sample projects and tasks on startup (dev profile only)
@Component
@Profile("dev")
public class DevDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

    private final ProjectService projects;
    private final TaskService tasks;
    private final Clock clock;

    public DevDataSeeder(ProjectService projects, TaskService tasks, Clock clock) {
        this.projects = projects;
        this.tasks = tasks;
        this.clock = clock;
    }

    @Override
    public void run(String... args) {
        if (!projects.list().isEmpty()) {
            return;
        }
        ProjectResponse kbtu = projects.create(new CreateProjectRequest(
                "KBTU", "KBTU Spring Course", "Tasks for INFT3132 Spring assignments"));
        ProjectResponse infra = projects.create(new CreateProjectRequest(
                "INFRA", "Platform Infrastructure", "Build, CI and container tasks"));

        Instant now = Instant.now(clock);
        tasks.create(new CreateTaskRequest(
                kbtu.id(),
                "Design REST API contract",
                "Define endpoints, DTOs, Bean Validation and ProblemDetail errors",
                TaskPriority.HIGH,
                "rassul",
                now,
                now.plus(3, ChronoUnit.DAYS)), null);

        tasks.create(new CreateTaskRequest(
                kbtu.id(),
                "Prepare IntelliJ HTTP collection",
                "Cover all CRUD endpoints plus error scenarios",
                TaskPriority.MEDIUM,
                "rassul",
                now,
                now.plus(5, ChronoUnit.DAYS)), null);

        tasks.create(new CreateTaskRequest(
                infra.id(),
                "Configure Maven profiles",
                "Verify dev and test profiles and executable jar build",
                TaskPriority.LOW,
                "aigerim",
                now,
                now.plus(7, ChronoUnit.DAYS)), null);

        log.info("Seeded {} dev projects and {} dev tasks", projects.list().size(), tasks.list(null, null, null).size());
    }
}

