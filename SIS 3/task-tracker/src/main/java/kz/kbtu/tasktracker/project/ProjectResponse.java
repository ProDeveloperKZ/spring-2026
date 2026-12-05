package kz.kbtu.tasktracker.project;

import java.time.Instant;

public record ProjectResponse(
        long id,
        String code,
        String name,
        String description,
        Instant createdAt) {
}

