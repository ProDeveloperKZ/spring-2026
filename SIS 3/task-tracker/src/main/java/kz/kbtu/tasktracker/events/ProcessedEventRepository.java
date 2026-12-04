package kz.kbtu.tasktracker.events;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Atomic deduplication store using PostgreSQL ON CONFLICT DO NOTHING (Week 11 slide 26). */
@Repository
public class ProcessedEventRepository {

    private final JdbcTemplate jdbc;

    public ProcessedEventRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public boolean markIfNew(UUID eventId, String topic, Instant processedAt) {
        int inserted = jdbc.update(
                "INSERT INTO processed_events (event_id, topic, processed_at) VALUES (?, ?, ?) ON CONFLICT (event_id) DO NOTHING",
                eventId, topic, Timestamp.from(processedAt));
        return inserted == 1;
    }
}
