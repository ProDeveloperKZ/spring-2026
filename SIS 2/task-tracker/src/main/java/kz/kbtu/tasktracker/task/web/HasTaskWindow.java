package kz.kbtu.tasktracker.task.web;

import java.time.Instant;

public interface HasTaskWindow {

    Instant startAt();

    Instant dueAt();
}

