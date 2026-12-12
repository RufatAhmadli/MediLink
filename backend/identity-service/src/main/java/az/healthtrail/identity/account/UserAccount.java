package az.healthtrail.identity.account;

import az.healthtrail.shared.domain.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.Locale;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * A login: credentials and role only. The person behind it (a {@code Patient}, {@code Practitioner}
 * or {@code LabStaff}) points to this account, not the other way round.
 */
@Entity
@Table(name = "user_accounts")
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserAccount extends BaseEntity {

    @NotBlank
    @Email
    @Size(max = 254)
    private String email;

    /** BCrypt hash. The password itself is never stored. */
    @NotBlank
    private String passwordHash;

    @NotNull
    @Setter(AccessLevel.NONE)
    @Enumerated(EnumType.STRING)
    private Role role;

    @Builder.Default
    private boolean enabled = true;

    private Instant lastLoginAt;

    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    @PrePersist
    @PreUpdate
    void normalize() {
        email = normalizeEmail(email);
    }

    @Override
    protected String idPrefix() {
        return "u";
    }
}
