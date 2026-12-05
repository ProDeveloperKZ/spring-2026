package kz.kbtu.tasktracker;

import static org.assertj.core.api.Assertions.assertThat;

import kz.kbtu.tasktracker.config.TaskTrackerProperties;
import kz.kbtu.tasktracker.notify.TaskNotifier;
import kz.kbtu.tasktracker.notify.WebhookTaskNotificationSender;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class TaskTrackerApplicationTests {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired TaskTrackerProperties properties;
    @Autowired TaskNotifier notifier;
    @Autowired ApplicationContext context;

    @Test
    void contextLoadsWithPostgreSqlFlywayAndTestProfileConfig() {
        assertThat(properties.workspaceName()).isEqualTo("KBTU Task Tracker (test)");
        assertThat(properties.maxTasksPerProject()).isEqualTo(10);
        assertThat(notifier.activeChannels()).containsExactly("log");
        assertThat(context.getBeansOfType(WebhookTaskNotificationSender.class)).isEmpty();
    }
}

