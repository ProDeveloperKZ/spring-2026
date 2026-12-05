package kz.kbtu.tasktracker.task.app;

import java.util.List;

import kz.kbtu.tasktracker.task.domain.TaskPriority;
import kz.kbtu.tasktracker.task.domain.TaskWindow;

public record UpdateTaskCommand(
        String title,
        String description,
        TaskPriority priority,
        String assignee,
        TaskWindow window,
        List<String> labels) {
}

