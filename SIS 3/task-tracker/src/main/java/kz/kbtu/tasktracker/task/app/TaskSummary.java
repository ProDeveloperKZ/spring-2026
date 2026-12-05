package kz.kbtu.tasktracker.task.app;

import java.time.Instant;

import kz.kbtu.tasktracker.task.domain.TaskPriority;
import kz.kbtu.tasktracker.task.domain.TaskStatus;

public record TaskSummary(
        long id,
        long projectId,
        String projectCode,
        String title,
        TaskPriority priority,
        TaskStatus status,
        String assignee,
        Instant dueAt,
        long labelCount) {
}

