package kz.kbtu.tasktracker.task.app;

import java.util.Optional;

import kz.kbtu.tasktracker.task.domain.ProjectId;
import kz.kbtu.tasktracker.task.domain.ProjectSnapshot;

public interface ProjectCatalog {

    Optional<ProjectSnapshot> find(ProjectId id);
}

