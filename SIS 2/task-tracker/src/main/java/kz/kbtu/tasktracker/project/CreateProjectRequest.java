package kz.kbtu.tasktracker.project;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateProjectRequest(
        @NotBlank
        @Pattern(
                regexp = "^[A-Za-z][A-Za-z0-9_-]{1,15}$",
                message = "must start with a letter and be 2-16 letters, digits, '-' or '_'")
        String code,
        @NotBlank @Size(min = 2, max = 100) String name,
        @Size(max = 500) String description) {
}

