package kz.kbtu.tasktracker.events;

import java.time.Clock;
import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Idempotent Kafka consumer in its own consumer group (Week 11 slide 26).
 * Deduplication row in processed_events and audit entry in task_audit_log commit in one transaction.
 * Poison events throw InvalidTaskEventException and are routed by DefaultErrorHandler to tasks.events.DLT.
 */
@Component
public class TaskAuditListener {

    private static final Logger log = LoggerFactory.getLogger(TaskAuditListener.class);

    private final ProcessedEventRepository processedEvents;
    private final TaskAuditRepository auditLog;
    private final Clock clock;

    public TaskAuditListener(ProcessedEventRepository processedEvents,
                             TaskAuditRepository auditLog,
                             Clock clock) {
        this.processedEvents = processedEvents;
        this.auditLog = auditLog;
        this.clock = clock;
    }

    @KafkaListener(
            topics = "${tasktracker.kafka.topic:tasks.events}",
            groupId = "${spring.kafka.consumer.group-id:task-audit-service}",
            concurrency = "${tasktracker.kafka.concurrency:3}")
    @Transactional
    public void onTaskEvent(
            TaskDomainEvent event,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            @Header(KafkaHeaders.RECEIVED_PARTITION) int partition) {

        if (event == null || event.eventId() == null || event.taskId() <= 0
                || event.title() == null || event.title().isBlank()) {
            throw new InvalidTaskEventException("Poison task event received: " + event);
        }

        Instant now = Instant.now(clock);
        if (!processedEvents.markIfNew(event.eventId(), topic, now)) {
            log.info("Skipping duplicate Kafka event eventId={} taskId={} from {}[{}]",
                    event.eventId(), event.taskId(), topic, partition);
            return;
        }

        auditLog.save(new TaskAuditEntry(
                event.eventId(),
                event.taskId(),
                event.projectCode() != null ? event.projectCode() : "UNKNOWN",
                event.eventType(),
                event.title(),
                now));

        log.info("Recorded audit entry for {} taskId={} eventId={} from {}[{}]",
                event.eventType(), event.taskId(), event.eventId(), topic, partition);
    }
}
