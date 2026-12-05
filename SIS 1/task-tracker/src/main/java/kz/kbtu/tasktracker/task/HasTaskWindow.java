package kz.kbtu.tasktracker.task;

import java.time.Instant;

public interface HasTaskWindow {

    Instant startAt();

    Instant dueAt();
}

