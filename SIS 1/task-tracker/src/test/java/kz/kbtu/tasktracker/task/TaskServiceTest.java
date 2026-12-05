package kz.kbtu.tasktracker.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import kz.kbtu.tasktracker.common.ConflictException;
import kz.kbtu.tasktracker.common.NotFoundException;
import kz.kbtu.tasktracker.config.TaskTrackerProperties;
import kz.kbtu.tasktracker.notify.TaskNotification;
import kz.kbtu.tasktracker.notify.TaskNotificationSender;
import kz.kbtu.tasktracker.notify.TaskNotifier;
import kz.kbtu.tasktracker.project.InMemoryProjectRepository;
import kz.kbtu.tasktracker.project.Project;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TaskServiceTest {

    private static final Instant NOW = Instant.parse("2027-01-10T09:00:00Z");

    private InMemoryTaskRepository tasks;
    private InMemoryProjectRepository projects;
    private List<TaskNotification> sentNotifications;
    private TaskService service;
    private Project kbtu;

    @BeforeEach
    void setUp() {
        tasks = new InMemoryTaskRepository();
        projects = new InMemoryProjectRepository();
        sentNotifications = new ArrayList<>();

        TaskNotificationSender fakeSender = new TaskNotificationSender() {
            @Override
            public String channel() {
                return "fake";
            }

            @Override
            public void send(TaskNotification notification) {
                sentNotifications.add(notification);
            }
        };

        var props = new TaskTrackerProperties(
                "Unit Test Workspace",
                2,
                Duration.ofHours(48),
                new TaskTrackerProperties.NotificationProperties(true, false, "http://localhost/hook"));
        var clock = Clock.fixed(NOW, ZoneOffset.UTC);

        service = new TaskService(
                tasks, projects, new InMemoryIdempotencyStore(),
                new TaskNotifier(List.of(fakeSender)), props, clock);

        kbtu = projects.save(new Project(null, "KBTU", "Spring Course", "Assignments", NOW));
    }

    @Test
    void createsTaskWithDefaultDueWindowAndNotifiesChannels() {
        var req = new CreateTaskRequest(kbtu.id(), "Finish SIS 1", "REST API", TaskPriority.HIGH, "rassul", null, null);

        TaskResponse created = service.create(req, null);

        assertThat(created.id()).isPositive();
        assertThat(created.projectCode()).isEqualTo("KBTU");
        assertThat(created.status()).isEqualTo(TaskStatus.TODO);
        assertThat(created.startAt()).isEqualTo(NOW);
        assertThat(created.dueAt()).isEqualTo(NOW.plus(Duration.ofHours(48)));
        assertThat(sentNotifications).hasSize(1);
        assertThat(sentNotifications.get(0).event()).isEqualTo("CREATED");
    }

    @Test
    void idempotencyKeyReturnsSameTaskWithoutCreatingDuplicate() {
        UUID key = UUID.randomUUID();
        var req = new CreateTaskRequest(kbtu.id(), "Idempotent task", null, TaskPriority.MEDIUM, null, null, null);

        TaskResponse first = service.create(req, key);
        TaskResponse retry = service.create(req, key);

        assertThat(retry.id()).isEqualTo(first.id());
        assertThat(tasks.findAll()).hasSize(1);
    }

    @Test
    void rejectsDuplicateActiveTaskTitleInSameProject() {
        var req = new CreateTaskRequest(kbtu.id(), "Build API", null, TaskPriority.HIGH, null, null, null);
        service.create(req, null);

        assertThatThrownBy(() -> service.create(req, null))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void rejectsWhenProjectTaskLimitIsReached() {
        service.create(new CreateTaskRequest(kbtu.id(), "Task One", null, TaskPriority.LOW, null, null, null), null);
        service.create(new CreateTaskRequest(kbtu.id(), "Task Two", null, TaskPriority.LOW, null, null, null), null);

        assertThatThrownBy(() -> service.create(
                new CreateTaskRequest(kbtu.id(), "Task Three", null, TaskPriority.LOW, null, null, null), null))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("limit");
    }

    @Test
    void enforcesTaskStatusTransitions() {
        TaskResponse task = service.create(
                new CreateTaskRequest(kbtu.id(), "Lifecycle task", null, TaskPriority.HIGH, null, null, null), null);

        assertThatThrownBy(() -> service.changeStatus(task.id(), TaskStatus.DONE))
                .isInstanceOf(ConflictException.class);

        TaskResponse inProgress = service.changeStatus(task.id(), TaskStatus.IN_PROGRESS);
        assertThat(inProgress.status()).isEqualTo(TaskStatus.IN_PROGRESS);

        TaskResponse done = service.changeStatus(task.id(), TaskStatus.DONE);
        assertThat(done.status()).isEqualTo(TaskStatus.DONE);

        assertThatThrownBy(() -> service.changeStatus(task.id(), TaskStatus.IN_PROGRESS))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void throwsNotFoundForMissingProjectOrTask() {
        assertThatThrownBy(() -> service.create(
                new CreateTaskRequest(999L, "Orphan task", null, TaskPriority.LOW, null, null, null), null))
                .isInstanceOf(NotFoundException.class);

        assertThatThrownBy(() -> service.get(999L))
                .isInstanceOf(NotFoundException.class);
    }
}

