package kz.kbtu.tasktracker.task.web;

import java.net.URI;
import java.util.UUID;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import kz.kbtu.tasktracker.task.app.TaskQueries;
import kz.kbtu.tasktracker.task.app.TaskResult;
import kz.kbtu.tasktracker.task.app.TaskService;
import kz.kbtu.tasktracker.task.app.TaskSummary;
import kz.kbtu.tasktracker.task.domain.TaskId;
import kz.kbtu.tasktracker.task.domain.TaskPriority;
import kz.kbtu.tasktracker.task.domain.TaskStatus;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ProblemDetail;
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

@Tag(name = "Tasks", description = "Task lifecycle CRUD, filtering, paging and domain event publication")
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

    @Operation(summary = "List tasks with optional filters, pagination and sorting")
    @ApiResponse(responseCode = "200", description = "Page of task summaries returned")
    @ApiResponse(responseCode = "400", description = "Invalid filter or sort field",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping
    Page<TaskSummary> list(
            @Parameter(example = "1") @RequestParam(required = false) @Positive Long projectId,
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) TaskPriority priority,
            @ParameterObject Pageable pageable) {
        return queries.page(projectId, status, priority, pageable);
    }

    @Operation(summary = "Get a single task by id")
    @ApiResponse(responseCode = "200", description = "Task found")
    @ApiResponse(responseCode = "404", description = "Task not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/{id}")
    TaskResponse get(@Parameter(example = "100001") @PathVariable @Positive long id) {
        return mapper.toResponse(tasks.get(new TaskId(id)));
    }

    @Operation(summary = "Create a new task (supports optional Idempotency-Key header)")
    @ApiResponse(responseCode = "201", description = "Task created with Location header; publishes TaskCreated event to Kafka")
    @ApiResponse(responseCode = "400", description = "Validation error",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Project not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Duplicate title or project task limit exceeded",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping
    ResponseEntity<TaskResponse> create(
            @Parameter(description = "Optional UUID for idempotent retries")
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

    @Operation(summary = "Replace editable details of an active task")
    @ApiResponse(responseCode = "200", description = "Task updated")
    @ApiResponse(responseCode = "400", description = "Validation error",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Task not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Task is in terminal state or title conflicts",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @PutMapping("/{id}")
    TaskResponse update(
            @Parameter(example = "100001") @PathVariable @Positive long id,
            @Valid @RequestBody UpdateTaskRequest request) {
        return mapper.toResponse(tasks.update(new TaskId(id), mapper.toUpdateCommand(request)));
    }

    @Operation(summary = "Transition task status (TODO -> IN_PROGRESS -> DONE / CANCELLED)")
    @ApiResponse(responseCode = "200", description = "Status updated; publishes TaskStatusChanged event to Kafka")
    @ApiResponse(responseCode = "404", description = "Task not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Invalid status transition",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @PatchMapping("/{id}/status")
    TaskResponse changeStatus(
            @Parameter(example = "100001") @PathVariable @Positive long id,
            @Valid @RequestBody ChangeTaskStatusRequest request) {
        return mapper.toResponse(tasks.changeStatus(new TaskId(id), request.status()));
    }

    @Operation(summary = "Add a normalized label to an active task (max 5 labels)")
    @ApiResponse(responseCode = "200", description = "Label added")
    @ApiResponse(responseCode = "400", description = "Validation error",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Task not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Label limit exceeded or task not editable",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/{id}/labels")
    TaskResponse addLabel(
            @Parameter(example = "100001") @PathVariable @Positive long id,
            @Valid @RequestBody AddLabelRequest request) {
        return mapper.toResponse(tasks.addLabel(new TaskId(id), request.label()));
    }

    @Operation(summary = "Delete a task")
    @ApiResponse(responseCode = "204", description = "Task deleted")
    @ApiResponse(responseCode = "404", description = "Task not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @DeleteMapping("/{id}")
    ResponseEntity<Void> delete(@Parameter(example = "100001") @PathVariable @Positive long id) {
        tasks.delete(new TaskId(id));
        return ResponseEntity.noContent().build();
    }
}

