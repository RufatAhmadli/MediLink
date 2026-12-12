package az.healthtrail.identity.me;

import az.healthtrail.identity.account.Person;
import az.healthtrail.identity.account.PersonLookup;
import az.healthtrail.identity.account.Role;
import az.healthtrail.identity.account.UserAccount;
import az.healthtrail.identity.account.UserAccountRepository;
import az.healthtrail.identity.auth.AuthMapper;
import az.healthtrail.identity.patient.PatientRepository;
import az.healthtrail.shared.web.UnauthorizedException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeService {

    private final UserAccountRepository accounts;
    private final PersonLookup people;
    private final PatientRepository patients;
    private final AuthMapper authMapper;
    private final ProfileMapper profileMapper;

    /** {@code accountId} comes from a valid token, but the account may have been disabled since. */
    public MeDto me(String accountId) {
        UserAccount account = accounts.findById(accountId)
                .filter(UserAccount::isEnabled)
                .orElseThrow(() -> new UnauthorizedException("This account no longer exists or is disabled"));
        Person person = people.forAccount(account)
                .orElseThrow(() -> new IllegalStateException("Account " + accountId + " has no profile"));
        PatientProfileDto patient = account.getRole() == Role.PATIENT
                ? patients.findById(person.id()).map(profileMapper::toDto).orElse(null)
                : null;
        return new MeDto(authMapper.toDto(account, person), patient);
    }
}
