package kz.kbtu.tasktracker;

import static org.assertj.core.api.Assertions.assertThat;

import kz.kbtu.tasktracker.config.TaskTrackerProperties;
import kz.kbtu.tasktracker.notify.TaskNotifier;
import kz.kbtu.tasktracker.notify.WebhookTaskNotificationSender;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

class TaskTrackerApplicationTests {

    @Nested
    @SpringBootTest
    @ActiveProfiles("test")
    class TestProfileContext {

        @Autowired TaskTrackerProperties properties;
        @Autowired TaskNotifier notifier;
        @Autowired ApplicationContext context;

        @Test
        void bindsTestProfilePropertiesAndDisablesWebhookBean() {
            assertThat(properties.workspaceName()).isEqualTo("KBTU Task Tracker (test)");
            assertThat(properties.maxTasksPerProject()).isEqualTo(10);
            assertThat(notifier.activeChannels()).containsExactly("log");
            assertThat(context.getBeansOfType(WebhookTaskNotificationSender.class)).isEmpty();
        }
    }

    @Nested
    @SpringBootTest
    @ActiveProfiles("dev")
    class DevProfileContext {

        @Autowired TaskTrackerProperties properties;
        @Autowired TaskNotifier notifier;
        @Autowired ApplicationContext context;

        @Test
        void bindsDevProfilePropertiesAndEnablesWebhookBean() {
            assertThat(properties.workspaceName()).isEqualTo("KBTU Task Tracker (dev)");
            assertThat(properties.maxTasksPerProject()).isEqualTo(100);
            assertThat(notifier.activeChannels()).containsExactlyInAnyOrder("log", "webhook");
            assertThat(context.getBeansOfType(WebhookTaskNotificationSender.class)).hasSize(1);
        }
    }
}

