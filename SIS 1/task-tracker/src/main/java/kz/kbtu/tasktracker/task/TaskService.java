package kz.kbtu.tasktracker.task;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import kz.kbtu.tasktracker.common.ConflictException;
import kz.kbtu.tasktracker.common.NotFoundException;
import kz.kbtu.tasktracker.config.TaskTrackerProperties;
import kz.kbtu.tasktracker.notify.TaskNotification;
import kz.kbtu.tasktracker.notify.TaskNotifier;
import kz.kbtu.tasktracker.project.Project;
import kz.kbtu.tasktracker.project.ProjectRepository;
import org.springframework.stereotype.Service;

// business rules for tasks
@Service
public class TaskService {

    private final TaskRepository tasks;
    private final ProjectRepository projects;
    private final IdempotencyStore idempotency;
    private final TaskNotifier notifier;
    private final TaskTrackerProperties properties;
    private final Clock clock;

    // dependencies injected via constructor into final fields
    public TaskService(TaskRepository tasks,
                       ProjectRepository projects,
                       IdempotencyStore idempotency,
                       TaskNotifier notifier,
                       TaskTrackerProperties properties,
                       Clock clock) {
        this.tasks = tasks;
        this.projects = projects;
        this.idempotency = idempotency;
        this.notifier = notifier;
        this.properties = properties;
        this.clock = clock;
    }

    public List<TaskResponse> list(Long projectId, TaskStatus status, TaskPriority priority) {
        Map<Long, String> projectCodes = projects.findAll().stream()
                .collect(Collectors.toMap(Project::id, Project::code));

        return tasks.findAll().stream()
                .filter(t -> projectId == null || t.getProjectId() == projectId)
                .filter(t -> status == null || t.getStatus() == status)
                .filter(t -> priority == null || t.getPriority() == priority)
                .map(t -> TaskResponse.from(t, projectCodes.getOrDefault(t.getProjectId(), "UNKNOWN")))
                .toList();
    }

    public TaskResponse get(long id) {
        Task task = tasks.findById(id)
                .orElseThrow(() -> new NotFoundException("Task", id));
        return toResponse(task);
    }

    public TaskResponse create(CreateTaskRequest req, UUID idempotencyKey) {
        // same Idempotency-Key returns existing task, no duplicate
        if (idempotencyKey != null) {
            return idempotency.computeIfAbsent(idempotencyKey, () -> createTask(req));
        }
        return createTask(req);
    }

    private TaskResponse createTask(CreateTaskRequest req) {
        Project project = projects.findById(req.projectId())
                .orElseThrow(() -> new NotFoundException("Project", req.projectId()));

        // enforce max tasks limit from config (409)
        if (tasks.countByProjectId(project.id()) >= properties.maxTasksPerProject()) {
            throw new ConflictException("Project " + project.code()
                    + " reached the limit of " + properties.maxTasksPerProject() + " tasks");
        }

        String normalizedTitle = req.title().trim();
        if (tasks.existsActiveByProjectIdAndTitleIgnoreCase(project.id(), normalizedTitle, null)) {
            throw new ConflictException("Active task '" + normalizedTitle
                    + "' already exists in project " + project.code());
        }

        Instant now = Instant.now(clock);
        Instant startAt = req.startAt() != null ? req.startAt() : now;
        Instant dueAt = req.dueAt() != null ? req.dueAt() : startAt.plus(properties.defaultDueWindow());

        Task saved = tasks.save(Task.create(
                project.id(),
                normalizedTitle,
                req.description(),
                req.priority(),
                normalizeOptional(req.assignee()),
                startAt,
                dueAt,
                now));

        notifier.publish(new TaskNotification(
                saved.getId(), project.code(), saved.getTitle(), "CREATED", now));

        return TaskResponse.from(saved, project.code());
    }

    public TaskResponse update(long id, UpdateTaskRequest req) {
        Task existing = tasks.findById(id)
                .orElseThrow(() -> new NotFoundException("Task", id));
        Project project = projects.findById(existing.getProjectId())
                .orElseThrow(() -> new NotFoundException("Project", existing.getProjectId()));

        String normalizedTitle = req.title().trim();
        if (tasks.existsActiveByProjectIdAndTitleIgnoreCase(project.id(), normalizedTitle, id)) {
            throw new ConflictException("Active task '" + normalizedTitle
                    + "' already exists in project " + project.code());
        }

        Instant now = Instant.now(clock);
        Task updated = tasks.save(existing.updateDetails(
                normalizedTitle,
                req.description(),
                req.priority(),
                normalizeOptional(req.assignee()),
                req.startAt(),
                req.dueAt(),
                now));

        notifier.publish(new TaskNotification(
                updated.getId(), project.code(), updated.getTitle(), "UPDATED", now));

        return TaskResponse.from(updated, project.code());
    }

    public TaskResponse changeStatus(long id, TaskStatus newStatus) {
        Task existing = tasks.findById(id)
                .orElseThrow(() -> new NotFoundException("Task", id));
        Project project = projects.findById(existing.getProjectId())
                .orElseThrow(() -> new NotFoundException("Project", existing.getProjectId()));

        Instant now = Instant.now(clock);
        // throws 409 if status move is not allowed
        Task transitioned = existing.transitionTo(newStatus, now);
        if (transitioned != existing) {
            transitioned = tasks.save(transitioned);
            notifier.publish(new TaskNotification(
                    transitioned.getId(), project.code(), transitioned.getTitle(),
                    "STATUS_" + newStatus.name(), now));
        }

        return TaskResponse.from(transitioned, project.code());
    }

    public void delete(long id) {
        tasks.findById(id)
                .orElseThrow(() -> new NotFoundException("Task", id));
        tasks.deleteById(id);
    }

    private TaskResponse toResponse(Task task) {
        String code = projects.findById(task.getProjectId())
                .map(Project::code)
                .orElse("UNKNOWN");
        return TaskResponse.from(task, code);
    }

    private static String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}

