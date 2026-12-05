package kz.kbtu.tasktracker.directory;

import org.springframework.http.HttpStatusCode;

public class DirectoryUnavailableException extends RuntimeException {

    public DirectoryUnavailableException(HttpStatusCode status) {
        super("External directory service failed with status " + status.value());
    }

    public DirectoryUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}

