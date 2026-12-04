package kz.kbtu.tasktracker.events;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

/** Publishes TaskDomainEvent to Kafka using taskId as the partition key to preserve per-task order. */
@Component
public class TaskEventsProducer {

    private static final Logger log = LoggerFactory.getLogger(TaskEventsProducer.class);

    private final KafkaTemplate<Object, Object> kafka;
    private final KafkaTopicProperties properties;
    private final Clock clock;

    public TaskEventsProducer(KafkaTemplate<Object, Object> kafka,
                              KafkaTopicProperties properties,
                              Clock clock) {
        this.kafka = kafka;
        this.properties = properties;
        this.clock = clock;
    }

    public CompletableFuture<SendResult<Object, Object>> publish(TaskDomainEvent event) {
        String key = String.valueOf(event.taskId());
        CompletableFuture<SendResult<Object, Object>> future = kafka.send(properties.topic(), key, event);
        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to publish {} for taskId={} to topic={}",
                        event.eventType(), event.taskId(), properties.topic(), ex);
            } else {
                var meta = result.getRecordMetadata();
                log.info("Published {} eventId={} key={} to {}[partition={}, offset={}]",
                        event.eventType(), event.eventId(), key, meta.topic(), meta.partition(), meta.offset());
            }
        });
        return future;
    }

    public TaskDomainEvent publishPoison(String reason) {
        TaskDomainEvent poison = new TaskDomainEvent(
                UUID.randomUUID(),
                -1L,
                "POISON",
                "",
                reason != null && !reason.isBlank() ? reason : "PoisonMessage",
                Instant.now(clock));
        publish(poison);
        return poison;
    }
}
