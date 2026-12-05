package kz.kbtu.tasktracker.task.domain;

public record ProjectId(long value) {

    public ProjectId {
        if (value <= 0) {
            throw new IllegalArgumentException("ProjectId must be positive: " + value);
        }
    }
}

