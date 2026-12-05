package kz.kbtu.tasktracker.task;

import java.util.UUID;
import java.util.function.Supplier;

public interface IdempotencyStore {

    TaskResponse computeIfAbsent(UUID key, Supplier<TaskResponse> creator);
}

