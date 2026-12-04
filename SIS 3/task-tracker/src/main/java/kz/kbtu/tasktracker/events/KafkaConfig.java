package kz.kbtu.tasktracker.events;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.DeserializationException;
import org.springframework.util.backoff.FixedBackOff;

/**
 * Week 11 slides 25 and 28: topic declarations + retry with backoff + Dead-Letter Topic recoverer.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(KafkaTopicProperties.class)
public class KafkaConfig {

    @Bean
    NewTopic tasksEventsTopic(KafkaTopicProperties props) {
        return TopicBuilder.name(props.topic())
                .partitions(props.partitions())
                .replicas(1)
                .build();
    }

    @Bean
    NewTopic tasksEventsDltTopic(KafkaTopicProperties props) {
        return TopicBuilder.name(props.dltTopic())
                .partitions(props.partitions())
                .replicas(1)
                .build();
    }

    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<Object, Object> template, KafkaTopicProperties props) {
        var recoverer = new DeadLetterPublishingRecoverer(
                template,
                (record, ex) -> new TopicPartition(props.dltTopic(), record.partition()));
        var handler = new DefaultErrorHandler(recoverer, new FixedBackOff(500L, 2L));
        handler.addNotRetryableExceptions(InvalidTaskEventException.class, DeserializationException.class);
        return handler;
    }
}
