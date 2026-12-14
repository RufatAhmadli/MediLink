package az.healthtrail.records.summary;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VisitSummaryRepository extends JpaRepository<VisitSummary, String> {

    @EntityGraph(attributePaths = "diagnoses")
    List<VisitSummary> findByPatientIdOrderByWrittenAtDesc(String patientId);
}
