package kz.kbtu.tasktracker.task.domain;

import java.util.Objects;

public record ProjectSnapshot(ProjectId id, String code, String name) {

    public ProjectSnapshot {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(code, "code must not be null");
        Objects.requireNonNull(name, "name must not be null");
    }
}

