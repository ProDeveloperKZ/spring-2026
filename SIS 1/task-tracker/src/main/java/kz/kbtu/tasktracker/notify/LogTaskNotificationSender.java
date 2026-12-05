package kz.kbtu.tasktracker.notify;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

// default notification channel, writes events to logs
@Primary
@Component("log")
@ConditionalOnProperty(
        prefix = "tasktracker.notifications",
        name = "log-enabled",
        havingValue = "true",
        matchIfMissing = true)
public class LogTaskNotificationSender implements TaskNotificationSender {

    private static final Logger log = LoggerFactory.getLogger(LogTaskNotificationSender.class);

    @Override
    public String channel() {
        return "log";
    }

    @Override
    public void send(TaskNotification notification) {
        log.info("[notify:log] event={} taskId={} project={} title='{}' at={}",
                notification.event(),
                notification.taskId(),
                notification.projectCode(),
                notification.title(),
                notification.occurredAt());
    }
}

