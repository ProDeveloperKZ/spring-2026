package kz.kbtu.tasktracker.task.domain;

public enum TaskStatus {
    TODO,
    IN_PROGRESS,
    DONE,
    CANCELLED;

    public boolean isTerminal() {
        return this == DONE || this == CANCELLED;
    }

    public boolean canTransitionTo(TaskStatus target) {
        if (this == target) {
            return true;
        }
        return switch (this) {
            case TODO -> target == IN_PROGRESS || target == CANCELLED;
            case IN_PROGRESS -> target == TODO || target == DONE || target == CANCELLED;
            case DONE, CANCELLED -> false;
        };
    }
}

