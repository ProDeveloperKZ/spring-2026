package kz.kbtu.tasktracker;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import kz.kbtu.tasktracker.config.TaskTrackerProperties;
import kz.kbtu.tasktracker.notify.TaskNotifier;
import kz.kbtu.tasktracker.notify.WebhookTaskNotificationSender;
import kz.kbtu.tasktracker.project.CreateProjectRequest;
import kz.kbtu.tasktracker.project.ProjectResponse;
import kz.kbtu.tasktracker.project.ProjectService;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class TaskTrackerApplicationTests {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired TaskTrackerProperties properties;
    @Autowired TaskNotifier notifier;
    @Autowired ApplicationContext context;
    @Autowired ProjectService projectService;
    @Autowired CacheManager cacheManager;
    @Autowired MockMvc mvc;

    @Test
    void contextLoadsWithPostgreSqlFlywayAndTestProfileConfig() {
        assertThat(properties.workspaceName()).isEqualTo("KBTU Task Tracker (test)");
        assertThat(properties.maxTasksPerProject()).isEqualTo(10);
        assertThat(notifier.activeChannels()).containsExactly("log");
        assertThat(context.getBeansOfType(WebhookTaskNotificationSender.class)).isEmpty();
    }

    @Test
    void projectServiceIsAopProxiedAndBackedByBoundedCaffeineCacheWithEviction() {
        assertThat(AopUtils.isAopProxy(projectService)).isTrue();

        Cache projectsCache = cacheManager.getCache("projects");
        assertThat(projectsCache).isInstanceOf(CaffeineCache.class);
        projectsCache.clear();

        var first = projectService.list();
        assertThat(first).hasSizeGreaterThanOrEqualTo(2);
        assertThat(((CaffeineCache) projectsCache).getNativeCache().estimatedSize()).isGreaterThanOrEqualTo(1);

        // Creating a project evicts the "projects" cache so subsequent reads see the new entry
        ProjectResponse added = projectService.create(new CreateProjectRequest("CACHE1", "Cached Test", null));
        try {
            assertThat(((CaffeineCache) projectsCache).getNativeCache().asMap()).isEmpty();
            assertThat(projectService.list()).extracting(ProjectResponse::code).contains("CACHE1");
        } finally {
            projectService.delete(added.id());
        }
    }

    @Test
    void exposesOpenApiV1SpecificationDocumentingAllEndpoints() throws Exception {
        mvc.perform(get("/v3/api-docs/v1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Task Tracker API"))
                .andExpect(content().string(containsString("/api/v1/projects")))
                .andExpect(content().string(containsString("/api/v1/tasks")))
                .andExpect(content().string(containsString("/api/v1/assignees/{username}")))
                .andExpect(content().string(containsString("/api/v1/audit-events")))
                .andExpect(content().string(containsString("/api/v1/events/poison")));
    }
}
