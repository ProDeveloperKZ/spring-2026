package kz.kbtu.tasktracker.events;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Week 11 slide 12: forwards domain events to Kafka only AFTER the DB transaction commits,
 * so rolled-back changes never leak into Kafka.
 */
@Component
class TaskEventKafkaBridge {

    private final TaskEventsProducer producer;

    TaskEventKafkaBridge(TaskEventsProducer producer) {
        this.producer = producer;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void onTaskEventCommitted(TaskDomainEvent event) {
        producer.publish(event);
    }
}
