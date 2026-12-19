package az.healthtrail.booking.availability;

import az.healthtrail.booking.appointment.Appointment;
import az.healthtrail.booking.appointment.AppointmentRepository;
import az.healthtrail.booking.appointment.AppointmentStatus;
import az.healthtrail.booking.schedule.Schedule;
import az.healthtrail.booking.schedule.VisitType;
import az.healthtrail.booking.schedule.WorkingHours;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Free times for a visit on one day: every half hour within the doctor's working hours where the whole visit fits,
 * that starts at least an hour from now and overlaps no PENDING or BOOKED appointment.
 */
@Component
@RequiredArgsConstructor
public class FreeTime {

    static final Duration STEP = Duration.ofMinutes(30);
    static final Duration NOTICE = Duration.ofHours(1);

    private final AppointmentRepository appointments;

    public List<SlotDto> on(LocalDate day, Schedule schedule, VisitType visit, Instant now) {
        ZoneId zone = schedule.zone();
        List<WorkingHours> hours = schedule.hoursOn(day.getDayOfWeek());
        if (hours.isEmpty()) {
            return List.of();
        }
        Instant dayStart = day.atStartOfDay(zone).toInstant();
        Instant dayEnd = day.plusDays(1).atStartOfDay(zone).toInstant();
        List<Appointment> busy = appointments.overlapping(
                schedule.getId(), AppointmentStatus.HOLDING_TIME, dayStart, dayEnd);
        Instant earliest = now.plus(NOTICE);

        List<SlotDto> free = new ArrayList<>();
        for (WorkingHours h : hours) {
            Instant closes = ZonedDateTime.of(day, h.closesAt(), zone).toInstant();
            for (Instant start = ZonedDateTime.of(day, h.opensAt(), zone).toInstant();
                    !start.plus(visit.duration()).isAfter(closes);
                    start = start.plus(STEP)) {
                Instant end = start.plus(visit.duration());
                if (!start.isBefore(earliest) && noneOverlap(busy, start, end)) {
                    free.add(new SlotDto(start, end));
                }
            }
        }
        return free;
    }

    private static boolean noneOverlap(List<Appointment> busy, Instant start, Instant end) {
        return busy.stream().noneMatch(a -> a.getStartsAt().isBefore(end) && a.getEndsAt().isAfter(start));
    }
}
