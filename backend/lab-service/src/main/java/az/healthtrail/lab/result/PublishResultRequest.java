package az.healthtrail.lab.result;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * A lab publishes the results of one visit.
 *
 * @param testIds catalog test ids, e.g. {@code ["hba1c", "lipid"]}
 * @param values  one value per analyte of those tests, by LOINC code, e.g. {@code {"4548-4": 7.2}}
 */
public record PublishResultRequest(
        @NotBlank @Size(max = 40) String patientId,
        @NotEmpty @Size(max = 10) List<@NotBlank String> testIds,
        @NotEmpty @Size(max = 40) Map<@NotBlank String, @NotNull @DecimalMin("0") @Digits(integer = 9, fraction = 3) BigDecimal> values) {
}
