package az.healthtrail.consent.access;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccessEventRepository extends JpaRepository<AccessEvent, String> {

    List<AccessEvent> findTop100ByPatientIdOrderByRecordedAtDesc(String patientId);
}
