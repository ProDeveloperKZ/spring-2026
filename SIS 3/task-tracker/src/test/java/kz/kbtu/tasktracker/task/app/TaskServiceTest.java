package kz.kbtu.tasktracker.task.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import kz.kbtu.tasktracker.common.NotFoundException;
import kz.kbtu.tasktracker.config.TaskTrackerProperties;
import kz.kbtu.tasktracker.events.TaskDomainEvent;
import kz.kbtu.tasktracker.notify.TaskNotification;
import kz.kbtu.tasktracker.notify.TaskNotifier;
import kz.kbtu.tasktracker.task.domain.DuplicateTaskTitleException;
import kz.kbtu.tasktracker.task.domain.ProjectId;
import kz.kbtu.tasktracker.task.domain.ProjectSnapshot;
import kz.kbtu.tasktracker.task.domain.ProjectTaskLimitExceededException;
import kz.kbtu.tasktracker.task.domain.Task;
import kz.kbtu.tasktracker.task.domain.TaskId;
import kz.kbtu.tasktracker.task.domain.TaskPriority;
import kz.kbtu.tasktracker.task.domain.TaskRepository;
import kz.kbtu.tasktracker.task.domain.TaskStatus;
import kz.kbtu.tasktracker.task.domain.TaskWindow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

/** Unit tests for TaskService with Mockito — no Spring context, no database. */
@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    private static final Instant NOW = Instant.parse("2027-01-10T09:00:00Z");
    private static final ProjectId PROJECT_ID = new ProjectId(1);
    private static final ProjectSnapshot KBTU = new ProjectSnapshot(PROJECT_ID, "KBTU", "Spring Course");

    @Mock TaskRepository tasks;
    @Mock ProjectCatalog projects;
    @Mock IdempotencyPort idempotency;
    @Mock TaskNotifier notifier;
    @Mock ApplicationEventPublisher eventPublisher;

    @Captor ArgumentCaptor<Task> savedTask;
    @Captor ArgumentCaptor<TaskNotification> publishedNotification;
    @Captor ArgumentCaptor<TaskDomainEvent> domainEvent;

    private TaskService service;

    @BeforeEach
    void setUp() {
        var props = new TaskTrackerProperties(
                "Test Workspace",
                5,
                Duration.ofHours(48),
                new TaskTrackerProperties.NotificationProperties(true, false, "http://localhost/hook"));
        service = new TaskService(tasks, projects, idempotency, notifier, eventPublisher, props, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void createsTaskWithDefaultDueWindowAndPublishesNotification() {
        given(projects.find(PROJECT_ID)).willReturn(Optional.of(KBTU));
        given(tasks.countByProjectId(PROJECT_ID)).willReturn(0L);
        given(tasks.existsActiveTitle(PROJECT_ID, "Write unit tests", null)).willReturn(false);
        given(tasks.save(any())).willAnswer(inv -> {
            Task t = inv.getArgument(0);
            return Task.restore(new TaskId(10), t.getProjectId(), t.getTitle(), t.getDescription(),
                    t.getPriority(), t.getStatus(), t.getAssignee(), t.getWindow(), t.getLabels(),
                    t.getCreatedAt(), t.getUpdatedAt(), 0);
        });

        var cmd = new CreateTaskCommand(PROJECT_ID, "  Write unit tests  ", "With Mockito",
                TaskPriority.HIGH, "rassul", null, null, List.of("sis-2"), null);

        TaskResult result = service.create(cmd);

        then(tasks).should().save(savedTask.capture());
        assertThat(savedTask.getValue().getTitle()).isEqualTo("Write unit tests");
        assertThat(savedTask.getValue().getWindow().dueAt()).isEqualTo(NOW.plus(Duration.ofHours(48)));
        assertThat(result.task().getId()).isEqualTo(new TaskId(10));
        assertThat(result.projectCode()).isEqualTo("KBTU");

        then(notifier).should().publish(publishedNotification.capture());
        assertThat(publishedNotification.getValue().event()).isEqualTo("CREATED");
        assertThat(publishedNotification.getValue().taskId()).isEqualTo(10L);

        then(eventPublisher).should().publishEvent(domainEvent.capture());
        assertThat(domainEvent.getValue().eventType()).isEqualTo("TaskCreated");
        assertThat(domainEvent.getValue().taskId()).isEqualTo(10L);
    }

    @Test
    void replaysExistingTaskWhenIdempotencyKeyAlreadyExists() {
        UUID key = UUID.randomUUID();
        Task existing = restoredTask(42, TaskStatus.TODO);
        given(idempotency.findTaskId(key)).willReturn(Optional.of(new TaskId(42)));
        given(tasks.findById(new TaskId(42))).willReturn(Optional.of(existing));
        given(projects.find(PROJECT_ID)).willReturn(Optional.of(KBTU));

        var cmd = new CreateTaskCommand(PROJECT_ID, "Retry", null, TaskPriority.MEDIUM, null, null, null, List.of(), key);

        TaskResult result = service.create(cmd);

        assertThat(result.task().getId()).isEqualTo(new TaskId(42));
        then(tasks).should(never()).save(any());
        then(notifier).should(never()).publish(any());
    }

    @Test
    void rejectsWhenProjectTaskLimitReached() {
        given(projects.find(PROJECT_ID)).willReturn(Optional.of(KBTU));
        given(tasks.countByProjectId(PROJECT_ID)).willReturn(5L);

        var cmd = new CreateTaskCommand(PROJECT_ID, "Overflow", null, TaskPriority.LOW, null, null, null, List.of(), null);

        assertThatThrownBy(() -> service.create(cmd))
                .isInstanceOf(ProjectTaskLimitExceededException.class);
        then(tasks).should(never()).save(any());
    }

    @Test
    void rejectsDuplicateActiveTaskTitle() {
        given(projects.find(PROJECT_ID)).willReturn(Optional.of(KBTU));
        given(tasks.countByProjectId(PROJECT_ID)).willReturn(1L);
        given(tasks.existsActiveTitle(PROJECT_ID, "Duplicate", null)).willReturn(true);

        var cmd = new CreateTaskCommand(PROJECT_ID, "Duplicate", null, TaskPriority.LOW, null, null, null, List.of(), null);

        assertThatThrownBy(() -> service.create(cmd))
                .isInstanceOf(DuplicateTaskTitleException.class);
        then(tasks).should(never()).save(any());
    }

    @Test
    void changesStatusAndNotifiesOnlyWhenStatusActuallyChanges() {
        Task existing = restoredTask(7, TaskStatus.TODO);
        given(tasks.findById(new TaskId(7))).willReturn(Optional.of(existing));
        given(projects.find(PROJECT_ID)).willReturn(Optional.of(KBTU));
        given(tasks.save(any())).willAnswer(inv -> inv.getArgument(0));

        TaskResult moved = service.changeStatus(new TaskId(7), TaskStatus.IN_PROGRESS);

        assertThat(moved.task().getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
        then(tasks).should().save(any());
        then(notifier).should().publish(any());
    }

    @Test
    void deletesExistingTaskOrThrowsNotFound() {
        TaskId id = new TaskId(99);
        given(tasks.findById(id)).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(id)).isInstanceOf(NotFoundException.class);
        then(tasks).should(never()).deleteById(any());

        given(tasks.findById(id)).willReturn(Optional.of(restoredTask(99, TaskStatus.TODO)));
        service.delete(id);
        then(tasks).should().deleteById(eq(id));
    }

    private static Task restoredTask(long id, TaskStatus status) {
        return Task.restore(
                new TaskId(id), PROJECT_ID, "Sample task", "Desc",
                TaskPriority.MEDIUM, status, "rassul",
                new TaskWindow(NOW, NOW.plusSeconds(3600)), Set.of("sis-2"),
                NOW, NOW, 0);
    }
}
