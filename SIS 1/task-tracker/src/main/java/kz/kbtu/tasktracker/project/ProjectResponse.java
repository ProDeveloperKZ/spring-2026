package kz.kbtu.tasktracker.project;

import java.time.Instant;

public record ProjectResponse(
        long id,
        String code,
        String name,
        String description,
        Instant createdAt) {

    public static ProjectResponse from(Project project) {
        return new ProjectResponse(
                project.id(),
                project.code(),
                project.name(),
                project.description(),
                project.createdAt());
    }
}

