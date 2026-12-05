package kz.kbtu.tasktracker.task.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

public record TaskWindow(Instant startAt, Instant dueAt) {

    public static final Duration MAX_SPAN = Duration.ofDays(365);

    public TaskWindow {
        Objects.requireNonNull(startAt, "startAt must not be null");
        Objects.requireNonNull(dueAt, "dueAt must not be null");
        if (!dueAt.isAfter(startAt)) {
            throw new InvalidTaskWindowException("dueAt must be after startAt");
        }
        if (Duration.between(startAt, dueAt).compareTo(MAX_SPAN) > 0) {
            throw new InvalidTaskWindowException("Task window cannot exceed 365 days");
        }
    }
}

