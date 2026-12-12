package az.healthtrail.identity.account;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserAccountRepository extends JpaRepository<UserAccount, String> {

    /** Pass an email through {@link UserAccount#normalizeEmail(String)} first. */
    Optional<UserAccount> findByEmail(String normalizedEmail);

    boolean existsByEmail(String normalizedEmail);

    /** Demo accounts all use a {@code .demo} email domain. */
    List<UserAccount> findByEmailEndingWithAndEnabledTrue(String suffix);
}
