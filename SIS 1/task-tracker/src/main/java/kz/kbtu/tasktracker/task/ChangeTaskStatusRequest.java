package kz.kbtu.tasktracker.task;

import jakarta.validation.constraints.NotNull;

public record ChangeTaskStatusRequest(
        @NotNull TaskStatus status) {
}

