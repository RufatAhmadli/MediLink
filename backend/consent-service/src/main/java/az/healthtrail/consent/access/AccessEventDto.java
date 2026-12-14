package az.healthtrail.consent.access;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

/** A line of the patient's access log: who looked at what, and when. */
public record AccessEventDto(
        String id,
        String doctorId,
        String doctorName,
        String organizationId,
        AccessAction action,
        @Nullable String detail,
        String consentId,
        Instant recordedAt) {
}
