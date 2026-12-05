package kz.kbtu.tasktracker.task.infra;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import kz.kbtu.tasktracker.task.app.IdempotencyPort;
import kz.kbtu.tasktracker.task.domain.TaskId;
import org.springframework.stereotype.Repository;

@Repository
class JpaIdempotencyAdapter implements IdempotencyPort {

    private final SpringDataIdempotencyKeys keys;

    JpaIdempotencyAdapter(SpringDataIdempotencyKeys keys) {
        this.keys = keys;
    }

    @Override
    public Optional<TaskId> findTaskId(UUID key) {
        return keys.findById(key).map(e -> new TaskId(e.getTaskId()));
    }

    @Override
    public void record(UUID key, TaskId taskId, Instant createdAt) {
        keys.save(new IdempotencyKeyEntity(key, taskId.value(), createdAt));
    }
}

