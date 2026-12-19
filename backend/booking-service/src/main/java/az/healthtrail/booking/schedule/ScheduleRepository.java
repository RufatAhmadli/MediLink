package az.healthtrail.booking.schedule;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface ScheduleRepository extends JpaRepository<Schedule, String> {

    /**
     * The doctor's schedule, locked until this transaction ends. Every booking for the doctor takes this lock first,
     * so bookings for the same doctor run one at a time and can't both take the same free time.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Schedule s where s.id = :practitionerId")
    Optional<Schedule> lockById(String practitionerId);
}
