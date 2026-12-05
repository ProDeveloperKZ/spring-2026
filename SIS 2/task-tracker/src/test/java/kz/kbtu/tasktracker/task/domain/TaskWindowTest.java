package kz.kbtu.tasktracker.task.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;

class TaskWindowTest {

    private static final Instant START = Instant.parse("2027-01-10T09:00:00Z");

    @Test
    void acceptsValidWindow() {
        var window = new TaskWindow(START, START.plus(Duration.ofDays(3)));

        assertThat(window.startAt()).isEqualTo(START);
        assertThat(window.dueAt()).isEqualTo(START.plus(Duration.ofDays(3)));
    }

    @Test
    void rejectsDueAtEqualToOrBeforeStartAt() {
        assertThatThrownBy(() -> new TaskWindow(START, START))
                .isInstanceOf(InvalidTaskWindowException.class);
        assertThatThrownBy(() -> new TaskWindow(START, START.minusSeconds(60)))
                .isInstanceOf(InvalidTaskWindowException.class);
    }

    @Test
    void rejectsWindowLongerThanOneYear() {
        assertThatThrownBy(() -> new TaskWindow(START, START.plus(Duration.ofDays(366))))
                .isInstanceOf(InvalidTaskWindowException.class)
                .hasMessageContaining("365 days");
    }
}

