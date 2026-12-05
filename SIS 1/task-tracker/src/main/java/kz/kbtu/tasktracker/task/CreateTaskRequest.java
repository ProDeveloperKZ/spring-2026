package kz.kbtu.tasktracker.task;

import java.time.Instant;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

// input DTO: client sends fields, validated before service runs
@ValidTaskWindow
public record CreateTaskRequest(
        @NotNull @Positive Long projectId,
        @NotBlank @Size(min = 3, max = 120) String title,
        @Size(max = 1000) String description,
        @NotNull TaskPriority priority,
        @Size(max = 80) String assignee,
        // @ValidTaskWindow checks dueAt is after startAt
        Instant startAt,
        @Future Instant dueAt) implements HasTaskWindow {
}

