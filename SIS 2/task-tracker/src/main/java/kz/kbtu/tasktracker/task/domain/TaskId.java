package kz.kbtu.tasktracker.task.domain;

public record TaskId(long value) {

    public TaskId {
        if (value <= 0) {
            throw new IllegalArgumentException("TaskId must be positive: " + value);
        }
    }
}

