package az.healthtrail.lab.outbox;

import java.time.Clock;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Sends due outbox messages to records-service every few seconds ({@code healthtrail.lab.outbox.poll-interval}).
 * A failed send is retried later with growing waits, so results reach records once it is back up.
 */
@Slf4j
@Component
public class OutboxRelay {

    private static final int BATCH_SIZE = 20;

    private final OutboxEventRepository events;
    private final RecordsClient records;
    private final TransactionTemplate transaction;
    private final Clock clock;

    public OutboxRelay(OutboxEventRepository events, RecordsClient records, PlatformTransactionManager transactions,
                       Clock clock) {
        this.events = events;
        this.records = records;
        this.transaction = new TransactionTemplate(transactions);
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${healthtrail.lab.outbox.poll-interval:5s}",
            initialDelayString = "${healthtrail.lab.outbox.poll-interval:5s}")
    public void sendDue() {
        int sent;
        do {
            sent = sendBatch();
        } while (sent == BATCH_SIZE);
    }

    /** Sends one batch; returns how many were sent, so a full batch means there may be more. */
    int sendBatch() {
        Integer sent = transaction.execute(status -> {
            List<OutboxEvent> due = events.lockDue(clock.instant(), PageRequest.of(0, BATCH_SIZE));
            int ok = 0;
            for (OutboxEvent event : due) {
                try {
                    records.deliver(event);
                    event.markSent(clock.instant());
                    ok++;
                } catch (RuntimeException e) {
                    event.markFailed(e.getClass().getSimpleName() + ": " + e.getMessage(), clock.instant());
                    log.warn("Could not send {} {} (attempt {}), next try at {}: {}", event.getType(),
                            event.getAggregateId(), event.getAttempts(), event.getNextAttemptAt(), e.getMessage());
                }
            }
            return ok;
        });
        return sent == null ? 0 : sent;
    }
}
