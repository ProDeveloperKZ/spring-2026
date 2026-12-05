package kz.kbtu.tasktracker.events;

import java.time.Instant;
import java.util.UUID;

// Event about a change to a task
public record TaskDomainEvent(
        UUID eventId,
        long taskId,
        String projectCode,
        String title,
        String eventType,
        Instant occurredAt) {

    public static TaskDomainEvent of(long taskId, String projectCode, String title,
                                     String eventType, Instant occurredAt) {
        return new TaskDomainEvent(UUID.randomUUID(), taskId, projectCode, title, eventType, occurredAt);
    }
}
