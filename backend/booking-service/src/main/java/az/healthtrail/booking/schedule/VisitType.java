package az.healthtrail.booking.schedule;

import az.healthtrail.shared.domain.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Duration;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/** A kind of visit a doctor offers, e.g. "Cardiology consultation, 30 min, 60 AZN" (FHIR HealthcareService). */
@Entity
@Table(name = "visit_types")
@Getter
@SuperBuilder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class VisitType extends BaseEntity {

    private String practitionerId;

    private String name;

    private int durationMinutes;

    private BigDecimal priceAzn;

    @Enumerated(EnumType.STRING)
    private BookingMode bookingMode;

    private boolean active;

    public Duration duration() {
        return Duration.ofMinutes(durationMinutes);
    }

    @Override
    protected String idPrefix() {
        return "vt";
    }
}
