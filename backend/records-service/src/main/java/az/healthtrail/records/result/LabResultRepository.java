package az.healthtrail.records.result;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LabResultRepository extends JpaRepository<LabResult, String> {

    @EntityGraph(attributePaths = "observations")
    List<LabResult> findByPatientIdOrderByIssuedAtDesc(String patientId);
}
