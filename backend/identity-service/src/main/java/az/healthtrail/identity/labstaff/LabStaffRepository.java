package az.healthtrail.identity.labstaff;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LabStaffRepository extends JpaRepository<LabStaff, String> {

    Optional<LabStaff> findByUserAccountId(String userAccountId);

    List<LabStaff> findByLabIdOrderByName(String labId);
}
