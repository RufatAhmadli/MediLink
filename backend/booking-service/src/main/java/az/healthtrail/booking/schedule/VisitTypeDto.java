package az.healthtrail.booking.schedule;

import java.math.BigDecimal;

public record VisitTypeDto(
        String id,
        String practitionerId,
        String name,
        int durationMinutes,
        BigDecimal priceAzn,
        BookingMode bookingMode) {
}
