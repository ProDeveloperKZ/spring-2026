package kz.kbtu.tasktracker.notify;

import java.time.Instant;

public record TaskNotification(
        long taskId,
        String projectCode,
        String title,
        String event,
        Instant occurredAt) {
}

