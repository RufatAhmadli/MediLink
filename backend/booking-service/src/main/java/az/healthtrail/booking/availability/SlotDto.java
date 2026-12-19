package az.healthtrail.booking.availability;

import java.time.Instant;

public record SlotDto(Instant start, Instant end) {
}
