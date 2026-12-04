package kz.kbtu.tasktracker.events;

import java.time.Instant;
import java.util.UUID;

/** Immutable domain fact named in the past tense (Week 11 slide 29). */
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
