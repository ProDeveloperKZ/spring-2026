package kz.kbtu.tasktracker.task.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willDoNothing;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import kz.kbtu.tasktracker.common.ApiErrorHandler;
import kz.kbtu.tasktracker.common.NotFoundException;
import kz.kbtu.tasktracker.task.app.TaskQueries;
import kz.kbtu.tasktracker.task.app.TaskResult;
import kz.kbtu.tasktracker.task.app.TaskService;
import kz.kbtu.tasktracker.task.app.TaskSummary;
import kz.kbtu.tasktracker.task.domain.InvalidTaskTransitionException;
import kz.kbtu.tasktracker.task.domain.ProjectId;
import kz.kbtu.tasktracker.task.domain.Task;
import kz.kbtu.tasktracker.task.domain.TaskId;
import kz.kbtu.tasktracker.task.domain.TaskPriority;
import kz.kbtu.tasktracker.task.domain.TaskStatus;
import kz.kbtu.tasktracker.task.domain.TaskWindow;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.web.servlet.MockMvc;

/** Web layer slice test (@WebMvcTest + MockMvc): tests mapping, @Valid, mapper and ProblemDetail errors. */
@WebMvcTest(TaskController.class)
@Import({ApiErrorHandler.class, TaskApiMapperImpl.class})
class TaskControllerTest {

    private static final Instant START = Instant.parse("2027-01-10T09:00:00Z");
    private static final Instant DUE = Instant.parse("2027-01-12T09:00:00Z");

    @Autowired MockMvc mvc;
    @MockBean TaskService service;
    @MockBean TaskQueries queries;

    private static TaskResult sampleResult(long id, TaskStatus status) {
        Task task = Task.restore(
                new TaskId(id), new ProjectId(1), "Build SIS 2", "Layered architecture",
                TaskPriority.HIGH, status, "rassul",
                new TaskWindow(START, DUE), Set.of("sis-2", "jpa"),
                START, START, 0);
        return new TaskResult(task, "KBTU");
    }

    @Test
    void listsTasksPaged() throws Exception {
        var summary = new TaskSummary(1L, 1L, "KBTU", "Build SIS 2",
                TaskPriority.HIGH, TaskStatus.TODO, "rassul", DUE, 2L);
        given(queries.page(eq(1L), eq(TaskStatus.TODO), eq(null), any()))
                .willReturn(new PageImpl<>(List.of(summary), PageRequest.of(0, 10), 1));

        mvc.perform(get("/api/v1/tasks")
                        .param("projectId", "1")
                        .param("status", "TODO")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].projectCode").value("KBTU"))
                .andExpect(jsonPath("$.content[0].labelCount").value(2))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void createsTaskWith201AndLocationHeader() throws Exception {
        given(service.create(any())).willReturn(sampleResult(15, TaskStatus.TODO));

        mvc.perform(post("/api/v1/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "projectId": 1,
                                  "title": "Build SIS 2",
                                  "description": "Layered architecture",
                                  "priority": "HIGH",
                                  "assignee": "rassul",
                                  "startAt": "2027-01-10T09:00:00Z",
                                  "dueAt": "2027-01-12T09:00:00Z",
                                  "labels": ["sis-2", "jpa"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/v1/tasks/15")))
                .andExpect(jsonPath("$.id").value(15))
                .andExpect(jsonPath("$.projectCode").value("KBTU"))
                .andExpect(jsonPath("$.status").value("TODO"))
                .andExpect(jsonPath("$.labels", hasSize(2)));
    }

    @Test
    void updatesTransitionsAndDeletesTask() throws Exception {
        given(service.update(eq(new TaskId(15)), any())).willReturn(sampleResult(15, TaskStatus.TODO));
        given(service.changeStatus(new TaskId(15), TaskStatus.IN_PROGRESS))
                .willReturn(sampleResult(15, TaskStatus.IN_PROGRESS));
        willDoNothing().given(service).delete(new TaskId(15));

        mvc.perform(put("/api/v1/tasks/15")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Build SIS 2",
                                  "priority": "HIGH",
                                  "startAt": "2027-01-10T09:00:00Z",
                                  "dueAt": "2027-01-12T09:00:00Z"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(15));

        mvc.perform(patch("/api/v1/tasks/15/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "IN_PROGRESS" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        mvc.perform(delete("/api/v1/tasks/15"))
                .andExpect(status().isNoContent());
    }

    @Test
    void enforcesUnifiedProblemDetailErrorContract() throws Exception {
        // 400: Bean Validation field errors
        mvc.perform(post("/api/v1/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "projectId": -1, "title": "ab", "priority": null }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://tasktracker.kbtu.kz/errors/validation"))
                .andExpect(jsonPath("$.errors", hasSize(greaterThanOrEqualTo(3))));

        // 400: custom @ValidTaskWindow cross-field rule
        mvc.perform(post("/api/v1/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "projectId": 1,
                                  "title": "Inverted window",
                                  "priority": "MEDIUM",
                                  "startAt": "2027-03-10T10:00:00Z",
                                  "dueAt": "2027-03-09T10:00:00Z"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].message").value("dueAt must be after startAt"));

        // 400: malformed JSON
        mvc.perform(post("/api/v1/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ broken"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("https://tasktracker.kbtu.kz/errors/malformed-json"));

        // 400: type mismatch & @Positive path validation
        mvc.perform(get("/api/v1/tasks/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("https://tasktracker.kbtu.kz/errors/type-mismatch"));
        mvc.perform(get("/api/v1/tasks/-5"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("https://tasktracker.kbtu.kz/errors/validation"));

        // 404: NotFoundException
        given(service.get(new TaskId(999))).willThrow(new NotFoundException("Task", 999));
        mvc.perform(get("/api/v1/tasks/999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://tasktracker.kbtu.kz/errors/not-found"));

        // 409: domain transition rule violation
        given(service.changeStatus(new TaskId(15), TaskStatus.DONE))
                .willThrow(new InvalidTaskTransitionException(new TaskId(15), TaskStatus.TODO, TaskStatus.DONE));
        mvc.perform(patch("/api/v1/tasks/15/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "DONE" }
                                """))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://tasktracker.kbtu.kz/errors/conflict"));

        // 409: optimistic locking failure
        willThrow(new ObjectOptimisticLockingFailureException("TaskEntity", 15L))
                .given(service).addLabel(new TaskId(15), "race");
        mvc.perform(post("/api/v1/tasks/15/labels")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "label": "race" }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Concurrent modification"));

        // 406: wrong Accept header
        given(service.get(new TaskId(15))).willReturn(sampleResult(15, TaskStatus.TODO));
        mvc.perform(get("/api/v1/tasks/15").accept(MediaType.APPLICATION_XML))
                .andExpect(status().isNotAcceptable());
    }
}
