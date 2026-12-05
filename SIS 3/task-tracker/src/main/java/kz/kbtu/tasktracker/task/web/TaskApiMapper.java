package kz.kbtu.tasktracker.task.web;

import java.util.UUID;

import kz.kbtu.tasktracker.task.app.CreateTaskCommand;
import kz.kbtu.tasktracker.task.app.TaskResult;
import kz.kbtu.tasktracker.task.app.UpdateTaskCommand;
import kz.kbtu.tasktracker.task.domain.ProjectId;
import kz.kbtu.tasktracker.task.domain.TaskWindow;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

// Converts between API DTOs and the domain model (MapStruct)
@Mapper
public interface TaskApiMapper {

    @Mapping(target = "id", source = "task.id.value")
    @Mapping(target = "projectId", source = "task.projectId.value")
    @Mapping(target = "projectCode", source = "projectCode")
    @Mapping(target = "title", source = "task.title")
    @Mapping(target = "description", source = "task.description")
    @Mapping(target = "priority", source = "task.priority")
    @Mapping(target = "status", source = "task.status")
    @Mapping(target = "assignee", source = "task.assignee")
    @Mapping(target = "startAt", source = "task.window.startAt")
    @Mapping(target = "dueAt", source = "task.window.dueAt")
    @Mapping(target = "labels", expression = "java(java.util.List.copyOf(result.task().getLabels()))")
    @Mapping(target = "createdAt", source = "task.createdAt")
    @Mapping(target = "updatedAt", source = "task.updatedAt")
    TaskResponse toResponse(TaskResult result);

    default CreateTaskCommand toCreateCommand(CreateTaskRequest r, UUID idempotencyKey) {
        return new CreateTaskCommand(
                new ProjectId(r.projectId()),
                r.title(),
                r.description(),
                r.priority(),
                r.assignee(),
                r.startAt(),
                r.dueAt(),
                r.labels(),
                idempotencyKey);
    }

    default UpdateTaskCommand toUpdateCommand(UpdateTaskRequest r) {
        return new UpdateTaskCommand(
                r.title(),
                r.description(),
                r.priority(),
                r.assignee(),
                new TaskWindow(r.startAt(), r.dueAt()),
                r.labels());
    }
}
