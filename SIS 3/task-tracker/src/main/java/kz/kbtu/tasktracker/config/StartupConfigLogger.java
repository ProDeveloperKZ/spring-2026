package kz.kbtu.tasktracker.config;

import kz.kbtu.tasktracker.notify.TaskNotifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class StartupConfigLogger implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(StartupConfigLogger.class);

    private final TaskTrackerProperties properties;
    private final TaskNotifier notifier;

    public StartupConfigLogger(TaskTrackerProperties properties, TaskNotifier notifier) {
        this.properties = properties;
        this.notifier = notifier;
    }

    @Override
    public void run(ApplicationArguments args) {
        log.info("Loaded config: workspace='{}', maxTasksPerProject={}, defaultDueWindow={}, notificationChannels={}",
                properties.workspaceName(),
                properties.maxTasksPerProject(),
                properties.defaultDueWindow(),
                notifier.activeChannels());
    }
}

