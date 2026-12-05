package kz.kbtu.tasktracker.events;

public class InvalidTaskEventException extends RuntimeException {

    public InvalidTaskEventException(String message) {
        super(message);
    }
}

