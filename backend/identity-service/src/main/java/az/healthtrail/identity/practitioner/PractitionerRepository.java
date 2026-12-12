package az.healthtrail.identity.practitioner;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PractitionerRepository extends JpaRepository<Practitioner, String> {

    List<Practitioner> findByOrganizationIdOrderByName(String organizationId);

    long countByOrganizationId(String organizationId);

    Optional<Practitioner> findByUserAccountId(String userAccountId);
}
