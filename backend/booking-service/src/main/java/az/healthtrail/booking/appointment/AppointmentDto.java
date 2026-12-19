package az.healthtrail.booking.appointment;

import java.math.BigDecimal;
import java.time.Instant;

public record AppointmentDto(
        String id,
        String patientId,
        String patientName,
        String practitionerId,
        String practitionerName,
        String organizationId,
        String visitTypeId,
        String visitTypeName,
        BigDecimal priceAzn,
        Instant startsAt,
        Instant endsAt,
        AppointmentStatus status,
        Instant createdAt) {
}
