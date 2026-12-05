package kz.kbtu.tasktracker.task.app;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import kz.kbtu.tasktracker.task.domain.TaskId;

public interface IdempotencyPort {

    Optional<TaskId> findTaskId(UUID key);

    void record(UUID key, TaskId taskId, Instant createdAt);
}

