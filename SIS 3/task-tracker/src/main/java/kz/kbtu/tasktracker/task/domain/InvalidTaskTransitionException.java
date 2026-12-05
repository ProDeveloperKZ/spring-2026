package kz.kbtu.tasktracker.task.domain;

public class InvalidTaskTransitionException extends TaskException {

    public InvalidTaskTransitionException(TaskId id, TaskStatus from, TaskStatus to) {
        super("Task " + (id != null ? id.value() : "new") + " cannot transition from " + from + " to " + to);
    }
}

