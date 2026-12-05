package kz.kbtu.tasktracker.directory;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Assignees", description = "Resilient outbound lookup of assignee profiles")
@RestController
@RequestMapping("/api/v1/assignees")
class AssigneeController {

    private final AssigneeDirectoryService directory;

    AssigneeController(AssigneeDirectoryService directory) {
        this.directory = directory;
    }

    @Operation(
            summary = "Look up an assignee profile from the external directory service",
            description = "Uses configured connect/read timeouts, retries, circuit breaker, and returns a degraded FALLBACK profile if the external directory service is stopped or slow.")
    @ApiResponse(responseCode = "200", description = "Profile resolved (REMOTE or FALLBACK)")
    @ApiResponse(responseCode = "400", description = "Invalid username parameter",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "External directory rejected the lookup (4xx)",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/{username}")
    AssigneeProfile lookup(
            @Parameter(example = "rassul")
            @PathVariable @NotBlank @Size(max = 80) String username) {
        return directory.lookup(username);
    }
}

