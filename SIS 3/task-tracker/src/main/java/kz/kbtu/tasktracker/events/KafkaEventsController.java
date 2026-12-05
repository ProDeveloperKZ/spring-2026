package kz.kbtu.tasktracker.events;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Events & Audit", description = "Kafka audit log and Dead-Letter Topic (DLT) poison-message demo")
@RestController
@RequestMapping("/api/v1")
class KafkaEventsController {

    private final TaskAuditRepository auditLog;
    private final TaskEventsProducer producer;
    private final KafkaTopicProperties topicProperties;

    KafkaEventsController(TaskAuditRepository auditLog,
                          TaskEventsProducer producer,
                          KafkaTopicProperties topicProperties) {
        this.auditLog = auditLog;
        this.producer = producer;
        this.topicProperties = topicProperties;
    }

    record TaskAuditResponse(
            long id,
            UUID eventId,
            long taskId,
            String projectCode,
            String eventType,
            String title,
            Instant recordedAt) {
    }

    record PoisonDemoResponse(
            UUID eventId,
            String publishedToTopic,
            String expectedDltTopic,
            String note) {
    }

    @Operation(summary = "List audit entries written by the idempotent Kafka consumer")
    @ApiResponse(responseCode = "200", description = "Audit entries returned")
    @GetMapping("/audit-events")
    List<TaskAuditResponse> listAuditEvents() {
        return auditLog.findAllByOrderByRecordedAtDescIdDesc().stream()
                .map(e -> new TaskAuditResponse(
                        e.getId(), e.getEventId(), e.getTaskId(),
                        e.getProjectCode(), e.getEventType(), e.getPayloadTitle(), e.getRecordedAt()))
                .toList();
    }

    @Operation(
            summary = "Send an intentionally invalid poison message to demonstrate DLT routing",
            description = "Publishes an event with taskId=-1 and blank title to tasks.events; the consumer rejects it with InvalidTaskEventException and DefaultErrorHandler routes it to tasks.events.DLT.")
    @ApiResponse(responseCode = "202", description = "Poison message published to Kafka")
    @PostMapping("/events/poison")
    ResponseEntity<PoisonDemoResponse> sendPoisonMessage(
            @RequestParam(defaultValue = "DemoPoisonEvent") String reason) {
        TaskDomainEvent poison = producer.publishPoison(reason);
        return ResponseEntity.accepted().body(new PoisonDemoResponse(
                poison.eventId(),
                topicProperties.topic(),
                topicProperties.dltTopic(),
                "Inspect " + topicProperties.dltTopic() + " via kafka-console-consumer to verify DLT routing"));
    }
}

