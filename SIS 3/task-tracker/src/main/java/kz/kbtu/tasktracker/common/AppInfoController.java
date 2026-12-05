package kz.kbtu.tasktracker.common;

import java.time.Duration;
import java.util.List;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import kz.kbtu.tasktracker.config.TaskTrackerProperties;
import kz.kbtu.tasktracker.notify.TaskNotifier;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "System", description = "Runtime configuration and active notification channels")
@RestController
@RequestMapping("/api/v1/info")
class AppInfoController {

    private final TaskTrackerProperties properties;
    private final TaskNotifier notifier;
    private final Environment environment;

    AppInfoController(TaskTrackerProperties properties, TaskNotifier notifier, Environment environment) {
        this.properties = properties;
        this.notifier = notifier;
        this.environment = environment;
    }

    record AppInfoResponse(
            String workspaceName,
            List<String> activeProfiles,
            int maxTasksPerProject,
            Duration defaultDueWindow,
            List<String> activeNotificationChannels) {
    }

    @Operation(summary = "Get active profile settings and conditional notification channels")
    @ApiResponse(responseCode = "200", description = "Configuration metadata returned")
    @GetMapping
    AppInfoResponse info() {
        String[] active = environment.getActiveProfiles();
        List<String> profiles = active.length > 0
                ? List.of(active)
                : List.of(environment.getDefaultProfiles());
        return new AppInfoResponse(
                properties.workspaceName(),
                profiles,
                properties.maxTasksPerProject(),
                properties.defaultDueWindow(),
                notifier.activeChannels());
    }
}

