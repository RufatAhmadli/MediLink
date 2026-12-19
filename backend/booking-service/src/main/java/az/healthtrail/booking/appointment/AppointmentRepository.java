package az.healthtrail.booking.appointment;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AppointmentRepository extends JpaRepository<Appointment, String> {

    /** The doctor's appointments in these statuses that overlap {@code [from, to)}. */
    @Query("""
            select a from Appointment a
            where a.practitionerId = :practitionerId and a.status in :statuses and a.startsAt < :to and a.endsAt > :from
            order by a.startsAt""")
    List<Appointment> overlapping(String practitionerId, Collection<AppointmentStatus> statuses, Instant from, Instant to);

    List<Appointment> findByPatientIdOrderByStartsAtDesc(String patientId);

    Optional<Appointment> findByIdAndPatientId(String id, String patientId);

    Optional<Appointment> findByIdAndPractitionerId(String id, String practitionerId);

    /** The doctor's appointments in these statuses that start in {@code [from, to)}, earliest first. */
    List<Appointment> findByPractitionerIdAndStatusInAndStartsAtGreaterThanEqualAndStartsAtLessThanOrderByStartsAt(
            String practitionerId, Collection<AppointmentStatus> statuses, Instant from, Instant to);

    List<Appointment> findByPractitionerIdAndStatusAndStartsAtAfterOrderByStartsAt(
            String practitionerId, AppointmentStatus status, Instant after);
}
