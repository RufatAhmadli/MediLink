package az.healthtrail.consent.access;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

/** records-service asks: may this doctor read this patient's record? If yes, the read is logged. */
public record AccessCheckRequest(
        @NotBlank String patientId,
        @NotBlank String doctorId,
        @NotBlank String doctorName,
        @NotBlank String organizationId,
        @NotNull AccessAction action,
        @Nullable @Size(max = 40) String detail) {
}
