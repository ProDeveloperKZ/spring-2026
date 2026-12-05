package kz.kbtu.tasktracker.events;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "tasktracker.kafka")
public record KafkaTopicProperties(
        @NotBlank @DefaultValue("tasks.events") String topic,
        @NotBlank @DefaultValue("tasks.events.DLT") String dltTopic,
        @Min(1) @DefaultValue("3") int partitions,
        @Min(1) @DefaultValue("3") int concurrency) {
}

