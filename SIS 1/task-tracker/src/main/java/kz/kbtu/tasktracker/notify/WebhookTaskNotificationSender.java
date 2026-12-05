package kz.kbtu.tasktracker.notify;

import kz.kbtu.tasktracker.config.TaskTrackerProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

// conditional bean: created only if webhook-enabled is true
@Component("webhook")
@ConditionalOnProperty(
        prefix = "tasktracker.notifications",
        name = "webhook-enabled",
        havingValue = "true")
public class WebhookTaskNotificationSender implements TaskNotificationSender {

    private static final Logger log = LoggerFactory.getLogger(WebhookTaskNotificationSender.class);

    private final String webhookUrl;

    public WebhookTaskNotificationSender(TaskTrackerProperties properties) {
        this.webhookUrl = properties.notifications().webhookUrl();
    }

    @Override
    public String channel() {
        return "webhook";
    }

    @Override
    public void send(TaskNotification notification) {
        log.info("[notify:webhook] url={} event={} taskId={} project={} title='{}'",
                webhookUrl,
                notification.event(),
                notification.taskId(),
                notification.projectCode(),
                notification.title());
    }
}

