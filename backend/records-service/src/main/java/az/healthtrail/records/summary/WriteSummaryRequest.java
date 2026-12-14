package az.healthtrail.records.summary;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.jspecify.annotations.Nullable;

public record WriteSummaryRequest(
        @NotBlank @Size(max = 1000) String reason,
        @NotBlank @Size(max = 4000) String findings,
        @NotNull @Size(max = 10) List<@Valid @NotNull Diagnosis> diagnoses,
        @Nullable @Size(max = 2000) String treatment,
        @Nullable @Size(max = 2000) String recommendations,
        @Nullable @Size(max = 1000) String followUp) {
}
