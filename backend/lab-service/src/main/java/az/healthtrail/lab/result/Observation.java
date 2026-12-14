package az.healthtrail.lab.result;

import az.healthtrail.lab.catalog.Interpretation;
import az.healthtrail.shared.domain.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.Immutable;
import org.jspecify.annotations.Nullable;

/** One measured value of a lab report (FHIR Observation). Never changes after publishing. */
@Entity
@Immutable
@Table(name = "observations")
@Getter
@SuperBuilder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Observation extends BaseEntity {

    private String loinc;

    private String name;

    private String unit;

    private BigDecimal value;

    private @Nullable BigDecimal refLow;

    private @Nullable BigDecimal refHigh;

    @Enumerated(EnumType.STRING)
    private Interpretation interpretation;

    @Override
    protected String idPrefix() {
        return "obs";
    }
}
