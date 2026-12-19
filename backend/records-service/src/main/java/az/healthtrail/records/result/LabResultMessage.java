package az.healthtrail.records.result;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** "Lab result published", as lab-service sends it from its outbox (lab-service {@code LabResultMessage}). */
public record LabResultMessage(
        @NotBlank String reportId,
        @NotBlank String patientId,
        @NotBlank String labId,
        @NotBlank String performerId,
        @NotBlank String performerName,
        @NotEmpty List<String> testIds,
        @NotNull Instant issuedAt,
        @NotEmpty List<@Valid Observation> observations,
        @NotBlank String signature,
        @NotBlank String signingKeyId) {

    public record Observation(
            @NotBlank String loinc,
            @NotBlank String name,
            @NotNull BigDecimal value,
            @NotBlank String unit,
            @Nullable BigDecimal refLow,
            @Nullable BigDecimal refHigh,
            @NotNull Interpretation interpretation) {
    }
}
