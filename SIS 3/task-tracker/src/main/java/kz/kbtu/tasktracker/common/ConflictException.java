package kz.kbtu.tasktracker.common;

public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}

