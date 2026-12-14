package az.healthtrail.records.summary;

import az.healthtrail.shared.domain.BaseEntity;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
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
import org.jspecify.annotations.Nullable;

/** What a doctor wrote after a visit (FHIR Composition). Becomes part of the patient's record. */
@Entity
@Immutable
@Table(name = "visit_summaries")
@Getter
@SuperBuilder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class VisitSummary extends BaseEntity {

    private String patientId;

    /** The doctor ({@code pr-…}). */
    private String authorId;

    private String authorName;

    /** The doctor's clinic. */
    private String organizationId;

    private Instant writtenAt;

    private String reason;

    private String findings;

    @Builder.Default
    @ElementCollection
    @CollectionTable(name = "summary_diagnoses", joinColumns = @JoinColumn(name = "summary_id"))
    @OrderColumn(name = "position")
    private List<Diagnosis> diagnoses = new ArrayList<>();

    private @Nullable String treatment;

    private @Nullable String recommendations;

    private @Nullable String followUp;

    @Override
    protected String idPrefix() {
        return "vs";
    }
}
