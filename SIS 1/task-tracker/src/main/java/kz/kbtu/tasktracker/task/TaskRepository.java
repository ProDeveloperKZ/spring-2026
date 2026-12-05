package kz.kbtu.tasktracker.task;

import java.util.List;
import java.util.Optional;

public interface TaskRepository {

    Task save(Task task);

    Optional<Task> findById(long id);

    List<Task> findAll();

    long countByProjectId(long projectId);

    boolean existsActiveByProjectIdAndTitleIgnoreCase(long projectId, String title, Long excludeTaskId);

    void deleteById(long id);
}

