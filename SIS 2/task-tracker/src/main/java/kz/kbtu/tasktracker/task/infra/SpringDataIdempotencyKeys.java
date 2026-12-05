package kz.kbtu.tasktracker.task.infra;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataIdempotencyKeys extends JpaRepository<IdempotencyKeyEntity, UUID> {
}

