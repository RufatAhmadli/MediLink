package az.healthtrail.booking.appointment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/** @param start one of the free times from {@code GET /api/availability} */
public record BookRequest(
        @NotBlank @Size(max = 40) String visitTypeId,
        @NotNull Instant start) {
}
