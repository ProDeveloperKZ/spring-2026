package kz.kbtu.tasktracker.events;

import static jakarta.persistence.GenerationType.SEQUENCE;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

@Entity
@Table(name = "task_audit_log")
public class TaskAuditEntry {

    @Id
    @GeneratedValue(strategy = SEQUENCE, generator = "task_audit_seq")
    @SequenceGenerator(name = "task_audit_seq", sequenceName = "task_audit_seq", allocationSize = 50)
    private Long id;

    @Column(name = "event_id", nullable = false, unique = true)
    private UUID eventId;

    @Column(name = "task_id", nullable = false)
    private long taskId;

    @Column(name = "project_code", nullable = false, length = 16)
    private String projectCode;

    @Column(name = "event_type", nullable = false, length = 40)
    private String eventType;

    @Column(name = "payload_title", nullable = false, length = 120)
    private String payloadTitle;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;

    protected TaskAuditEntry() {
    }

    public TaskAuditEntry(UUID eventId, long taskId, String projectCode, String eventType,
                          String payloadTitle, Instant recordedAt) {
        this.eventId = eventId;
        this.taskId = taskId;
        this.projectCode = projectCode;
        this.eventType = eventType;
        this.payloadTitle = payloadTitle;
        this.recordedAt = recordedAt;
    }

    public Long getId() { return id; }
    public UUID getEventId() { return eventId; }
    public long getTaskId() { return taskId; }
    public String getProjectCode() { return projectCode; }
    public String getEventType() { return eventType; }
    public String getPayloadTitle() { return payloadTitle; }
    public Instant getRecordedAt() { return recordedAt; }
}

