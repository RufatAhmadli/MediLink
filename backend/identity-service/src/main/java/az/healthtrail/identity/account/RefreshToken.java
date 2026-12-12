package az.healthtrail.identity.account;

import az.healthtrail.shared.domain.BaseEntity;
import az.healthtrail.shared.domain.Ids;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;

/**
 * A long-lived token that gets a new short-lived access token without logging in again.
 *
 * <ul>
 *   <li>Only a SHA-256 hash is stored, so a database leak does not leak usable tokens.</li>
 *   <li>Every use replaces the token with a new one (rotation). All tokens from one login share a
 *       {@code familyId}: if an already-used token shows up again it was stolen, and the whole family
 *       is revoked.</li>
 * </ul>
 */
@Entity
@Table(name = "refresh_tokens")
public class RefreshToken extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private UserAccount user;

    /** Hex-encoded SHA-256 of the token the client holds. */
    @Column(name = "token_hash", nullable = false, unique = true, length = 64, updatable = false)
    private String tokenHash;

    @Column(name = "family_id", nullable = false, length = 40, updatable = false)
    private String familyId;

    @Column(name = "expires_at", nullable = false, updatable = false)
    private Instant expiresAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    protected RefreshToken() {
        // for JPA
    }

    private RefreshToken(UserAccount user, String tokenHash, String familyId, Instant expiresAt) {
        super(Ids.newId("rt"));
        this.user = Objects.requireNonNull(user, "user");
        if (tokenHash == null || !tokenHash.matches("[0-9a-f]{64}")) {
            throw new IllegalArgumentException("tokenHash must be a hex SHA-256 hash");
        }
        this.tokenHash = tokenHash;
        this.familyId = Objects.requireNonNull(familyId, "familyId");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt");
    }

    /** The first token of a new login. */
    public static RefreshToken issue(UserAccount user, String tokenHash, Instant expiresAt) {
        return new RefreshToken(user, tokenHash, Ids.newId("rtf"), expiresAt);
    }

    /** The replacement handed out when this token is used. Same family, so reuse can be traced. */
    public RefreshToken rotate(String newTokenHash, Instant newExpiresAt) {
        return new RefreshToken(user, newTokenHash, familyId, newExpiresAt);
    }

    public boolean isUsable(Instant now) {
        return revokedAt == null && now.isBefore(expiresAt);
    }

    public void revoke(Instant when) {
        if (revokedAt == null) {
            revokedAt = Objects.requireNonNull(when, "when");
        }
    }

    public UserAccount getUser() {
        return user;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public String getFamilyId() {
        return familyId;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }
}
