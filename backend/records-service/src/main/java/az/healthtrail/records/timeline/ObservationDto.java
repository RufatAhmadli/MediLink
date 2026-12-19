package az.healthtrail.records.timeline;

import az.healthtrail.records.result.Interpretation;
import java.math.BigDecimal;
import org.jspecify.annotations.Nullable;

public record ObservationDto(
        String loinc,
        String name,
        BigDecimal value,
        String unit,
        @Nullable BigDecimal refLow,
        @Nullable BigDecimal refHigh,
        Interpretation interpretation) {
}
