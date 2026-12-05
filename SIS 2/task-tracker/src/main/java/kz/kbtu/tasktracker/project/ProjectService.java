package kz.kbtu.tasktracker.project;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

import kz.kbtu.tasktracker.common.ConflictException;
import kz.kbtu.tasktracker.common.NotFoundException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProjectService {

    private final ProjectRepository projects;
    private final ProjectTaskCounter taskCounter;
    private final ProjectApiMapper mapper;
    private final Clock clock;

    public ProjectService(ProjectRepository projects,
                          ProjectTaskCounter taskCounter,
                          ProjectApiMapper mapper,
                          Clock clock) {
        this.projects = projects;
        this.taskCounter = taskCounter;
        this.mapper = mapper;
        this.clock = clock;
    }

    public List<ProjectResponse> list() {
        return projects.findAll(Sort.by("id")).stream()
                .map(mapper::toResponse)
                .toList();
    }

    public ProjectResponse get(long id) {
        ProjectEntity project = projects.findById(id)
                .orElseThrow(() -> new NotFoundException("Project", id));
        return mapper.toResponse(project);
    }

    @Transactional
    public ProjectResponse create(CreateProjectRequest req) {
        String normalizedCode = req.code().trim().toUpperCase(Locale.ROOT);
        projects.findByCodeIgnoreCase(normalizedCode).ifPresent(existing -> {
            throw new ConflictException("Project with code '" + normalizedCode + "' already exists");
        });
        ProjectEntity saved = projects.save(new ProjectEntity(
                normalizedCode,
                req.name().trim(),
                req.description(),
                Instant.now(clock)));
        return mapper.toResponse(saved);
    }

    @Transactional
    public ProjectResponse update(long id, UpdateProjectRequest req) {
        ProjectEntity existing = projects.findById(id)
                .orElseThrow(() -> new NotFoundException("Project", id));
        String normalizedCode = req.code().trim().toUpperCase(Locale.ROOT);
        if (projects.existsByCodeIgnoreCaseAndIdNot(normalizedCode, id)) {
            throw new ConflictException("Project with code '" + normalizedCode + "' already exists");
        }
        existing.update(normalizedCode, req.name().trim(), req.description());
        return mapper.toResponse(projects.save(existing));
    }

    @Transactional
    public void delete(long id) {
        ProjectEntity existing = projects.findById(id)
                .orElseThrow(() -> new NotFoundException("Project", id));
        if (taskCounter.countTasksInProject(id) > 0) {
            throw new ConflictException("Project " + id + " cannot be deleted while it still has tasks");
        }
        projects.delete(existing);
    }
}

