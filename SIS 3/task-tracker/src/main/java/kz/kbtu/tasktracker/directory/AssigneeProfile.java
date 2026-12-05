package kz.kbtu.tasktracker.directory;

import io.swagger.v3.oas.annotations.media.Schema;

public record AssigneeProfile(
        @Schema(example = "rassul") String username,
        @Schema(example = "Rassul Student") String displayName,
        @Schema(example = "SITE · Software Engineering") String department,
        @Schema(example = "REMOTE", allowableValues = {"REMOTE", "FALLBACK"}) String source) {
}

