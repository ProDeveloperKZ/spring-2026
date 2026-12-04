package kz.kbtu.tasktracker.project;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import kz.kbtu.tasktracker.common.ConflictException;
import kz.kbtu.tasktracker.common.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Unit tests for ProjectService with Mockito — no Spring context. */
@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

    private static final Instant NOW = Instant.parse("2027-01-10T09:00:00Z");

    @Mock ProjectRepository projects;
    @Mock ProjectTaskCounter taskCounter;
    @Captor ArgumentCaptor<ProjectEntity> savedProject;

    private ProjectService service;

    @BeforeEach
    void setUp() {
        service = new ProjectService(projects, taskCounter, new ProjectApiMapperImpl(), Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void createsProjectWithUppercasedCode() {
        given(projects.findByCodeIgnoreCase("KBTU")).willReturn(Optional.empty());
        given(projects.save(any())).willAnswer(inv -> {
            ProjectEntity e = inv.getArgument(0);
            e.setId(1L);
            return e;
        });

        ProjectResponse created = service.create(new CreateProjectRequest("kbtu", "KBTU", "Course project"));

        then(projects).should().save(savedProject.capture());
        assertThat(savedProject.getValue().getCode()).isEqualTo("KBTU");
        assertThat(created.id()).isEqualTo(1L);
        assertThat(created.code()).isEqualTo("KBTU");
    }

    @Test
    void rejectsDuplicateProjectCode() {
        given(projects.findByCodeIgnoreCase("KBTU"))
                .willReturn(Optional.of(new ProjectEntity("KBTU", "Existing", null, NOW)));

        assertThatThrownBy(() -> service.create(new CreateProjectRequest("kbtu", "Another", null)))
                .isInstanceOf(ConflictException.class);
        then(projects).should(never()).save(any());
    }

    @Test
    void rejectsDeletingProjectWithExistingTasks() {
        var entity = new ProjectEntity("SIS2", "SIS 2", null, NOW);
        entity.setId(5L);
        given(projects.findById(5L)).willReturn(Optional.of(entity));
        given(taskCounter.countTasksInProject(5L)).willReturn(2L);

        assertThatThrownBy(() -> service.delete(5L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("still has tasks");
        then(projects).should(never()).delete(any());
    }

    @Test
    void throwsNotFoundForUnknownProject() {
        given(projects.findById(999L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(999L))
                .isInstanceOf(NotFoundException.class);
    }
}
