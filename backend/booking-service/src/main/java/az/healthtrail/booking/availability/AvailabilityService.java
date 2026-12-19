package az.healthtrail.booking.availability;

import az.healthtrail.booking.schedule.Schedule;
import az.healthtrail.booking.schedule.ScheduleRepository;
import az.healthtrail.booking.schedule.VisitType;
import az.healthtrail.booking.schedule.VisitTypeRepository;
import az.healthtrail.shared.web.NotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AvailabilityService {

    private final VisitTypeRepository visitTypes;
    private final ScheduleRepository schedules;
    private final FreeTime freeTime;
    private final Clock clock;

    /** @param from first day, in the doctor's time zone; null means today there */
    @Transactional(readOnly = true)
    public AvailabilityDto forVisit(String visitTypeId, @Nullable LocalDate from, int days) {
        VisitType visit = visitTypes.findByIdAndActiveTrue(visitTypeId)
                .orElseThrow(() -> new NotFoundException("Visit type", visitTypeId));
        Schedule schedule = schedules.findById(visit.getPractitionerId())
                .orElseThrow(() -> new NotFoundException("Schedule", visit.getPractitionerId()));
        Instant now = clock.instant();
        LocalDate first = from != null ? from : LocalDate.ofInstant(now, schedule.zone());
        List<AvailabilityDto.Day> result = Stream.iterate(first, d -> d.plusDays(1)).limit(days)
                .map(day -> new AvailabilityDto.Day(day, freeTime.on(day, schedule, visit, now)))
                .toList();
        return new AvailabilityDto(visit.getId(), visit.getPractitionerId(), visit.getBookingMode(),
                visit.getDurationMinutes(), schedule.getTimeZone(), result);
    }
}
