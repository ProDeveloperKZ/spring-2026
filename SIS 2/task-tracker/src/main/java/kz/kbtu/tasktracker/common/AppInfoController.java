package kz.kbtu.tasktracker.common;

import java.time.Duration;
import java.util.List;

import kz.kbtu.tasktracker.config.TaskTrackerProperties;
import kz.kbtu.tasktracker.notify.TaskNotifier;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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

