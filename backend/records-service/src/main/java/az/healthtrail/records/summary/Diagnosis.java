package az.healthtrail.records.summary;

import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** An ICD-10 diagnosis, e.g. {@code E11} Type 2 diabetes mellitus. */
@Embeddable
public record Diagnosis(
        @NotBlank @Pattern(regexp = "[A-Z]\\d{2}(\\.\\d{1,2})?", message = "must be an ICD-10 code such as E11 or E11.9") String code,
        @NotBlank @Size(max = 200) String name) {
}
