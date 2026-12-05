package kz.kbtu.tasktracker.task.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

class TaskTest {

    private static final Instant NOW = Instant.parse("2027-01-10T09:00:00Z");
    private static final TaskWindow WINDOW = new TaskWindow(NOW, NOW.plusSeconds(7200));

    private Task newTask(List<String> labels) {
        return Task.create(new ProjectId(1), "Implement SIS 2", "Layers and tests",
                TaskPriority.HIGH, "rassul", WINDOW, labels, NOW);
    }

    @Test
    void startsInTodoAndNormalizesLabels() {
        Task task = newTask(List.of(" API ", "SIS-2", "api"));

        assertThat(task.getStatus()).isEqualTo(TaskStatus.TODO);
        assertThat(task.getLabels()).containsExactly("api", "sis-2");
        assertThatThrownBy(() -> task.getLabels().add("bypass"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void enforcesLabelCapOfFive() {
        Task task = newTask(List.of("l1", "l2", "l3", "l4", "l5"));

        assertThatThrownBy(() -> task.addLabel("l6", NOW.plusSeconds(10)))
                .isInstanceOf(TooManyLabelsException.class);
    }

    @Test
    void enforcesValidStatusTransitionsAndBlocksEditsWhenTerminal() {
        Task task = newTask(List.of());

        assertThatThrownBy(() -> task.transitionTo(TaskStatus.DONE, NOW.plusSeconds(10)))
                .isInstanceOf(InvalidTaskTransitionException.class);

        assertThat(task.transitionTo(TaskStatus.IN_PROGRESS, NOW.plusSeconds(20))).isTrue();
        assertThat(task.transitionTo(TaskStatus.IN_PROGRESS, NOW.plusSeconds(30))).isFalse();
        assertThat(task.transitionTo(TaskStatus.DONE, NOW.plusSeconds(40))).isTrue();

        assertThatThrownBy(() -> task.transitionTo(TaskStatus.IN_PROGRESS, NOW.plusSeconds(50)))
                .isInstanceOf(InvalidTaskTransitionException.class);

        assertThatThrownBy(() -> task.updateDetails(
                "Changed", null, TaskPriority.LOW, null, WINDOW, List.of(), NOW.plusSeconds(60)))
                .isInstanceOf(TaskNotEditableException.class);
    }
}

