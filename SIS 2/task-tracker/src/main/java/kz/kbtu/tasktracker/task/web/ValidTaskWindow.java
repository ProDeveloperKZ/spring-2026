package kz.kbtu.tasktracker.task.web;

import static java.lang.annotation.ElementType.TYPE;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

@Documented
@Target(TYPE)
@Retention(RUNTIME)
@Constraint(validatedBy = TaskWindowValidator.class)
public @interface ValidTaskWindow {

    String message() default "dueAt must be after startAt";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}

