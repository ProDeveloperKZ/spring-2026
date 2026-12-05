package kz.kbtu.tasktracker.project;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

// REST endpoints for projects
@RestController
@RequestMapping("/api/v1/projects")
class ProjectController {

    private final ProjectService projects;

    ProjectController(ProjectService projects) {
        this.projects = projects;
    }

    @GetMapping
    List<ProjectResponse> list() {
        return projects.list();
    }

    @GetMapping("/{id}")
    ProjectResponse get(@PathVariable @Positive long id) {
        return projects.get(id);
    }

    // returns 201 + Location header
    @PostMapping
    ResponseEntity<ProjectResponse> create(
            @Valid @RequestBody CreateProjectRequest request,
            UriComponentsBuilder uri) {
        ProjectResponse created = projects.create(request);
        URI location = uri.path("/api/v1/projects/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    ProjectResponse update(
            @PathVariable @Positive long id,
            @Valid @RequestBody UpdateProjectRequest request) {
        return projects.update(id, request);
    }

    // returns 204 if deleted, 409 if project still has tasks
    @DeleteMapping("/{id}")
    ResponseEntity<Void> delete(@PathVariable @Positive long id) {
        projects.delete(id);
        return ResponseEntity.noContent().build();
    }
}

