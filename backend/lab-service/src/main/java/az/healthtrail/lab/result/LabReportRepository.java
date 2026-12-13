package az.healthtrail.lab.result;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LabReportRepository extends JpaRepository<LabReport, String> {

    @EntityGraph(attributePaths = "observations")
    List<LabReport> findTop50ByLabIdOrderByIssuedAtDesc(String labId);

    @EntityGraph(attributePaths = "observations")
    Optional<LabReport> findWithObservationsById(String id);
}
