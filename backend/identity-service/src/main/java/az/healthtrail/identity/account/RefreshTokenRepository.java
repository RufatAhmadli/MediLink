package az.healthtrail.identity.account;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, String> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    /** Revokes every token from one login, used when a stolen (already-used) token is detected. */
    @Modifying
    @Query("update RefreshToken t set t.revokedAt = :when where t.familyId = :familyId and t.revokedAt is null")
    int revokeFamily(String familyId, Instant when);

    /** Log out everywhere. */
    @Modifying
    @Query("update RefreshToken t set t.revokedAt = :when where t.user.id = :userId and t.revokedAt is null")
    int revokeAllForUser(String userId, Instant when);
}
