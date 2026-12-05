package kz.kbtu.tasktracker.task.domain;

public class DuplicateTaskTitleException extends TaskException {

    public DuplicateTaskTitleException(String title, String projectCode) {
        super("Active task '" + title + "' already exists in project " + projectCode);
    }
}

