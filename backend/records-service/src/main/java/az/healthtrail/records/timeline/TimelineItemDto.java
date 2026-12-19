package az.healthtrail.records.timeline;

import az.healthtrail.records.summary.VisitSummaryDto;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

/** One entry of the timeline: either a lab result or a visit summary, as {@code kind} says. */
public record TimelineItemDto(
        Kind kind,
        Instant date,
        @Nullable LabResultDto labResult,
        @Nullable VisitSummaryDto visitSummary) {

    public enum Kind { LAB_RESULT, VISIT_SUMMARY }

    static TimelineItemDto of(LabResultDto result) {
        return new TimelineItemDto(Kind.LAB_RESULT, result.issuedAt(), result, null);
    }

    static TimelineItemDto of(VisitSummaryDto summary) {
        return new TimelineItemDto(Kind.VISIT_SUMMARY, summary.writtenAt(), null, summary);
    }
}
