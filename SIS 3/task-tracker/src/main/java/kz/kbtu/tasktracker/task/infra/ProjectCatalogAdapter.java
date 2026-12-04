package kz.kbtu.tasktracker.task.infra;

import java.util.Optional;

import kz.kbtu.tasktracker.project.ProjectRepository;
import kz.kbtu.tasktracker.task.app.ProjectCatalog;
import kz.kbtu.tasktracker.task.domain.ProjectId;
import kz.kbtu.tasktracker.task.domain.ProjectSnapshot;
import org.springframework.stereotype.Component;

/** Anti-corruption adapter translating the project bounded context into Task's ProjectSnapshot. */
@Component
class ProjectCatalogAdapter implements ProjectCatalog {

    private final ProjectRepository projects;

    ProjectCatalogAdapter(ProjectRepository projects) {
        this.projects = projects;
    }

    @Override
    public Optional<ProjectSnapshot> find(ProjectId id) {
        return projects.findById(id.value())
                .map(p -> new ProjectSnapshot(new ProjectId(p.getId()), p.getCode(), p.getName()));
    }
}
