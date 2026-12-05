package kz.kbtu.tasktracker.task.web;

import java.net.URI;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import kz.kbtu.tasktracker.task.app.TaskQueries;
import kz.kbtu.tasktracker.task.app.TaskResult;
import kz.kbtu.tasktracker.task.app.TaskService;
import kz.kbtu.tasktracker.task.app.TaskSummary;
import kz.kbtu.tasktracker.task.domain.TaskId;
import kz.kbtu.tasktracker.task.domain.TaskPriority;
import kz.kbtu.tasktracker.task.domain.TaskStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/tasks")
class TaskController {

    private final TaskService tasks;
    private final TaskQueries queries;
    private final TaskApiMapper mapper;

    TaskController(TaskService tasks, TaskQueries queries, TaskApiMapper mapper) {
        this.tasks = tasks;
        this.queries = queries;
        this.mapper = mapper;
    }

    @GetMapping
    Page<TaskSummary> list(
            @RequestParam(required = false) @Positive Long projectId,
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) TaskPriority priority,
            Pageable pageable) {
        return queries.page(projectId, status, priority, pageable);
    }

    @GetMapping("/{id}")
    TaskResponse get(@PathVariable @Positive long id) {
        return mapper.toResponse(tasks.get(new TaskId(id)));
    }

    @PostMapping
    ResponseEntity<TaskResponse> create(
            @RequestHeader(value = "Idempotency-Key", required = false) UUID idempotencyKey,
            @Valid @RequestBody CreateTaskRequest request,
            UriComponentsBuilder uri) {
        TaskResult created = tasks.create(mapper.toCreateCommand(request, idempotencyKey));
        TaskResponse body = mapper.toResponse(created);
        URI location = uri.path("/api/v1/tasks/{id}")
                .buildAndExpand(body.id())
                .toUri();
        return ResponseEntity.created(location).body(body);
    }

    @PutMapping("/{id}")
    TaskResponse update(
            @PathVariable @Positive long id,
            @Valid @RequestBody UpdateTaskRequest request) {
        return mapper.toResponse(tasks.update(new TaskId(id), mapper.toUpdateCommand(request)));
    }

    @PatchMapping("/{id}/status")
    TaskResponse changeStatus(
            @PathVariable @Positive long id,
            @Valid @RequestBody ChangeTaskStatusRequest request) {
        return mapper.toResponse(tasks.changeStatus(new TaskId(id), request.status()));
    }

    @PostMapping("/{id}/labels")
    TaskResponse addLabel(
            @PathVariable @Positive long id,
            @Valid @RequestBody AddLabelRequest request) {
        return mapper.toResponse(tasks.addLabel(new TaskId(id), request.label()));
    }

    @DeleteMapping("/{id}")
    ResponseEntity<Void> delete(@PathVariable @Positive long id) {
        tasks.delete(new TaskId(id));
        return ResponseEntity.noContent().build();
    }
}

