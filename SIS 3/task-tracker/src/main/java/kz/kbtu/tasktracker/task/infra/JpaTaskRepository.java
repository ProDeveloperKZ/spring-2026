package kz.kbtu.tasktracker.task.infra;

import java.util.Optional;

import kz.kbtu.tasktracker.project.ProjectTaskCounter;
import kz.kbtu.tasktracker.task.domain.ProjectId;
import kz.kbtu.tasktracker.task.domain.Task;
import kz.kbtu.tasktracker.task.domain.TaskId;
import kz.kbtu.tasktracker.task.domain.TaskRepository;
import org.springframework.stereotype.Repository;

@Repository
class JpaTaskRepository implements TaskRepository, ProjectTaskCounter {

    private final SpringDataTasks jpa;
    private final TaskEntityMapper mapper;

    JpaTaskRepository(SpringDataTasks jpa, TaskEntityMapper mapper) {
        this.jpa = jpa;
        this.mapper = mapper;
    }

    @Override
    public Task save(Task task) {
        TaskEntity saved = jpa.save(mapper.toEntity(task));
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<Task> findById(TaskId id) {
        return jpa.findByIdWithLabels(id.value()).map(mapper::toDomain);
    }

    @Override
    public long countByProjectId(ProjectId projectId) {
        return jpa.countByProjectId(projectId.value());
    }

    @Override
    public long countTasksInProject(long projectId) {
        return jpa.countByProjectId(projectId);
    }

    @Override
    public boolean existsActiveTitle(ProjectId projectId, String title, TaskId excludeId) {
        return jpa.existsActiveTitle(projectId.value(), title, excludeId != null ? excludeId.value() : null);
    }

    @Override
    public void deleteById(TaskId id) {
        jpa.deleteById(id.value());
    }
}

