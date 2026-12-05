package kz.kbtu.tasktracker.task.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddLabelRequest(
        @NotBlank @Size(max = 32) String label) {
}

