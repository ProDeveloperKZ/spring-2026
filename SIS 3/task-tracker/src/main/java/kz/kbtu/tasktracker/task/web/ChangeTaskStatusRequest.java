package kz.kbtu.tasktracker.task.web;

import jakarta.validation.constraints.NotNull;
import kz.kbtu.tasktracker.task.domain.TaskStatus;

public record ChangeTaskStatusRequest(
        @NotNull TaskStatus status) {
}

