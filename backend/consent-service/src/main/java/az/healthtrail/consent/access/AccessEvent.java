package az.healthtrail.consent.access;

import az.healthtrail.shared.domain.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.Immutable;
import org.jspecify.annotations.Nullable;

/** One read of a patient's record by a doctor (FHIR AuditEvent). Never changed or deleted. */
@Entity
@Immutable
@Table(name = "access_events")
@Getter
@SuperBuilder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AccessEvent extends BaseEntity {

    private String patientId;

    private String doctorId;

    private String doctorName;

    private String organizationId;

    @Enumerated(EnumType.STRING)
    private AccessAction action;

    /** E.g. the LOINC code of the trend the doctor opened. */
    private @Nullable String detail;

    private String consentId;

    private Instant recordedAt;

    @Override
    protected String idPrefix() {
        return "acc";
    }
}
