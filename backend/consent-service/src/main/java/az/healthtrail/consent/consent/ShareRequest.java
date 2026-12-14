package az.healthtrail.consent.consent;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

/**
 * A patient shares their record with a doctor.
 *
 * @param days how long, from now; null keeps it until the patient revokes it
 */
public record ShareRequest(
        @NotBlank @Size(max = 40) String doctorId,
        @NotNull ConsentScope scope,
        @Nullable @Min(1) @Max(365) Integer days) {
}
