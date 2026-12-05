package kz.kbtu.tasktracker.project;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import kz.kbtu.tasktracker.common.ApiErrorHandler;
import kz.kbtu.tasktracker.common.ConflictException;
import kz.kbtu.tasktracker.common.NotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ProjectController.class)
@Import(ApiErrorHandler.class)
class ProjectControllerTest {

    @Autowired MockMvc mvc;
    @MockBean ProjectService service;

    @Test
    void createsAndListsProjects() throws Exception {
        var created = new ProjectResponse(10L, "SIS2", "SIS 2 Project", "Layered", Instant.parse("2027-01-10T09:00:00Z"));
        given(service.create(any())).willReturn(created);
        given(service.list()).willReturn(List.of(created));

        mvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "code": "SIS2", "name": "SIS 2 Project", "description": "Layered" }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/v1/projects/10")))
                .andExpect(jsonPath("$.code").value("SIS2"));

        mvc.perform(get("/api/v1/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("SIS2"));
    }

    @Test
    void returnsProblemDetailOnValidationNotFoundAndConflict() throws Exception {
        mvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "code": "1bad", "name": "X" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://tasktracker.kbtu.kz/errors/validation"));

        given(service.get(999L)).willThrow(new NotFoundException("Project", 999));
        mvc.perform(get("/api/v1/projects/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("https://tasktracker.kbtu.kz/errors/not-found"));

        willThrow(new ConflictException("Project 1 still has tasks")).given(service).delete(1L);
        mvc.perform(delete("/api/v1/projects/1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("https://tasktracker.kbtu.kz/errors/conflict"));
    }
}

