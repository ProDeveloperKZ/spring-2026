package kz.kbtu.tasktracker.task.infra;

import java.util.LinkedHashSet;

import kz.kbtu.tasktracker.task.domain.ProjectId;
import kz.kbtu.tasktracker.task.domain.Task;
import kz.kbtu.tasktracker.task.domain.TaskId;
import kz.kbtu.tasktracker.task.domain.TaskWindow;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

// Converts between Task and TaskEntity (MapStruct)
@Mapper
public interface TaskEntityMapper {

    @Mapping(target = "id", source = "id.value")
    @Mapping(target = "projectId", source = "projectId.value")
    @Mapping(target = "labels", expression = "java(new java.util.LinkedHashSet<>(task.getLabels()))")
    TaskEntity toEntity(Task task);

    // Written by hand because Task has no setters
    default Task toDomain(TaskEntity e) {
        return Task.restore(
                new TaskId(e.getId()),
                new ProjectId(e.getProjectId()),
                e.getTitle(),
                e.getDescription(),
                e.getPriority(),
                e.getStatus(),
                e.getAssignee(),
                new TaskWindow(e.getWindow().startAt(), e.getWindow().dueAt()),
                new LinkedHashSet<>(e.getLabels()),
                e.getCreatedAt(),
                e.getUpdatedAt(),
                e.getVersion());
    }
}
