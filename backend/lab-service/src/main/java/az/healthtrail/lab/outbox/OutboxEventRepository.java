package az.healthtrail.lab.outbox;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, String> {

    /**
     * Due PENDING events, oldest first, locked for this transaction. Rows another instance is already sending are
     * skipped ({@code SKIP LOCKED}), so running two copies of lab-service never sends a message twice at once.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "-2"))
    @Query("select e from OutboxEvent e where e.status = 'PENDING' and e.nextAttemptAt <= :now order by e.createdAt")
    List<OutboxEvent> lockDue(Instant now, Pageable page);
}
