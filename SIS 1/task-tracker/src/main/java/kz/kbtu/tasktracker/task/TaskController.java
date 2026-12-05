package kz.kbtu.tasktracker.task;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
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

// REST endpoints for tasks (thin layer, no business logic)
@RestController
@RequestMapping("/api/v1/tasks")
class TaskController {

    private final TaskService tasks;

    // constructor DI, no @Autowired needed
    TaskController(TaskService tasks) {
        this.tasks = tasks;
    }

    @GetMapping
    List<TaskResponse> list(
            @RequestParam(required = false) @Positive Long projectId,
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) TaskPriority priority) {
        return tasks.list(projectId, status, priority);
    }

    @GetMapping("/{id}")
    TaskResponse get(@PathVariable @Positive long id) {
        return tasks.get(id);
    }

    // creates task, returns 201 + Location header
    @PostMapping
    ResponseEntity<TaskResponse> create(
            @RequestHeader(value = "Idempotency-Key", required = false) UUID idempotencyKey,
            @Valid @RequestBody CreateTaskRequest request,
            UriComponentsBuilder uri) {
        TaskResponse created = tasks.create(request, idempotencyKey);
        URI location = uri.path("/api/v1/tasks/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    TaskResponse update(
            @PathVariable @Positive long id,
            @Valid @RequestBody UpdateTaskRequest request) {
        return tasks.update(id, request);
    }

    // moves task status (TODO -> IN_PROGRESS -> DONE)
    @PatchMapping("/{id}/status")
    TaskResponse changeStatus(
            @PathVariable @Positive long id,
            @Valid @RequestBody ChangeTaskStatusRequest request) {
        return tasks.changeStatus(id, request.status());
    }

    // deletes task, returns 204 No Content
    @DeleteMapping("/{id}")
    ResponseEntity<Void> delete(@PathVariable @Positive long id) {
        tasks.delete(id);
        return ResponseEntity.noContent().build();
    }
}

