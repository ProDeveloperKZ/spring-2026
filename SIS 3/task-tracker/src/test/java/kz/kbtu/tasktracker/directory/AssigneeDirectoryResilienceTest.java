package kz.kbtu.tasktracker.directory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import com.sun.net.httpserver.HttpServer;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Proves timeouts, retries, circuit breaker opening, and honest fallback against a local stub HTTP server
 * simulating slow responses and outages (Week 10 slides 24-28).
 */
@SpringBootTest
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class AssigneeDirectoryResilienceTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    private static HttpServer stubServer;
    private static final AtomicInteger requestCount = new AtomicInteger();
    private static final AtomicReference<String> mode = new AtomicReference<>("OK");

    @BeforeAll
    static void startStubServer() throws IOException {
        stubServer = HttpServer.create(new InetSocketAddress(0), 0);
        stubServer.setExecutor(Executors.newCachedThreadPool());
        stubServer.createContext("/api/profiles/", exchange -> {
            requestCount.incrementAndGet();
            String currentMode = mode.get();
            if ("SLOW".equals(currentMode)) {
                try {
                    Thread.sleep(600);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
            }
            if ("ERROR_500".equals(currentMode)) {
                exchange.sendResponseHeaders(500, -1);
                exchange.close();
                return;
            }
            if ("ERROR_404".equals(currentMode)) {
                exchange.sendResponseHeaders(404, -1);
                exchange.close();
                return;
            }
            byte[] body = """
                    {"username":"rassul","displayName":"Rassul Remote","department":"SITE"}
                    """.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        stubServer.start();
    }

    @AfterAll
    static void stopStubServer() {
        if (stubServer != null) {
            stubServer.stop(0);
        }
    }

    @DynamicPropertySource
    static void directoryProps(DynamicPropertyRegistry registry) {
        registry.add("tasktracker.directory.base-url",
                () -> "http://localhost:" + stubServer.getAddress().getPort());
        registry.add("tasktracker.directory.connect-timeout", () -> "200ms");
        registry.add("tasktracker.directory.read-timeout", () -> "250ms");
        registry.add("resilience4j.retry.instances.directory.wait-duration", () -> "30ms");
    }

    @Autowired AssigneeDirectoryService service;
    @Autowired CircuitBreakerRegistry circuitBreakerRegistry;

    @BeforeEach
    void resetState() {
        requestCount.set(0);
        mode.set("OK");
        circuitBreakerRegistry.circuitBreaker("directory").reset();
    }

    @Test
    void returnsRemoteProfileWhenUpstreamHealthy() {
        AssigneeProfile profile = service.lookup("rassul");

        assertThat(profile.source()).isEqualTo("REMOTE");
        assertThat(profile.displayName()).isEqualTo("Rassul Remote");
        assertThat(requestCount.get()).isEqualTo(1);
    }

    @Test
    void timesOutRetriesAndFallsBackOnSlowUpstream() {
        mode.set("SLOW");

        AssigneeProfile profile = service.lookup("rassul");

        assertThat(profile.source()).isEqualTo("FALLBACK");
        assertThat(profile.username()).isEqualTo("rassul");
        assertThat(requestCount.get()).isEqualTo(3);
    }

    @Test
    void opensCircuitBreakerAfterRepeated5xxAndShortCircuitsFurtherCalls() {
        mode.set("ERROR_500");

        // 2 calls × 3 attempts = 6 failures >= minimum-number-of-calls (4) -> breaker opens
        assertThat(service.lookup("rassul").source()).isEqualTo("FALLBACK");
        assertThat(service.lookup("rassul").source()).isEqualTo("FALLBACK");

        CircuitBreaker breaker = circuitBreakerRegistry.circuitBreaker("directory");
        assertThat(breaker.getState()).isEqualTo(CircuitBreaker.State.OPEN);

        int callsBeforeOpenCall = requestCount.get();
        AssigneeProfile shortCircuited = service.lookup("rassul");
        assertThat(shortCircuited.source()).isEqualTo("FALLBACK");
        assertThat(requestCount.get()).isEqualTo(callsBeforeOpenCall);
    }

    @Test
    void doesNotRetryOrMask4xxClientErrors() {
        mode.set("ERROR_404");

        assertThatThrownBy(() -> service.lookup("ghost"))
                .isInstanceOf(DirectoryClientException.class);
        assertThat(requestCount.get()).isEqualTo(1);
    }
}
