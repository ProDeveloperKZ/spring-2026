package kz.kbtu.tasktracker.config;

import java.time.Duration;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

// maps tasktracker.* from yml and checks values on startup
@Validated
@ConfigurationProperties(prefix = "tasktracker")
public record TaskTrackerProperties(
        @NotBlank String workspaceName,
        @Min(1) @Max(500) int maxTasksPerProject,
        @NotNull @DefaultValue("PT48H") Duration defaultDueWindow,
        @Valid @NotNull NotificationProperties notifications) {

    public record NotificationProperties(
            @DefaultValue("true") boolean logEnabled,
            @DefaultValue("false") boolean webhookEnabled,
            @NotBlank @DefaultValue("http://localhost:9000/hooks/tasks") String webhookUrl) {
    }
}

