package az.healthtrail.records.summary;

import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;

public record VisitSummaryDto(
        String id,
        String patientId,
        String authorId,
        String authorName,
        String organizationId,
        Instant writtenAt,
        String reason,
        String findings,
        List<Diagnosis> diagnoses,
        @Nullable String treatment,
        @Nullable String recommendations,
        @Nullable String followUp) {
}
