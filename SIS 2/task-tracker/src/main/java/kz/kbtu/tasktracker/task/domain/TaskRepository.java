package kz.kbtu.tasktracker.task.domain;

import java.util.Optional;

public interface TaskRepository {

    Task save(Task task);

    Optional<Task> findById(TaskId id);

    long countByProjectId(ProjectId projectId);

    boolean existsActiveTitle(ProjectId projectId, String title, TaskId excludeId);

    void deleteById(TaskId id);
}

