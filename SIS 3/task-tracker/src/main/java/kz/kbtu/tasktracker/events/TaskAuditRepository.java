package kz.kbtu.tasktracker.events;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskAuditRepository extends JpaRepository<TaskAuditEntry, Long> {

    List<TaskAuditEntry> findAllByOrderByRecordedAtDescIdDesc();

    List<TaskAuditEntry> findByTaskIdOrderByRecordedAtAsc(long taskId);
}

