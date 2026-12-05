package kz.kbtu.tasktracker.task.app;

import kz.kbtu.tasktracker.task.domain.Task;

public record TaskResult(Task task, String projectCode) {
}

