package az.healthtrail.booking.schedule;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VisitTypeRepository extends JpaRepository<VisitType, String> {

    List<VisitType> findByPractitionerIdAndActiveTrueOrderByPriceAzn(String practitionerId);

    Optional<VisitType> findByIdAndActiveTrue(String id);
}
