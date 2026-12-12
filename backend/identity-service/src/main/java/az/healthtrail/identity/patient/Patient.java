package az.healthtrail.identity.patient;

import az.healthtrail.identity.account.Role;
import az.healthtrail.identity.account.UserAccount;
import az.healthtrail.identity.common.Sex;
import az.healthtrail.shared.domain.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * A patient (FHIR Patient). Only who they are lives here; their medical data lives in records-service
 * and is shared only with their consent.
 */
@Entity
@Table(name = "patients")
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Patient extends BaseEntity {

    @NotBlank
    @Size(max = 200)
    private String name;

    @NotNull
    @Past
    private LocalDate birthDate;

    @NotNull
    @Enumerated(EnumType.STRING)
    private Sex sex;

    /** Patients sign up with their phone number, so it is unique. */
    @NotBlank
    @Size(max = 40)
    private String phone;

    @Email
    @Size(max = 254)
    private String email;

    /** HealthTrail patient number shown on the patient's card. */
    @NotBlank
    @Setter(AccessLevel.NONE)
    @Pattern(regexp = "MDL-\\d{4}-\\d{4}")
    private String identifier;

    @NotBlank
    @Size(max = 80)
    private String area;

    /** Patients always have a login: they create their own profile when they sign up. */
    @NotNull
    @Setter(AccessLevel.NONE)
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(unique = true, updatable = false)
    private UserAccount userAccount;

    @PrePersist
    @PreUpdate
    void normalizeEmail() {
        email = email == null || email.isBlank() ? null : UserAccount.normalizeEmail(email);
    }

    @AssertTrue(message = "a patient needs a PATIENT account")
    boolean isAccountRoleValid() {
        return userAccount == null || userAccount.getRole() == Role.PATIENT;
    }

    @Override
    protected String idPrefix() {
        return "pt";
    }
}
