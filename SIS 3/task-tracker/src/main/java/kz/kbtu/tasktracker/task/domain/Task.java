package kz.kbtu.tasktracker.task.domain;

import java.time.Instant;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Aggregate root for tasks. Outside code changes a task only through these methods,
 * so invariants (status lifecycle, editability, label cap, valid time window) always hold.
 * No setters; labels are exposed as an unmodifiable set.
 */
public final class Task {

    public static final int MAX_LABELS = 5;

    private final TaskId id;
    private final ProjectId projectId;
    private String title;
    private String description;
    private TaskPriority priority;
    private TaskStatus status;
    private String assignee;
    private TaskWindow window;
    private final Set<String> labels;
    private final Instant createdAt;
    private Instant updatedAt;
    private final long version;

    private Task(TaskId id, ProjectId projectId, String title, String description, TaskPriority priority,
                 TaskStatus status, String assignee, TaskWindow window, Collection<String> labels,
                 Instant createdAt, Instant updatedAt, long version) {
        this.id = id;
        this.projectId = Objects.requireNonNull(projectId, "projectId must not be null");
        this.title = Objects.requireNonNull(title, "title must not be null");
        this.description = description;
        this.priority = Objects.requireNonNull(priority, "priority must not be null");
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.assignee = assignee;
        this.window = Objects.requireNonNull(window, "window must not be null");
        this.labels = new LinkedHashSet<>(labels);
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt must not be null");
        this.version = version;
    }

    public static Task create(ProjectId projectId, String title, String description, TaskPriority priority,
                              String assignee, TaskWindow window, Collection<String> initialLabels, Instant now) {
        Task task = new Task(null, projectId, title.trim(), description, priority, TaskStatus.TODO,
                normalizeOptional(assignee), window, Set.of(), now, now, 0L);
        if (initialLabels != null) {
            for (String label : initialLabels) {
                task.addLabel(label, now);
            }
        }
        return task;
    }

    /** For the persistence mapper only: rebuilds a task that already passed all invariants. */
    public static Task restore(TaskId id, ProjectId projectId, String title, String description,
                               TaskPriority priority, TaskStatus status, String assignee, TaskWindow window,
                               Collection<String> labels, Instant createdAt, Instant updatedAt, long version) {
        return new Task(id, projectId, title, description, priority, status, assignee, window,
                labels != null ? labels : Set.of(), createdAt, updatedAt, version);
    }

    public void updateDetails(String newTitle, String newDescription, TaskPriority newPriority,
                              String newAssignee, TaskWindow newWindow, Collection<String> newLabels, Instant now) {
        ensureEditable();
        this.title = Objects.requireNonNull(newTitle, "title must not be null").trim();
        this.description = newDescription;
        this.priority = Objects.requireNonNull(newPriority, "priority must not be null");
        this.assignee = normalizeOptional(newAssignee);
        this.window = Objects.requireNonNull(newWindow, "window must not be null");
        if (newLabels != null) {
            Set<String> normalized = new LinkedHashSet<>();
            for (String raw : newLabels) {
                String clean = normalizeLabel(raw);
                if (clean != null) {
                    normalized.add(clean);
                }
            }
            if (normalized.size() > MAX_LABELS) {
                throw new TooManyLabelsException(id, MAX_LABELS);
            }
            this.labels.clear();
            this.labels.addAll(normalized);
        }
        this.updatedAt = Objects.requireNonNull(now, "now must not be null");
    }

    public boolean transitionTo(TaskStatus target, Instant now) {
        Objects.requireNonNull(target, "target status must not be null");
        if (!status.canTransitionTo(target)) {
            throw new InvalidTaskTransitionException(id, status, target);
        }
        if (status == target) {
            return false;
        }
        this.status = target;
        this.updatedAt = Objects.requireNonNull(now, "now must not be null");
        return true;
    }

    public void addLabel(String rawLabel, Instant now) {
        ensureEditable();
        String normalized = normalizeLabel(rawLabel);
        if (normalized == null) {
            throw new IllegalArgumentException("Label must not be blank");
        }
        if (labels.contains(normalized)) {
            return;
        }
        if (labels.size() >= MAX_LABELS) {
            throw new TooManyLabelsException(id, MAX_LABELS);
        }
        labels.add(normalized);
        this.updatedAt = Objects.requireNonNull(now, "now must not be null");
    }

    private void ensureEditable() {
        if (status.isTerminal()) {
            throw new TaskNotEditableException(id, status);
        }
    }

    private static String normalizeOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String normalizeLabel(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return raw.trim().toLowerCase(Locale.ROOT);
    }

    public TaskId getId() {
        return id;
    }

    public ProjectId getProjectId() {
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

    public TaskWindow getWindow() {
        return window;
    }

    public Set<String> getLabels() {
        return Collections.unmodifiableSet(labels);
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public long getVersion() {
        return version;
    }
}
