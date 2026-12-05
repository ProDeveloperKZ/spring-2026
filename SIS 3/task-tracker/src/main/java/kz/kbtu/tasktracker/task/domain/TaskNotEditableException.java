package kz.kbtu.tasktracker.task.domain;

public class TaskNotEditableException extends TaskException {

    public TaskNotEditableException(TaskId id, TaskStatus status) {
        super("Task " + (id != null ? id.value() : "new") + " in status " + status + " cannot be modified");
    }
}

