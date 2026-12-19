package az.healthtrail.booking.availability;

import az.healthtrail.booking.schedule.BookingMode;
import java.time.LocalDate;
import java.util.List;

/**
 * Free times for one visit type, day by day.
 *
 * @param timeZone the doctor's time zone; {@code days[].date} are dates there
 */
public record AvailabilityDto(
        String visitTypeId,
        String practitionerId,
        BookingMode bookingMode,
        int durationMinutes,
        String timeZone,
        List<Day> days) {

    public record Day(LocalDate date, List<SlotDto> slots) {
    }
}
