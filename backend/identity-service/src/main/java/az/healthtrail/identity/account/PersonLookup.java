package az.healthtrail.identity.account;

import az.healthtrail.identity.labstaff.LabStaffRepository;
import az.healthtrail.identity.patient.PatientRepository;
import az.healthtrail.identity.practitioner.PractitionerRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Finds the patient, doctor or lab staff profile that belongs to a login. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PersonLookup {

    private final PatientRepository patients;
    private final PractitionerRepository practitioners;
    private final LabStaffRepository labStaff;

    public Optional<Person> forAccount(UserAccount account) {
        String accountId = account.getId();
        return switch (account.getRole()) {
            case PATIENT -> patients.findByUserAccountId(accountId)
                    .map(p -> new Person(p.getId(), p.getName(), null));
            case DOCTOR -> practitioners.findByUserAccountId(accountId)
                    .map(p -> new Person(p.getId(), p.getName(), p.getOrganization().getId()));
            case LAB_STAFF -> labStaff.findByUserAccountId(accountId)
                    .map(s -> new Person(s.getId(), s.getName(), s.getLab().getId()));
        };
    }
}
