package kz.kbtu.tasktracker;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class TaskApiIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;

    @Test
    void fullCrudLifecycleWithLocationAndStatusCodes() throws Exception {
        String projectJson = mvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "code": "KBTU", "name": "Spring Course", "description": "SIS 1" }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/v1/projects/")))
                .andExpect(jsonPath("$.code").value("KBTU"))
                .andReturn().getResponse().getContentAsString();
        long projectId = objectMapper.readTree(projectJson).get("id").asLong();

        String taskJson = mvc.perform(post("/api/v1/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", "11111111-2222-3333-4444-555555555555")
                        .content("""
                                {
                                  "projectId": %d,
                                  "title": "Build REST API",
                                  "priority": "HIGH",
                                  "startAt": "2027-01-10T09:00:00Z",
                                  "dueAt": "2027-01-12T09:00:00Z"
                                }
                                """.formatted(projectId)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/v1/tasks/")))
                .andExpect(jsonPath("$.status").value("TODO"))
                .andExpect(jsonPath("$.projectCode").value("KBTU"))
                .andReturn().getResponse().getContentAsString();
        JsonNode created = objectMapper.readTree(taskJson);
        long taskId = created.get("id").asLong();

        // Retry with same Idempotency-Key returns same task
        mvc.perform(post("/api/v1/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", "11111111-2222-3333-4444-555555555555")
                        .content("""
                                {
                                  "projectId": %d,
                                  "title": "Build REST API",
                                  "priority": "HIGH",
                                  "startAt": "2027-01-10T09:00:00Z",
                                  "dueAt": "2027-01-12T09:00:00Z"
                                }
                                """.formatted(projectId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(taskId));

        // Update via PUT
        mvc.perform(put("/api/v1/tasks/{id}", taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Build REST API v1",
                                  "description": "Updated",
                                  "priority": "CRITICAL",
                                  "assignee": "rassul",
                                  "startAt": "2027-01-10T09:00:00Z",
                                  "dueAt": "2027-01-15T09:00:00Z"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Build REST API v1"))
                .andExpect(jsonPath("$.priority").value("CRITICAL"));

        // Transition status
        mvc.perform(patch("/api/v1/tasks/{id}/status", taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "IN_PROGRESS" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        // Delete task -> 204
        mvc.perform(delete("/api/v1/tasks/{id}", taskId))
                .andExpect(status().isNoContent());

        // Delete now-empty project -> 204
        mvc.perform(delete("/api/v1/projects/{id}", projectId))
                .andExpect(status().isNoContent());
    }

    @Test
    void returnsProblemDetailForValidationAndErrorCases() throws Exception {
        // 400: empty body
        mvc.perform(post("/api/v1/tasks").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://tasktracker.kbtu.kz/errors/malformed-json"))
                .andExpect(jsonPath("$.status").value(400));

        // 400: invalid fields
        mvc.perform(post("/api/v1/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "projectId": -1, "title": "a", "priority": null }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://tasktracker.kbtu.kz/errors/validation"))
                .andExpect(jsonPath("$.errors", hasSize(greaterThanOrEqualTo(3))));

        // 400: custom @ValidTaskWindow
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

        // 400: wrong type in path
        mvc.perform(get("/api/v1/tasks/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://tasktracker.kbtu.kz/errors/type-mismatch"));

        // 400: @Positive on path variable
        mvc.perform(get("/api/v1/tasks/-5"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://tasktracker.kbtu.kz/errors/validation"));

        // 404: non-existent id
        mvc.perform(get("/api/v1/tasks/99999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://tasktracker.kbtu.kz/errors/not-found"));

        // 409: duplicate project code
        mvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "code": "DUP", "name": "First" }
                                """))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "code": "DUP", "name": "Second" }
                                """))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://tasktracker.kbtu.kz/errors/conflict"));

        // 406: wrong Accept header
        mvc.perform(get("/api/v1/tasks").accept(MediaType.APPLICATION_XML))
                .andExpect(status().isNotAcceptable());
    }
}
