package kz.kbtu.tasktracker.task.app;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import kz.kbtu.tasktracker.task.domain.ProjectId;
import kz.kbtu.tasktracker.task.domain.TaskPriority;

public record CreateTaskCommand(
        ProjectId projectId,
        String title,
        String description,
        TaskPriority priority,
        String assignee,
        Instant startAt,
        Instant dueAt,
        List<String> labels,
        UUID idempotencyKey) {
}

