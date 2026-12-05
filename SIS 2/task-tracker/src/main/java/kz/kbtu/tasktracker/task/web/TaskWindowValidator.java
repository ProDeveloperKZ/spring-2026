package kz.kbtu.tasktracker.task.web;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class TaskWindowValidator implements ConstraintValidator<ValidTaskWindow, HasTaskWindow> {

    @Override
    public boolean isValid(HasTaskWindow value, ConstraintValidatorContext context) {
        if (value == null || value.startAt() == null || value.dueAt() == null) {
            return true;
        }
        return value.dueAt().isAfter(value.startAt());
    }
}

