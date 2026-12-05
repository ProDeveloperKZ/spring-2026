package kz.kbtu.tasktracker.project;

import java.util.List;
import java.util.Optional;

public interface ProjectRepository {

    Project save(Project project);

    Optional<Project> findById(long id);

    Optional<Project> findByCodeIgnoreCase(String code);

    List<Project> findAll();

    void deleteById(long id);
}

