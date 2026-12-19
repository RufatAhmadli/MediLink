package az.healthtrail.booking.appointment;

import az.healthtrail.booking.schedule.Schedule;
import az.healthtrail.booking.schedule.ScheduleRepository;
import az.healthtrail.shared.web.NotFoundException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** A doctor's view: the day's visits and the requests waiting for an answer. */
@Service
@RequiredArgsConstructor
public class AgendaService {

    private final AppointmentRepository appointments;
    private final ScheduleRepository schedules;
    private final AppointmentMapper mapper;
    private final Clock clock;

    /** @param date a day in the doctor's time zone; null means today there */
    @Transactional(readOnly = true)
    public List<AppointmentDto> day(String doctorId, @Nullable LocalDate date) {
        ZoneId zone = schedules.findById(doctorId).map(Schedule::zone).orElse(Schedule.DEFAULT_ZONE);
        LocalDate day = date != null ? date : LocalDate.ofInstant(clock.instant(), zone);
        return appointments.findByPractitionerIdAndStatusInAndStartsAtGreaterThanEqualAndStartsAtLessThanOrderByStartsAt(
                        doctorId, AppointmentStatus.ON_AGENDA,
                        day.atStartOfDay(zone).toInstant(), day.plusDays(1).atStartOfDay(zone).toInstant())
                .stream().map(mapper::toDto).toList();
    }

    /** Requested visits still ahead, soonest first. */
    @Transactional(readOnly = true)
    public List<AppointmentDto> requests(String doctorId) {
        return appointments.findByPractitionerIdAndStatusAndStartsAtAfterOrderByStartsAt(
                        doctorId, AppointmentStatus.PENDING, clock.instant())
                .stream().map(mapper::toDto).toList();
    }

    @Transactional
    public AppointmentDto approve(String appointmentId, String doctorId) {
        Appointment appointment = doctorsAppointment(appointmentId, doctorId);
        appointment.approve(clock.instant());
        return mapper.toDto(appointment);
    }

    @Transactional
    public AppointmentDto decline(String appointmentId, String doctorId) {
        Appointment appointment = doctorsAppointment(appointmentId, doctorId);
        appointment.decline();
        return mapper.toDto(appointment);
    }

    private Appointment doctorsAppointment(String appointmentId, String doctorId) {
        return appointments.findByIdAndPractitionerId(appointmentId, doctorId)
                .orElseThrow(() -> new NotFoundException("Appointment", appointmentId));
    }
}
