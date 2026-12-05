package kz.kbtu.tasktracker.task;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.stereotype.Repository;

// simple in-memory storage for SIS 1 (resets on restart)
@Repository
public class InMemoryTaskRepository implements TaskRepository {

    private final ConcurrentHashMap<Long, Task> store = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong(0);

    @Override
    public Task save(Task task) {
        Task toStore = task.getId() == null
                ? task.withId(sequence.incrementAndGet())
                : task;
        store.put(toStore.getId(), toStore);
        return toStore;
    }

    @Override
    public Optional<Task> findById(long id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<Task> findAll() {
        return store.values().stream()
                .sorted(Comparator.comparingLong(Task::getId))
                .toList();
    }

    @Override
    public long countByProjectId(long projectId) {
        return store.values().stream()
                .filter(t -> t.getProjectId() == projectId)
                .count();
    }

    @Override
    public boolean existsActiveByProjectIdAndTitleIgnoreCase(long projectId, String title, Long excludeTaskId) {
        return store.values().stream()
                .filter(t -> t.getProjectId() == projectId)
                .filter(t -> !t.getStatus().isTerminal())
                .filter(t -> !Objects.equals(t.getId(), excludeTaskId))
                .anyMatch(t -> t.getTitle().equalsIgnoreCase(title));
    }

    @Override
    public void deleteById(long id) {
        store.remove(id);
    }
}

