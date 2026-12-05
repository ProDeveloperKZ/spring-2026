package kz.kbtu.tasktracker.task.infra;

import java.util.List;
import java.util.Map;

import kz.kbtu.tasktracker.project.ProjectEntity;
import kz.kbtu.tasktracker.project.ProjectRepository;
import kz.kbtu.tasktracker.task.app.TaskQueries;
import kz.kbtu.tasktracker.task.app.TaskSummary;
import kz.kbtu.tasktracker.task.domain.TaskPriority;
import kz.kbtu.tasktracker.task.domain.TaskStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional(readOnly = true)
class JpaTaskQueries implements TaskQueries {

    private static final Map<String, String> SORT_MAPPING = Map.of(
            "id", "id",
            "title", "title",
            "priority", "priority",
            "status", "status",
            "assignee", "assignee",
            "startAt", "window.startAt",
            "dueAt", "window.dueAt",
            "createdAt", "createdAt");

    private final SpringDataTasks tasks;
    private final ProjectRepository projects;

    JpaTaskQueries(SpringDataTasks tasks, ProjectRepository projects) {
        this.tasks = tasks;
        this.projects = projects;
    }

    @Override
    public Page<TaskSummary> page(Long projectId, TaskStatus status, TaskPriority priority, Pageable pageable) {
        return tasks.findSummaries(projectId, status, priority, translateSort(pageable));
    }

    @Override
    public List<TaskSummary> listNaive(long projectId) {
        String code = projects.findById(projectId).map(ProjectEntity::getCode).orElse("UNKNOWN");
        return tasks.findByProjectIdOrderByIdAsc(projectId).stream()
                .map(t -> toSummary(t, code))
                .toList();
    }

    @Override
    public List<TaskSummary> listWithEntityGraph(long projectId) {
        String code = projects.findById(projectId).map(ProjectEntity::getCode).orElse("UNKNOWN");
        return tasks.findByProjectIdWithLabels(projectId).stream()
                .map(t -> toSummary(t, code))
                .toList();
    }

    @Override
    public List<TaskSummary> listProjection(long projectId) {
        return tasks.findSummariesByProject(projectId);
    }

    private static TaskSummary toSummary(TaskEntity t, String projectCode) {
        return new TaskSummary(
                t.getId(),
                t.getProjectId(),
                projectCode,
                t.getTitle(),
                t.getPriority(),
                t.getStatus(),
                t.getAssignee(),
                t.getWindow().dueAt(),
                t.getLabels().size());
    }

    private static Pageable translateSort(Pageable pageable) {
        if (pageable.getSort().isUnsorted()) {
            return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by("id").ascending());
        }
        List<Sort.Order> mapped = pageable.getSort().stream()
                .map(order -> {
                    String mappedProp = SORT_MAPPING.get(order.getProperty());
                    if (mappedProp == null) {
                        throw new IllegalArgumentException("Unsupported sort field: " + order.getProperty());
                    }
                    return order.withProperty(mappedProp);
                })
                .toList();
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by(mapped));
    }
}

