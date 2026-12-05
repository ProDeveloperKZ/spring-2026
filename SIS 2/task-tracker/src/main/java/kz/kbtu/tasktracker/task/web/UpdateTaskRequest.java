package kz.kbtu.tasktracker.task.web;

import java.time.Instant;
import java.util.List;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import kz.kbtu.tasktracker.task.domain.TaskPriority;

@ValidTaskWindow
public record UpdateTaskRequest(
        @NotBlank @Size(min = 3, max = 120) String title,
        @Size(max = 1000) String description,
        @NotNull TaskPriority priority,
        @Size(max = 80) String assignee,
        @NotNull Instant startAt,
        @NotNull @Future Instant dueAt,
        @Size(max = 5) List<@NotBlank @Size(max = 32) String> labels) implements HasTaskWindow {
}

