package az.healthtrail.booking.schedule;

import jakarta.persistence.Embeddable;
import java.time.LocalTime;

/** When a doctor sees patients on one day of the week, in their local time. 1 = Monday … 7 = Sunday. */
@Embeddable
public record WorkingHours(int dayOfWeek, LocalTime opensAt, LocalTime closesAt) {
}
