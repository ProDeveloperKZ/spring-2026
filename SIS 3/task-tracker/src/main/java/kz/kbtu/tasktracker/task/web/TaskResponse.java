package kz.kbtu.tasktracker.task.web;

import java.time.Instant;
import java.util.List;

import kz.kbtu.tasktracker.task.domain.TaskPriority;
import kz.kbtu.tasktracker.task.domain.TaskStatus;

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
        List<String> labels,
        Instant createdAt,
        Instant updatedAt) {
}

