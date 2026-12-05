package kz.kbtu.tasktracker.task;

import java.time.Instant;
import java.util.Objects;

import kz.kbtu.tasktracker.common.ConflictException;

public final class Task {

    private final Long id;
    private final long projectId;
    private final String title;
    private final String description;
    private final TaskPriority priority;
    private final TaskStatus status;
    private final String assignee;
    private final Instant startAt;
    private final Instant dueAt;
    private final Instant createdAt;
    private final Instant updatedAt;

    private Task(Long id, long projectId, String title, String description, TaskPriority priority,
                 TaskStatus status, String assignee, Instant startAt, Instant dueAt,
                 Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.projectId = projectId;
        this.title = Objects.requireNonNull(title, "title must not be null");
        this.description = description;
        this.priority = Objects.requireNonNull(priority, "priority must not be null");
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.assignee = assignee;
        this.startAt = Objects.requireNonNull(startAt, "startAt must not be null");
        this.dueAt = Objects.requireNonNull(dueAt, "dueAt must not be null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt must not be null");
    }

    public static Task create(long projectId, String title, String description, TaskPriority priority,
                              String assignee, Instant startAt, Instant dueAt, Instant now) {
        return new Task(null, projectId, title, description, priority, TaskStatus.TODO,
                assignee, startAt, dueAt, now, now);
    }

    public Task withId(Long newId) {
        return new Task(newId, projectId, title, description, priority, status,
                assignee, startAt, dueAt, createdAt, updatedAt);
    }

    public Task updateDetails(String newTitle, String newDescription, TaskPriority newPriority,
                              String newAssignee, Instant newStartAt, Instant newDueAt, Instant now) {
        if (status.isTerminal()) {
            throw new ConflictException("Task " + id + " in status " + status + " cannot be edited");
        }
        return new Task(id, projectId, newTitle, newDescription, newPriority, status,
                newAssignee, newStartAt, newDueAt, createdAt, now);
    }

    public Task transitionTo(TaskStatus target, Instant now) {
        if (!status.canTransitionTo(target)) {
            throw new ConflictException(
                    "Task " + id + " cannot transition from " + status + " to " + target);
        }
        if (status == target) {
            return this;
        }
        return new Task(id, projectId, title, description, priority, target,
                assignee, startAt, dueAt, createdAt, now);
    }

    public Long getId() {
        return id;
    }

    public long getProjectId() {
        return projectId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public TaskPriority getPriority() {
        return priority;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public String getAssignee() {
        return assignee;
    }

    public Instant getStartAt() {
        return startAt;
    }

    public Instant getDueAt() {
        return dueAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}

