package az.healthtrail.consent.consent;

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
import org.jspecify.annotations.Nullable;

/** A patient lets one doctor read their record, for a while or until they revoke it (FHIR Consent). */
@Entity
@Table(name = "consents")
@Getter
@SuperBuilder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Consent extends BaseEntity {

    private String patientId;

    private String patientName;

    private String doctorId;

    private String doctorName;

    private String doctorOrganizationId;

    @Enumerated(EnumType.STRING)
    private ConsentScope scope;

    private Instant startsAt;

    /** Null: until the patient revokes it. */
    private @Nullable Instant endsAt;

    private @Nullable Instant revokedAt;

    public ConsentStatus statusAt(Instant now) {
        if (revokedAt != null) {
            return ConsentStatus.REVOKED;
        }
        if (endsAt != null && !now.isBefore(endsAt)) {
            return ConsentStatus.EXPIRED;
        }
        return ConsentStatus.ACTIVE;
    }

    public boolean isActiveAt(Instant now) {
        return statusAt(now) == ConsentStatus.ACTIVE && !now.isBefore(startsAt);
    }

    /** Revoking twice keeps the first time. */
    void revoke(Instant now) {
        if (revokedAt == null) {
            revokedAt = now;
        }
    }

    @Override
    protected String idPrefix() {
        return "cns";
    }
}
