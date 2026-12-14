package az.healthtrail.lab.catalog;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;
import org.jspecify.annotations.Nullable;

/** One measured value (an analyte), identified by its LOINC code, e.g. 4548-4 HbA1c in %. Reference data. */
@Entity
@Immutable
@Table(name = "test_definitions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TestDefinition {

    @Id
    private String loinc;

    private String name;

    private String shortName;

    private String unit;

    private @Nullable BigDecimal refLow;

    private @Nullable BigDecimal refHigh;

    /** How many decimals a value is shown and stored with. */
    private short decimals;

    public BigDecimal round(BigDecimal value) {
        return value.setScale(decimals, RoundingMode.HALF_UP);
    }

    public Interpretation interpret(BigDecimal value) {
        if (refLow != null && value.compareTo(refLow) < 0) {
            return Interpretation.LOW;
        }
        if (refHigh != null && value.compareTo(refHigh) > 0) {
            return Interpretation.HIGH;
        }
        return Interpretation.NORMAL;
    }
}
