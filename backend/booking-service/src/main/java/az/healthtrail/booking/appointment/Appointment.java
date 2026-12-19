package az.healthtrail.booking.appointment;

import az.healthtrail.shared.domain.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/** A patient's visit to a doctor (FHIR Appointment). */
@Entity
@Table(name = "appointments")
@Getter
@SuperBuilder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Appointment extends BaseEntity {

    private String patientId;

    private String patientName;

    private String practitionerId;

    private String practitionerName;

    private String organizationId;

    private String visitTypeId;

    private String visitTypeName;

    private BigDecimal priceAzn;

    private Instant startsAt;

    private Instant endsAt;

    @Enumerated(EnumType.STRING)
    private AppointmentStatus status;

    @Override
    protected String idPrefix() {
        return "apt";
    }
}
