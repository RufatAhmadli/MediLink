package az.healthtrail.records.result;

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
import org.jspecify.annotations.Nullable;

/**
 * A lab result in the patient's record (FHIR DiagnosticReport). Its id is lab-service's report id. Results published
 * through HealthTrail carry the lab's signature; imported history has none.
 */
@Entity
@Immutable
@Table(name = "lab_results")
@Getter
@SuperBuilder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LabResult extends BaseEntity {

    private String patientId;

    private String labId;

    private @Nullable String performerId;

    private @Nullable String performerName;

    @Builder.Default
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(columnDefinition = "text[]")
    private List<String> testIds = new ArrayList<>();

    private Instant issuedAt;

    @Builder.Default
    @OneToMany(cascade = CascadeType.ALL)
    @JoinColumn(name = "result_id", nullable = false, updatable = false)
    @OrderColumn(name = "position")
    private List<ResultObservation> observations = new ArrayList<>();

    private @Nullable String signature;

    private @Nullable String signingKeyId;

    /** The outbox message it arrived with ({@code X-Event-Id}). */
    private @Nullable String sourceEventId;

    public boolean isSigned() {
        return signature != null;
    }

    @Override
    protected String idPrefix() {
        return "rep";
    }
}
