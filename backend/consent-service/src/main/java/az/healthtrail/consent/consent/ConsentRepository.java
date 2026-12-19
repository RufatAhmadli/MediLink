package az.healthtrail.consent.consent;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConsentRepository extends JpaRepository<Consent, String> {

    List<Consent> findByPatientIdOrderByStartsAtDesc(String patientId);

    List<Consent> findByDoctorIdAndRevokedAtIsNullOrderByStartsAtDesc(String doctorId);

    List<Consent> findByDoctorIdAndPatientIdAndRevokedAtIsNull(String doctorId, String patientId);

    Optional<Consent> findByIdAndPatientId(String id, String patientId);
}
