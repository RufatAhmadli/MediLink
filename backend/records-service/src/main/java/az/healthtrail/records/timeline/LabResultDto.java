package az.healthtrail.records.timeline;

import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** A lab result in the record. {@code verified}: published and signed through HealthTrail, not imported history. */
public record LabResultDto(
        String id,
        String labId,
        @Nullable String performerName,
        List<String> testIds,
        Instant issuedAt,
        List<ObservationDto> observations,
        boolean verified) {
}
