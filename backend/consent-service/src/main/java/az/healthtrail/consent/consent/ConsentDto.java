package az.healthtrail.consent.consent;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

public record ConsentDto(
        String id,
        String patientId,
        String patientName,
        String doctorId,
        String doctorName,
        String doctorOrganizationId,
        ConsentScope scope,
        ConsentStatus status,
        Instant startsAt,
        @Nullable Instant endsAt,
        @Nullable Instant revokedAt) {
}
