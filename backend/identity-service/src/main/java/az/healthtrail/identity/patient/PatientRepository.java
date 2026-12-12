package az.healthtrail.identity.patient;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PatientRepository extends JpaRepository<Patient, String> {

    Optional<Patient> findByPhone(String phone);

    boolean existsByPhone(String phone);

    Optional<Patient> findByUserAccountId(String userAccountId);

    Optional<Patient> findByIdentifier(String identifier);

    boolean existsByIdentifier(String identifier);
}
