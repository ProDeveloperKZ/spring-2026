package kz.kbtu.tasktracker.project;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

import kz.kbtu.tasktracker.common.ConflictException;
import kz.kbtu.tasktracker.common.NotFoundException;
import kz.kbtu.tasktracker.task.TaskRepository;
import org.springframework.stereotype.Service;

// business rules for projects
@Service
public class ProjectService {

    private final ProjectRepository projects;
    private final TaskRepository tasks;
    private final Clock clock;

    public ProjectService(ProjectRepository projects, TaskRepository tasks, Clock clock) {
        this.projects = projects;
        this.tasks = tasks;
        this.clock = clock;
    }

    public List<ProjectResponse> list() {
        return projects.findAll().stream()
                .map(ProjectResponse::from)
                .toList();
    }

    public ProjectResponse get(long id) {
        Project project = projects.findById(id)
                .orElseThrow(() -> new NotFoundException("Project", id));
        return ProjectResponse.from(project);
    }

    public ProjectResponse create(CreateProjectRequest req) {
        String normalizedCode = req.code().trim().toUpperCase(Locale.ROOT);
        // block duplicate project codes (409)
        projects.findByCodeIgnoreCase(normalizedCode).ifPresent(existing -> {
            throw new ConflictException("Project with code '" + normalizedCode + "' already exists");
        });
        Project saved = projects.save(new Project(
                null,
                normalizedCode,
                req.name().trim(),
                req.description(),
                Instant.now(clock)));
        return ProjectResponse.from(saved);
    }

    public ProjectResponse update(long id, UpdateProjectRequest req) {
        Project existing = projects.findById(id)
                .orElseThrow(() -> new NotFoundException("Project", id));
        String normalizedCode = req.code().trim().toUpperCase(Locale.ROOT);
        projects.findByCodeIgnoreCase(normalizedCode)
                .filter(other -> !other.id().equals(id))
                .ifPresent(other -> {
                    throw new ConflictException("Project with code '" + normalizedCode + "' already exists");
                });
        Project saved = projects.save(existing.updated(
                normalizedCode,
                req.name().trim(),
                req.description()));
        return ProjectResponse.from(saved);
    }

    public void delete(long id) {
        projects.findById(id)
                .orElseThrow(() -> new NotFoundException("Project", id));
        // cannot delete project while it has tasks (409)
        if (tasks.countByProjectId(id) > 0) {
            throw new ConflictException("Project " + id + " cannot be deleted while it still has tasks");
        }
        projects.deleteById(id);
    }
}

