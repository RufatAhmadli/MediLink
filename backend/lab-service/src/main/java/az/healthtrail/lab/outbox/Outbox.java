package az.healthtrail.lab.outbox;

import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/** Adds a message to the outbox. Must run inside the transaction that makes the change it announces. */
@Component
@RequiredArgsConstructor
public class Outbox {

    private final OutboxEventRepository events;
    private final JsonMapper json;
    private final Clock clock;

    @Transactional(propagation = Propagation.MANDATORY)
    public void add(String type, String aggregateId, Object message) {
        events.save(OutboxEvent.builder()
                .type(type)
                .aggregateId(aggregateId)
                .payload(json.writeValueAsString(message))
                .nextAttemptAt(clock.instant())
                .build());
    }
}
