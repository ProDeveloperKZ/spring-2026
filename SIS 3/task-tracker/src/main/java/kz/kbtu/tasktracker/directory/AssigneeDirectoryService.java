package kz.kbtu.tasktracker.directory;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Resilient facade over AssigneeDirectoryClient (Week 10 slides 24-27):
 * configured timeouts + idempotent retries + circuit breaker + honest degraded fallback.
 */
@Service
public class AssigneeDirectoryService {

    private static final Logger log = LoggerFactory.getLogger(AssigneeDirectoryService.class);

    private final AssigneeDirectoryClient client;

    public AssigneeDirectoryService(AssigneeDirectoryClient client) {
        this.client = client;
    }

    @Retry(name = "directory", fallbackMethod = "fallbackProfile")
    @CircuitBreaker(name = "directory")
    public AssigneeProfile lookup(String username) {
        return client.fetchProfile(username);
    }

    @SuppressWarnings("unused")
    private AssigneeProfile fallbackProfile(String username, Throwable cause) {
        if (cause instanceof DirectoryClientException clientError) {
            throw clientError;
        }
        log.warn("Directory lookup for '{}' degraded to fallback ({})",
                username, cause.getClass().getSimpleName());
        return new AssigneeProfile(username, username, "Directory unavailable (fallback)", "FALLBACK");
    }
}
