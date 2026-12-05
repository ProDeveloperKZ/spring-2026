package kz.kbtu.tasktracker.task.web;

import java.time.Instant;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import kz.kbtu.tasktracker.task.domain.TaskPriority;

@ValidTaskWindow
public record CreateTaskRequest(
        @Schema(example = "1")
        @NotNull @Positive Long projectId,
        @Schema(example = "Verify Kafka dead-letter topic")
        @NotBlank @Size(min = 3, max = 120) String title,
        @Schema(example = "Publish poison message and inspect tasks.events.DLT")
        @Size(max = 1000) String description,
        @Schema(example = "HIGH")
        @NotNull TaskPriority priority,
        @Schema(example = "rassul")
        @Size(max = 80) String assignee,
        @Schema(example = "2027-01-10T09:00:00Z")
        Instant startAt,
        @Schema(example = "2027-01-12T18:00:00Z")
        @Future Instant dueAt,
        @Schema(example = "[\"sis-3\", \"kafka\"]", description = "Up to 5 short labels")
        @Size(max = 5) List<@NotBlank @Size(max = 32) String> labels) implements HasTaskWindow {

    public CreateTaskRequest {
        labels = labels == null ? List.of() : List.copyOf(labels);
    }
}

