package az.healthtrail.records.timeline;

import az.healthtrail.records.result.Interpretation;
import java.math.BigDecimal;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

/** One value of one analyte over time, e.g. HbA1c from three different labs on one chart. */
public record TrendPointDto(
        Instant date,
        BigDecimal value,
        String unit,
        @Nullable BigDecimal refLow,
        @Nullable BigDecimal refHigh,
        Interpretation interpretation,
        String labId,
        String resultId) {
}
