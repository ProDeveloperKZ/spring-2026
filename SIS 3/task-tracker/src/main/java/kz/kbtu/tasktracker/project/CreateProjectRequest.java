package kz.kbtu.tasktracker.project;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateProjectRequest(
        @Schema(example = "SIS3", description = "Unique short project key")
        @NotBlank
        @Pattern(
                regexp = "^[A-Za-z][A-Za-z0-9_-]{1,15}$",
                message = "must start with a letter and be 2-16 letters, digits, '-' or '_'")
        String code,
        @Schema(example = "SIS 3 Project")
        @NotBlank @Size(min = 2, max = 100) String name,
        @Schema(example = "Documented API, resilient client and Kafka events")
        @Size(max = 500) String description) {
}

