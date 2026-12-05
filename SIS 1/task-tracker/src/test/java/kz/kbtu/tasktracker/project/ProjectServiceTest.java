package kz.kbtu.tasktracker.project;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import kz.kbtu.tasktracker.common.ConflictException;
import kz.kbtu.tasktracker.common.NotFoundException;
import kz.kbtu.tasktracker.task.InMemoryTaskRepository;
import kz.kbtu.tasktracker.task.Task;
import kz.kbtu.tasktracker.task.TaskPriority;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProjectServiceTest {

    private static final Instant NOW = Instant.parse("2027-01-10T09:00:00Z");

    private InMemoryTaskRepository tasks;
    private ProjectService service;

    @BeforeEach
    void setUp() {
        tasks = new InMemoryTaskRepository();
        service = new ProjectService(new InMemoryProjectRepository(), tasks, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void createsProjectWithUppercasedCode() {
        ProjectResponse created = service.create(new CreateProjectRequest("kbtu", "KBTU", "Course project"));

        assertThat(created.id()).isPositive();
        assertThat(created.code()).isEqualTo("KBTU");
    }

    @Test
    void rejectsDuplicateProjectCodeCaseInsensitively() {
        service.create(new CreateProjectRequest("KBTU", "KBTU", null));

        assertThatThrownBy(() -> service.create(new CreateProjectRequest("kbtu", "Another", null)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void rejectsDeletingProjectWithExistingTasks() {
        ProjectResponse project = service.create(new CreateProjectRequest("SIS1", "SIS 1", null));
        tasks.save(Task.create(project.id(), "Task 1", null, TaskPriority.MEDIUM, null, NOW, NOW.plusSeconds(3600), NOW));

        assertThatThrownBy(() -> service.delete(project.id()))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("still has tasks");
    }

    @Test
    void deletesEmptyProjectAndThrowsNotFoundAfterwards() {
        ProjectResponse project = service.create(new CreateProjectRequest("TEMP", "Temp", null));

        service.delete(project.id());

        assertThatThrownBy(() -> service.get(project.id()))
                .isInstanceOf(NotFoundException.class);
    }
}

