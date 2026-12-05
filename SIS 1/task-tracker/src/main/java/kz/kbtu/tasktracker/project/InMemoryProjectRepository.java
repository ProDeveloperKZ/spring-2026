package kz.kbtu.tasktracker.project;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.stereotype.Repository;

@Repository
public class InMemoryProjectRepository implements ProjectRepository {

    private final ConcurrentHashMap<Long, Project> store = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong(0);

    @Override
    public Project save(Project project) {
        Project toStore = project.id() == null
                ? project.withId(sequence.incrementAndGet())
                : project;
        store.put(toStore.id(), toStore);
        return toStore;
    }

    @Override
    public Optional<Project> findById(long id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public Optional<Project> findByCodeIgnoreCase(String code) {
        return store.values().stream()
                .filter(p -> p.code().equalsIgnoreCase(code))
                .findFirst();
    }

    @Override
    public List<Project> findAll() {
        return store.values().stream()
                .sorted(Comparator.comparingLong(Project::id))
                .toList();
    }

    @Override
    public void deleteById(long id) {
        store.remove(id);
    }
}

