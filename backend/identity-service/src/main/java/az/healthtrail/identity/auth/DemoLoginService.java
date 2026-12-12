package az.healthtrail.identity.auth;

import az.healthtrail.identity.account.PersonLookup;
import az.healthtrail.identity.account.UserAccount;
import az.healthtrail.identity.account.UserAccountRepository;
import az.healthtrail.shared.web.NotFoundException;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * One-click login for presentations: no password typing on stage.
 * Exists only when {@code healthtrail.auth.demo-login} is true, and only for accounts with a {@code .demo} email,
 * so a real account can never be entered this way.
 */
@Service
@RequiredArgsConstructor
@ConditionalOnBooleanProperty("healthtrail.auth.demo-login")
public class DemoLoginService {

    static final String DEMO_EMAIL_SUFFIX = ".demo";

    private final UserAccountRepository accounts;
    private final PersonLookup people;
    private final AuthService auth;
    private final AuthMapper mapper;

    /** Patients first, then doctors, then lab staff. */
    @Transactional(readOnly = true)
    public List<UserDto> demoAccounts() {
        return accounts.findByEmailEndingWithAndEnabledTrue(DEMO_EMAIL_SUFFIX).stream()
                .sorted(Comparator.comparing(UserAccount::getRole).thenComparing(UserAccount::getEmail))
                .flatMap(account -> people.forAccount(account).map(p -> mapper.toDto(account, p)).stream())
                .toList();
    }

    @Transactional
    public TokenResponse logInAs(String userId) {
        UserAccount account = accounts.findById(userId)
                .filter(a -> a.isEnabled() && a.getEmail().endsWith(DEMO_EMAIL_SUFFIX))
                .orElseThrow(() -> new NotFoundException("Demo account", userId));
        return auth.startSession(account);
    }
}
