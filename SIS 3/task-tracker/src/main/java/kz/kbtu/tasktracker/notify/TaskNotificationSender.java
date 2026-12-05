package kz.kbtu.tasktracker.notify;

public interface TaskNotificationSender {

    String channel();

    void send(TaskNotification notification);
}

