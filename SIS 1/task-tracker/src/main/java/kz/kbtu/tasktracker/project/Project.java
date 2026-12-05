package kz.kbtu.tasktracker.project;

import java.time.Instant;
import java.util.Objects;

public record Project(
        Long id,
        String code,
        String name,
        String description,
        Instant createdAt) {

    public Project {
        Objects.requireNonNull(code, "code must not be null");
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");
    }

    public Project withId(Long newId) {
        return new Project(newId, code, name, description, createdAt);
    }

    public Project updated(String newCode, String newName, String newDescription) {
        return new Project(id, newCode, newName, newDescription, createdAt);
    }
}

