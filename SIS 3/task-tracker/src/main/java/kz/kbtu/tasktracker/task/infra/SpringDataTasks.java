package kz.kbtu.tasktracker.task.infra;

import java.util.List;
import java.util.Optional;

import kz.kbtu.tasktracker.task.app.TaskSummary;
import kz.kbtu.tasktracker.task.domain.TaskPriority;
import kz.kbtu.tasktracker.task.domain.TaskStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataTasks extends JpaRepository<TaskEntity, Long> {

    /** Derived query (Practice 4). */
    long countByProjectId(long projectId);

    /** Derived query without fetch plan — touching labels triggers N+1 (demonstrated in TaskPersistenceTest). */
    List<TaskEntity> findByProjectIdOrderByIdAsc(long projectId);

    /** EntityGraph loads labels in one SQL query instead of 1 + N. */
    @EntityGraph(attributePaths = "labels")
    @Query("select t from TaskEntity t where t.projectId = :projectId order by t.id asc")
    List<TaskEntity> findByProjectIdWithLabels(@Param("projectId") long projectId);

    @EntityGraph(attributePaths = "labels")
    @Query("select t from TaskEntity t where t.id = :id")
    Optional<TaskEntity> findByIdWithLabels(@Param("id") long id);

    @Query("""
            select count(t) > 0
            from TaskEntity t
            where t.projectId = :projectId
              and lower(t.title) = lower(:title)
              and t.status not in (kz.kbtu.tasktracker.task.domain.TaskStatus.DONE,
                                   kz.kbtu.tasktracker.task.domain.TaskStatus.CANCELLED)
              and (:excludeId is null or t.id <> :excludeId)
            """)
    boolean existsActiveTitle(
            @Param("projectId") long projectId,
            @Param("title") String title,
            @Param("excludeId") Long excludeId);

    /** Aggregated projection in a single SQL query (no entities, no N+1). */
    @Query("""
            select new kz.kbtu.tasktracker.task.app.TaskSummary(
                t.id, t.projectId, p.code, t.title, t.priority, t.status,
                t.assignee, t.window.dueAt, count(l))
            from TaskEntity t
            join ProjectEntity p on p.id = t.projectId
            left join t.labels l
            where t.projectId = :projectId
            group by t.id, t.projectId, p.code, t.title, t.priority, t.status, t.assignee, t.window.dueAt
            order by t.id asc
            """)
    List<TaskSummary> findSummariesByProject(@Param("projectId") long projectId);

    /** Paged and filterable projection query (Practice 4 + SIS 2). */
    @Query(
            value = """
                    select new kz.kbtu.tasktracker.task.app.TaskSummary(
                        t.id, t.projectId, p.code, t.title, t.priority, t.status,
                        t.assignee, t.window.dueAt, count(l))
                    from TaskEntity t
                    join ProjectEntity p on p.id = t.projectId
                    left join t.labels l
                    where (:projectId is null or t.projectId = :projectId)
                      and (:status is null or t.status = :status)
                      and (:priority is null or t.priority = :priority)
                    group by t.id, t.projectId, p.code, t.title, t.priority, t.status, t.assignee, t.window.dueAt
                    """,
            countQuery = """
                    select count(t)
                    from TaskEntity t
                    where (:projectId is null or t.projectId = :projectId)
                      and (:status is null or t.status = :status)
                      and (:priority is null or t.priority = :priority)
                    """)
    Page<TaskSummary> findSummaries(
            @Param("projectId") Long projectId,
            @Param("status") TaskStatus status,
            @Param("priority") TaskPriority priority,
            Pageable pageable);
}
