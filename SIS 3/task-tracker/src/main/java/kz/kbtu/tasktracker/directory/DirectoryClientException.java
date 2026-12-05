package kz.kbtu.tasktracker.directory;

import org.springframework.http.HttpStatusCode;

public class DirectoryClientException extends RuntimeException {

    public DirectoryClientException(String username, HttpStatusCode status) {
        super("Directory service rejected lookup for '" + username + "' with status " + status.value());
    }
}

