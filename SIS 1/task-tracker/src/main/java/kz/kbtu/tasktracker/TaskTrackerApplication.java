package kz.kbtu.tasktracker;

import kz.kbtu.tasktracker.config.TaskTrackerProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

// entry point, turns on TaskTrackerProperties config
@SpringBootApplication
@EnableConfigurationProperties(TaskTrackerProperties.class)
public class TaskTrackerApplication {

    public static void main(String[] args) {
        SpringApplication.run(TaskTrackerApplication.class, args);
    }
}

