package az.healthtrail.identity.account;

import az.healthtrail.shared.domain.BaseEntity;
import az.healthtrail.shared.domain.Ids;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * A long-lived token that gets a new short-lived access token without logging in again.
 * <ul>
 *   <li>Only a SHA-256 hash is stored, so a database leak does not leak usable tokens.</li>
 *   <li>Every use replaces the token (rotation). Tokens from one login share a {@code familyId}: if a used
 *       token shows up again it was stolen, and the whole family is revoked.</li>
 * </ul>
 */
@Entity
@Table(name = "refresh_tokens")
@Getter
@SuperBuilder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RefreshToken extends BaseEntity {

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(updatable = false)
    private UserAccount user;

    /** Hex-encoded SHA-256 of the token the client holds. */
    @Pattern(regexp = "[0-9a-f]{64}")
    @Column(updatable = false)
    private String tokenHash;

    @NotBlank
    @Column(updatable = false)
    private String familyId;

    @NotNull
    @Column(updatable = false)
    private Instant expiresAt;

    private Instant revokedAt;

    /** The first token of a new login. */
    public static RefreshToken issue(UserAccount user, String tokenHash, Instant expiresAt) {
        return builder().user(user).tokenHash(tokenHash).familyId(Ids.newId("rtf")).expiresAt(expiresAt).build();
    }

    /** The replacement handed out when this token is used: same family, so reuse can be traced. */
    public RefreshToken rotate(String newTokenHash, Instant newExpiresAt) {
        return builder().user(user).tokenHash(newTokenHash).familyId(familyId).expiresAt(newExpiresAt).build();
    }

    public boolean isUsable(Instant now) {
        return revokedAt == null && now.isBefore(expiresAt);
    }

    public void revoke(Instant when) {
        if (revokedAt == null) {
            revokedAt = when;
        }
    }

    @Override
    protected String idPrefix() {
        return "rt";
    }
}
