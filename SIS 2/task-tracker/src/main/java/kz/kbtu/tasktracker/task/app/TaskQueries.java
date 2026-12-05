package kz.kbtu.tasktracker.task.app;

import java.util.List;

import kz.kbtu.tasktracker.task.domain.TaskPriority;
import kz.kbtu.tasktracker.task.domain.TaskStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface TaskQueries {

    Page<TaskSummary> page(Long projectId, TaskStatus status, TaskPriority priority, Pageable pageable);

    List<TaskSummary> listNaive(long projectId);

    List<TaskSummary> listWithEntityGraph(long projectId);

    List<TaskSummary> listProjection(long projectId);
}

