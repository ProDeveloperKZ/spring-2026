package kz.kbtu.tasktracker.task;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

// custom validator for @ValidTaskWindow
public class TaskWindowValidator implements ConstraintValidator<ValidTaskWindow, HasTaskWindow> {

    @Override
    public boolean isValid(HasTaskWindow value, ConstraintValidatorContext context) {
        if (value == null || value.startAt() == null || value.dueAt() == null) {
            return true;
        }
        // deadline must be later than start time
        return value.dueAt().isAfter(value.startAt());
    }
}

