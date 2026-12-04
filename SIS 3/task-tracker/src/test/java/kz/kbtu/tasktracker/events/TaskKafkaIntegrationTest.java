package kz.kbtu.tasktracker.events;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import kz.kbtu.tasktracker.task.app.CreateTaskCommand;
import kz.kbtu.tasktracker.task.app.TaskResult;
import kz.kbtu.tasktracker.task.app.TaskService;
import kz.kbtu.tasktracker.task.domain.ProjectId;
import kz.kbtu.tasktracker.task.domain.TaskPriority;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * End-to-end Kafka test on EmbeddedKafka + real PostgreSQL 16 (Week 11 / SIS 3):
 * 1) AFTER_COMMIT domain event produced with key = taskId -> consumed into task_audit_log
 * 2) Duplicate eventId deduplicated via processed_events (idempotent consumer)
 * 3) Poison message routed by DefaultErrorHandler -> tasks.events.DLT
 */
@SpringBootTest(properties = {
        "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
        "spring.kafka.admin.auto-create=true",
        "spring.kafka.listener.auto-startup=true"
})
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
@EmbeddedKafka(partitions = 1, topics = {"tasks.events", "tasks.events.DLT"})
class TaskKafkaIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired TaskService taskService;
    @Autowired TaskEventsProducer producer;
    @Autowired KafkaTemplate<Object, Object> kafkaTemplate;
    @Autowired TaskAuditRepository auditRepository;
    @Autowired EmbeddedKafkaBroker embeddedKafka;

    @Test
    void publishesAfterCommitDeduplicatesRetriesAndRoutesPoisonMessageToDlt() throws Exception {
        // 1. Creating a task commits to PostgreSQL, then AFTER_COMMIT publishes to tasks.events
        TaskResult created = taskService.create(new CreateTaskCommand(
                new ProjectId(1),
                "Kafka end-to-end task",
                "Verify AFTER_COMMIT event",
                TaskPriority.HIGH,
                "rassul",
                null,
                null,
                List.of("kafka"),
                null));
        long taskId = created.task().getId().value();

        awaitCondition(Duration.ofSeconds(10),
                () -> !auditRepository.findByTaskIdOrderByRecordedAtAsc(taskId).isEmpty());

        List<TaskAuditEntry> entries = auditRepository.findByTaskIdOrderByRecordedAtAsc(taskId);
        assertThat(entries).hasSize(1);
        assertThat(entries.get(0).getEventType()).isEqualTo("TaskCreated");
        assertThat(entries.get(0).getProjectCode()).isEqualTo("KBTU");

        // 2. Re-delivering the exact same eventId must be ignored by the idempotent consumer
        UUID sameEventId = entries.get(0).getEventId();
        var duplicate = new TaskDomainEvent(
                sameEventId, taskId, "KBTU", "Kafka end-to-end task", "TaskCreated", Instant.now());
        producer.publish(duplicate).get();

        // Publish a second distinct event on the same key to guarantee the duplicate was processed before checking
        var secondEvent = TaskDomainEvent.of(
                taskId, "KBTU", "Kafka end-to-end task", "TaskUpdated", Instant.now());
        producer.publish(secondEvent).get();

        awaitCondition(Duration.ofSeconds(10),
                () -> auditRepository.findByTaskIdOrderByRecordedAtAsc(taskId).size() == 2);

        List<TaskAuditEntry> afterDup = auditRepository.findByTaskIdOrderByRecordedAtAsc(taskId);
        assertThat(afterDup).extracting(TaskAuditEntry::getEventType)
                .containsExactly("TaskCreated", "TaskUpdated");

        // 3. Poison message (taskId = -1, blank title) -> InvalidTaskEventException -> tasks.events.DLT
        Map<String, Object> dltProps = KafkaTestUtils.consumerProps("dlt-verifier", "true", embeddedKafka);
        dltProps.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        dltProps.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        dltProps.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);

        try (Consumer<String, String> dltConsumer =
                     new DefaultKafkaConsumerFactory<String, String>(dltProps).createConsumer()) {
            embeddedKafka.consumeFromAnEmbeddedTopic(dltConsumer, "tasks.events.DLT");

            TaskDomainEvent poison = producer.publishPoison("PoisonDltCheck");

            ConsumerRecord<String, String> dltRecord =
                    KafkaTestUtils.getSingleRecord(dltConsumer, "tasks.events.DLT", Duration.ofSeconds(10));
            assertThat(dltRecord.key()).isEqualTo("-1");
            assertThat(dltRecord.value()).contains(poison.eventId().toString());
            assertThat(dltRecord.headers().lastHeader("kafka_dlt-exception-cause-fqcn")).isNotNull();
            assertThat(new String(dltRecord.headers().lastHeader("kafka_dlt-exception-cause-fqcn").value()))
                    .contains("InvalidTaskEventException");
        }
    }

    private static void awaitCondition(Duration timeout, java.util.function.BooleanSupplier condition)
            throws InterruptedException {
        long deadline = System.nanoTime() + timeout.toNanos();
        while (System.nanoTime() < deadline) {
            if (condition.getAsBoolean()) {
                return;
            }
            Thread.sleep(50);
        }
        assertThat(condition.getAsBoolean()).as("Condition not met within " + timeout).isTrue();
    }
}
