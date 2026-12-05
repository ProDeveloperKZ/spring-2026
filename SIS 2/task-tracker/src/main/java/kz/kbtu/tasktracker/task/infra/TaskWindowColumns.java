package kz.kbtu.tasktracker.task.infra;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public record TaskWindowColumns(
        @Column(name = "start_at", nullable = false) Instant startAt,
        @Column(name = "due_at", nullable = false) Instant dueAt) {
}

