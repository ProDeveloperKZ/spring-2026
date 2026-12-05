package kz.kbtu.tasktracker.common;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import kz.kbtu.tasktracker.directory.DirectoryClientException;
import kz.kbtu.tasktracker.directory.DirectoryUnavailableException;
import kz.kbtu.tasktracker.task.domain.InvalidTaskWindowException;
import kz.kbtu.tasktracker.task.domain.TaskException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class ApiErrorHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiErrorHandler.class);
    private static final String ERROR_TYPE_PREFIX = "https://tasktracker.kbtu.kz/errors/";

    public record FieldViolation(String field, String message) {
    }

    @ExceptionHandler(NotFoundException.class)
    ProblemDetail handleNotFound(NotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "not-found", "Resource not found", ex.getMessage());
    }

    @ExceptionHandler(ConflictException.class)
    ProblemDetail handleConflict(ConflictException ex) {
        return problem(HttpStatus.CONFLICT, "conflict", "Resource conflict", ex.getMessage());
    }

    @ExceptionHandler(InvalidTaskWindowException.class)
    ProblemDetail handleInvalidWindow(InvalidTaskWindowException ex) {
        return problem(HttpStatus.BAD_REQUEST, "validation", "Invalid request", ex.getMessage());
    }

    @ExceptionHandler(TaskException.class)
    ProblemDetail handleTaskRule(TaskException ex) {
        return problem(HttpStatus.CONFLICT, "conflict", "Resource conflict", ex.getMessage());
    }

    @ExceptionHandler(DirectoryClientException.class)
    ProblemDetail handleDirectoryClientError(DirectoryClientException ex) {
        return problem(HttpStatus.UNPROCESSABLE_ENTITY, "directory-rejected", "External directory rejected request", ex.getMessage());
    }

    @ExceptionHandler(DirectoryUnavailableException.class)
    ProblemDetail handleDirectoryUnavailable(DirectoryUnavailableException ex) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "directory-unavailable", "External directory unavailable", ex.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail handleBadRequest(IllegalArgumentException ex) {
        return problem(HttpStatus.BAD_REQUEST, "validation", "Invalid request", ex.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail handleDataIntegrity(DataIntegrityViolationException ex) {
        String cause = String.valueOf(ex.getMostSpecificCause().getMessage());
        String detail;
        if (cause.contains("uq_tasks_active_title")) {
            detail = "An active task with this title already exists in the project";
        } else if (cause.contains("projects_code_key")) {
            detail = "A project with this code already exists";
        } else {
            detail = "The change violates a database integrity constraint";
        }
        return problem(HttpStatus.CONFLICT, "conflict", "Resource conflict", detail);
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ProblemDetail handleOptimisticLock(ObjectOptimisticLockingFailureException ex) {
        return problem(
                HttpStatus.CONFLICT,
                "conflict",
                "Concurrent modification",
                "The resource was modified by another request. Reload and try again");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {

        List<FieldViolation> errors = new ArrayList<>();
        ex.getBindingResult().getFieldErrors().forEach(fe ->
                errors.add(new FieldViolation(fe.getField(), fe.getDefaultMessage())));
        ex.getBindingResult().getGlobalErrors().forEach(ge ->
                errors.add(new FieldViolation(ge.getObjectName(), ge.getDefaultMessage())));

        String detail = errors.size() == 1
                ? "1 field is invalid"
                : errors.size() + " fields are invalid";
        ProblemDetail pd = problem(HttpStatus.BAD_REQUEST, "validation", "Invalid request", detail);
        pd.setProperty("errors", errors);
        return ResponseEntity.badRequest().headers(headers).body(pd);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {

        List<FieldViolation> errors = new ArrayList<>();
        ex.getAllValidationResults().forEach(result -> {
            String paramName = result.getMethodParameter().getParameterName();
            String field = paramName != null ? paramName : "parameter";
            result.getResolvableErrors().forEach(err ->
                    errors.add(new FieldViolation(field, err.getDefaultMessage())));
        });

        String detail = errors.size() == 1
                ? "1 parameter is invalid"
                : errors.size() + " parameters are invalid";
        ProblemDetail pd = problem(HttpStatus.BAD_REQUEST, "validation", "Invalid request", detail);
        pd.setProperty("errors", errors);
        return ResponseEntity.badRequest().headers(headers).body(pd);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {

        ProblemDetail pd = problem(
                HttpStatus.BAD_REQUEST,
                "malformed-json",
                "Malformed JSON request",
                "Request body is missing or contains invalid JSON");
        return ResponseEntity.badRequest().headers(headers).body(pd);
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {

        String paramName = ex instanceof MethodArgumentTypeMismatchException mismatch
                ? mismatch.getName()
                : ex.getPropertyName();
        String detail = "Parameter '" + paramName + "' has invalid value '" + ex.getValue() + "'";
        ProblemDetail pd = problem(
                HttpStatus.BAD_REQUEST,
                "type-mismatch",
                "Invalid parameter type",
                detail);
        return ResponseEntity.badRequest().headers(headers).body(pd);
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Unhandled error while processing {} {}", request.getMethod(), request.getRequestURI(), ex);
        return problem(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "internal",
                "Internal server error",
                "An unexpected error occurred");
    }

    private static ProblemDetail problem(HttpStatus status, String slug, String title, String detail) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setType(URI.create(ERROR_TYPE_PREFIX + slug));
        pd.setTitle(title);
        return pd;
    }
}

