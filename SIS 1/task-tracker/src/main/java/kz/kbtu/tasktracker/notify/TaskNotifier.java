package kz.kbtu.tasktracker.notify;

import java.util.List;

import org.springframework.stereotype.Component;

@Component
public class TaskNotifier {

    private final List<TaskNotificationSender> senders;

    public TaskNotifier(List<TaskNotificationSender> senders) {
        this.senders = List.copyOf(senders);
    }

    public void publish(TaskNotification notification) {
        for (TaskNotificationSender sender : senders) {
            sender.send(notification);
        }
    }

    public List<String> activeChannels() {
        return senders.stream()
                .map(TaskNotificationSender::channel)
                .toList();
    }
}

