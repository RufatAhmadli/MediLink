package az.healthtrail.booking.appointment;

import az.healthtrail.shared.domain.BaseEntity;
import az.healthtrail.shared.web.ConflictException;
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

    /** The patient can cancel a pending or booked visit until it starts. */
    void cancel(Instant now) {
        if (!AppointmentStatus.HOLDING_TIME.contains(status)) {
            throw new ConflictException("Only a pending or booked visit can be cancelled; this one is " + status + ".");
        }
        if (!now.isBefore(startsAt)) {
            throw new ConflictException("This visit has already started.");
        }
        status = AppointmentStatus.CANCELLED;
    }

    /** The doctor accepts a requested visit, while it is still ahead. */
    void approve(Instant now) {
        requirePending();
        if (!now.isBefore(startsAt)) {
            throw new ConflictException("This visit's time has passed; it can only be declined.");
        }
        status = AppointmentStatus.BOOKED;
    }

    /** The doctor turns a requested visit down; its time becomes free again. */
    void decline() {
        requirePending();
        status = AppointmentStatus.DECLINED;
    }

    private void requirePending() {
        if (status != AppointmentStatus.PENDING) {
            throw new ConflictException("Only a pending request can be answered; this visit is " + status + ".");
        }
    }

    @Override
    protected String idPrefix() {
        return "apt";
    }
}
