package az.healthtrail.lab.catalog;

import java.math.BigDecimal;
import org.jspecify.annotations.Nullable;

/** One measured value of a test, with its unit and reference range. */
public record AnalyteDto(
        String loinc,
        String name,
        String shortName,
        String unit,
        @Nullable BigDecimal refLow,
        @Nullable BigDecimal refHigh,
        int decimals) {
}
