package kz.kbtu.tasktracker.task.domain;

public class ProjectTaskLimitExceededException extends TaskException {

    public ProjectTaskLimitExceededException(String projectCode, int limit) {
        super("Project " + projectCode + " reached the limit of " + limit + " tasks");
    }
}

