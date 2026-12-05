package kz.kbtu.tasktracker.task.domain;

public abstract class TaskException extends RuntimeException {

    protected TaskException(String message) {
        super(message);
    }
}

