package kz.kbtu.tasktracker.task.app;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

import kz.kbtu.tasktracker.common.NotFoundException;
import kz.kbtu.tasktracker.config.TaskTrackerProperties;
import kz.kbtu.tasktracker.events.TaskDomainEvent;
import kz.kbtu.tasktracker.notify.TaskNotification;
import kz.kbtu.tasktracker.notify.TaskNotifier;
import kz.kbtu.tasktracker.task.domain.DuplicateTaskTitleException;
import kz.kbtu.tasktracker.task.domain.ProjectSnapshot;
import kz.kbtu.tasktracker.task.domain.ProjectTaskLimitExceededException;
import kz.kbtu.tasktracker.task.domain.Task;
import kz.kbtu.tasktracker.task.domain.TaskId;
import kz.kbtu.tasktracker.task.domain.TaskRepository;
import kz.kbtu.tasktracker.task.domain.TaskStatus;
import kz.kbtu.tasktracker.task.domain.TaskWindow;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class TaskService {

    private final TaskRepository tasks;
    private final ProjectCatalog projects;
    private final IdempotencyPort idempotency;
    private final TaskNotifier notifier;
    private final ApplicationEventPublisher events;
    private final TaskTrackerProperties properties;
    private final Clock clock;

    public TaskService(TaskRepository tasks,
                       ProjectCatalog projects,
                       IdempotencyPort idempotency,
                       TaskNotifier notifier,
                       ApplicationEventPublisher events,
                       TaskTrackerProperties properties,
                       Clock clock) {
        this.tasks = tasks;
        this.projects = projects;
        this.idempotency = idempotency;
        this.notifier = notifier;
        this.events = events;
        this.properties = properties;
        this.clock = clock;
    }

    public TaskResult get(TaskId id) {
        Task task = tasks.findById(id)
                .orElseThrow(() -> new NotFoundException("Task", id.value()));
        return new TaskResult(task, resolveProjectCode(task));
    }

    @Transactional
    public TaskResult create(CreateTaskCommand cmd) {
        if (cmd.idempotencyKey() != null) {
            Optional<TaskId> existingId = idempotency.findTaskId(cmd.idempotencyKey());
            if (existingId.isPresent()) {
                return get(existingId.get());
            }
        }

        ProjectSnapshot project = projects.find(cmd.projectId())
                .orElseThrow(() -> new NotFoundException("Project", cmd.projectId().value()));

        if (tasks.countByProjectId(project.id()) >= properties.maxTasksPerProject()) {
            throw new ProjectTaskLimitExceededException(project.code(), properties.maxTasksPerProject());
        }

        String normalizedTitle = cmd.title().trim();
        if (tasks.existsActiveTitle(project.id(), normalizedTitle, null)) {
            throw new DuplicateTaskTitleException(normalizedTitle, project.code());
        }

        Instant now = Instant.now(clock);
        Instant startAt = cmd.startAt() != null ? cmd.startAt() : now;
        Instant dueAt = cmd.dueAt() != null ? cmd.dueAt() : startAt.plus(properties.defaultDueWindow());
        TaskWindow window = new TaskWindow(startAt, dueAt);

        Task saved = tasks.save(Task.create(
                project.id(),
                normalizedTitle,
                cmd.description(),
                cmd.priority(),
                cmd.assignee(),
                window,
                cmd.labels(),
                now));

        if (cmd.idempotencyKey() != null) {
            idempotency.record(cmd.idempotencyKey(), saved.getId(), now);
        }

        notifier.publish(new TaskNotification(
                saved.getId().value(), project.code(), saved.getTitle(), "CREATED", now));
        events.publishEvent(TaskDomainEvent.of(
                saved.getId().value(), project.code(), saved.getTitle(), "TaskCreated", now));

        return new TaskResult(saved, project.code());
    }

    @Transactional
    public TaskResult update(TaskId id, UpdateTaskCommand cmd) {
        Task existing = tasks.findById(id)
                .orElseThrow(() -> new NotFoundException("Task", id.value()));
        ProjectSnapshot project = projects.find(existing.getProjectId())
                .orElseThrow(() -> new NotFoundException("Project", existing.getProjectId().value()));

        String normalizedTitle = cmd.title().trim();
        if (tasks.existsActiveTitle(project.id(), normalizedTitle, id)) {
            throw new DuplicateTaskTitleException(normalizedTitle, project.code());
        }

        Instant now = Instant.now(clock);
        existing.updateDetails(
                normalizedTitle,
                cmd.description(),
                cmd.priority(),
                cmd.assignee(),
                cmd.window(),
                cmd.labels(),
                now);
        Task saved = tasks.save(existing);

        notifier.publish(new TaskNotification(
                saved.getId().value(), project.code(), saved.getTitle(), "UPDATED", now));
        events.publishEvent(TaskDomainEvent.of(
                saved.getId().value(), project.code(), saved.getTitle(), "TaskUpdated", now));

        return new TaskResult(saved, project.code());
    }

    @Transactional
    public TaskResult changeStatus(TaskId id, TaskStatus target) {
        Task existing = tasks.findById(id)
                .orElseThrow(() -> new NotFoundException("Task", id.value()));
        ProjectSnapshot project = projects.find(existing.getProjectId())
                .orElseThrow(() -> new NotFoundException("Project", existing.getProjectId().value()));

        Instant now = Instant.now(clock);
        boolean changed = existing.transitionTo(target, now);
        Task saved = changed ? tasks.save(existing) : existing;
        if (changed) {
            notifier.publish(new TaskNotification(
                    saved.getId().value(), project.code(), saved.getTitle(),
                    "STATUS_" + target.name(), now));
            events.publishEvent(TaskDomainEvent.of(
                    saved.getId().value(), project.code(), saved.getTitle(),
                    "TaskStatusChanged:" + target.name(), now));
        }

        return new TaskResult(saved, project.code());
    }

    @Transactional
    public TaskResult addLabel(TaskId id, String label) {
        Task existing = tasks.findById(id)
                .orElseThrow(() -> new NotFoundException("Task", id.value()));
        ProjectSnapshot project = projects.find(existing.getProjectId())
                .orElseThrow(() -> new NotFoundException("Project", existing.getProjectId().value()));

        existing.addLabel(label, Instant.now(clock));
        Task saved = tasks.save(existing);
        return new TaskResult(saved, project.code());
    }

    @Transactional
    public void delete(TaskId id) {
        tasks.findById(id)
                .orElseThrow(() -> new NotFoundException("Task", id.value()));
        tasks.deleteById(id);
    }

    private String resolveProjectCode(Task task) {
        return projects.find(task.getProjectId())
                .map(ProjectSnapshot::code)
                .orElse("UNKNOWN");
    }
}

