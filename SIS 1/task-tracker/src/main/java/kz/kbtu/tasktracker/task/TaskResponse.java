package kz.kbtu.tasktracker.task;

import java.time.Instant;

public record TaskResponse(
        long id,
        long projectId,
        String projectCode,
        String title,
        String description,
        TaskPriority priority,
        TaskStatus status,
        String assignee,
        Instant startAt,
        Instant dueAt,
        Instant createdAt,
        Instant updatedAt) {

    public static TaskResponse from(Task task, String projectCode) {
        return new TaskResponse(
                task.getId(),
                task.getProjectId(),
                projectCode,
                task.getTitle(),
                task.getDescription(),
                task.getPriority(),
                task.getStatus(),
                task.getAssignee(),
                task.getStartAt(),
                task.getDueAt(),
                task.getCreatedAt(),
                task.getUpdatedAt());
    }
}

