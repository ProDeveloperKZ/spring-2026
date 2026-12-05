package kz.kbtu.tasktracker.task;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import org.springframework.stereotype.Repository;

@Repository
public class InMemoryIdempotencyStore implements IdempotencyStore {

    private final ConcurrentHashMap<UUID, TaskResponse> store = new ConcurrentHashMap<>();

    @Override
    public TaskResponse computeIfAbsent(UUID key, Supplier<TaskResponse> creator) {
        return store.computeIfAbsent(key, ignored -> creator.get());
    }
}

