package az.healthtrail.lab.result;

import az.healthtrail.shared.domain.BaseEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * A published lab result (FHIR DiagnosticReport): which tests a lab did for a patient, the values, and the lab's
 * signature over all of it. Never changes after publishing; {@link ResultSigner} would notice if it did.
 */
@Entity
@Immutable
@Table(name = "lab_reports")
@Getter
@SuperBuilder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LabReport extends BaseEntity {

    private String patientId;

    private String patientName;

    /** The patient's card number, e.g. MDL-1043-7720. */
    private String patientNumber;

    private String labId;

    /** The lab staff member who published and signed it ({@code ls-…}). */
    private String performerId;

    private String performerName;

    /** Catalog test ids, e.g. {@code [hba1c, lipid]}. */
    @Builder.Default
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(columnDefinition = "text[]")
    private List<String> testIds = new ArrayList<>();

    private Instant issuedAt;

    @Builder.Default
    @OneToMany(cascade = CascadeType.ALL)
    @JoinColumn(name = "report_id", nullable = false, updatable = false)
    @OrderColumn(name = "position")
    private List<Observation> observations = new ArrayList<>();

    /** Base64url RSA signature over {@link ResultSigner#canonicalForm(LabReport)}. */
    private String signature;

    private String signingKeyId;

    /** Called once, before the report is first saved. */
    void attachSignature(String signature) {
        if (this.signature != null) {
            throw new IllegalStateException("Lab report " + getId() + " is already signed");
        }
        this.signature = signature;
    }

    @Override
    protected String idPrefix() {
        return "rep";
    }
}
