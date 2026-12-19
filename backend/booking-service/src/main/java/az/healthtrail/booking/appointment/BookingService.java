package az.healthtrail.booking.appointment;

import az.healthtrail.booking.availability.FreeTime;
import az.healthtrail.booking.schedule.BookingMode;
import az.healthtrail.booking.schedule.Schedule;
import az.healthtrail.booking.schedule.ScheduleRepository;
import az.healthtrail.booking.schedule.VisitType;
import az.healthtrail.booking.schedule.VisitTypeRepository;
import az.healthtrail.shared.security.CurrentUser;
import az.healthtrail.shared.web.BadRequestException;
import az.healthtrail.shared.web.ConflictException;
import az.healthtrail.shared.web.NotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Patients book visits and cancel them. */
@Service
@RequiredArgsConstructor
public class BookingService {

    private final VisitTypeRepository visitTypes;
    private final ScheduleRepository schedules;
    private final AppointmentRepository appointments;
    private final FreeTime freeTime;
    private final AppointmentMapper mapper;
    private final Clock clock;

    /**
     * Books the time if it is still free. The doctor's schedule stays locked until the booking is saved, so when two
     * patients pick the same time at once, the second one sees the first one's booking and gets a 409.
     */
    @Transactional
    public AppointmentDto book(BookRequest request, CurrentUser patient) {
        VisitType visit = visitTypes.findByIdAndActiveTrue(request.visitTypeId())
                .orElseThrow(() -> new BadRequestException("Unknown visit type: " + request.visitTypeId()));
        Schedule schedule = schedules.lockById(visit.getPractitionerId())
                .orElseThrow(() -> new BadRequestException("This doctor does not take bookings yet."));
        Instant now = clock.instant();
        LocalDate day = LocalDate.ofInstant(request.start(), schedule.zone());
        boolean free = freeTime.on(day, schedule, visit, now).stream()
                .anyMatch(slot -> slot.start().equals(request.start()));
        if (!free) {
            throw new ConflictException("That time is not free. Please pick another one.");
        }
        Appointment appointment = appointments.saveAndFlush(Appointment.builder()
                .patientId(patient.personId()).patientName(patient.name())
                .practitionerId(schedule.getId()).practitionerName(schedule.getPractitionerName())
                .organizationId(schedule.getOrganizationId())
                .visitTypeId(visit.getId()).visitTypeName(visit.getName()).priceAzn(visit.getPriceAzn())
                .startsAt(request.start()).endsAt(request.start().plus(visit.duration()))
                .status(visit.getBookingMode() == BookingMode.INSTANT ? AppointmentStatus.BOOKED : AppointmentStatus.PENDING)
                .build());
        return mapper.toDto(appointment);
    }

    @Transactional(readOnly = true)
    public List<AppointmentDto> mine(String patientId) {
        return appointments.findByPatientIdOrderByStartsAtDesc(patientId).stream().map(mapper::toDto).toList();
    }

    @Transactional
    public AppointmentDto cancel(String appointmentId, String patientId) {
        Appointment appointment = appointments.findByIdAndPatientId(appointmentId, patientId)
                .orElseThrow(() -> new NotFoundException("Appointment", appointmentId));
        appointment.cancel(clock.instant());
        return mapper.toDto(appointment);
    }
}
