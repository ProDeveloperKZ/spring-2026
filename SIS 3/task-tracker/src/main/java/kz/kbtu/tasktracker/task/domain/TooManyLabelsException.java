package kz.kbtu.tasktracker.task.domain;

public class TooManyLabelsException extends TaskException {

    public TooManyLabelsException(TaskId id, int maxLabels) {
        super("Task " + (id != null ? id.value() : "new") + " cannot have more than " + maxLabels + " labels");
    }
}

