package kz.kbtu.tasktracker.project;

import org.mapstruct.Mapper;

@Mapper
public interface ProjectApiMapper {

    ProjectResponse toResponse(ProjectEntity entity);
}

