package az.healthtrail.identity.account;

import az.healthtrail.identity.organization.Organization;
import az.healthtrail.identity.patient.Patient;
import az.healthtrail.identity.practitioner.Practitioner;
import az.healthtrail.shared.domain.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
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
 * A login. Each account is linked to exactly what its role needs (the database enforces this too):
 * a patient account to a patient, a doctor account to a doctor and their clinic, a lab-staff account to a lab.
 * Create accounts with {@link #forPatient}, {@link #forDoctor} or {@link #forLabStaff}.
 */
@Entity
@Table(name = "user_accounts")
@Getter
@SuperBuilder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserAccount extends BaseEntity {

    @NotBlank
    @Email
    @Size(max = 254)
    private String email;

    /** BCrypt hash. The password itself is never stored. */
    @Setter
    @NotBlank
    private String passwordHash;

    @NotNull
    @Enumerated(EnumType.STRING)
    private Role role;

    @Setter
    @NotBlank
    @Size(max = 200)
    private String displayName;

    @OneToOne(fetch = FetchType.LAZY)
    private Patient patient;

    @OneToOne(fetch = FetchType.LAZY)
    private Practitioner practitioner;

    /** The doctor's clinic or the staff member's lab. Goes into the login token for plan checks. */
    @ManyToOne(fetch = FetchType.LAZY)
    private Organization organization;

    @Setter
    @Builder.Default
    private boolean enabled = true;

    @Setter
    private Instant lastLoginAt;

    public static UserAccount forPatient(String id, String email, String passwordHash, Patient patient) {
        return builder().id(id).email(email).passwordHash(passwordHash).role(Role.PATIENT)
                .displayName(patient.getName()).patient(patient).build();
    }

    public static UserAccount forDoctor(String id, String email, String passwordHash, Practitioner practitioner) {
        return builder().id(id).email(email).passwordHash(passwordHash).role(Role.DOCTOR)
                .displayName(practitioner.getName()).practitioner(practitioner)
                .organization(practitioner.getOrganization()).build();
    }

    public static UserAccount forLabStaff(String id, String email, String passwordHash, Organization lab) {
        if (!lab.isLab()) {
            throw new IllegalArgumentException("Lab staff must belong to a lab, not " + lab.getType());
        }
        return builder().id(id).email(email).passwordHash(passwordHash).role(Role.LAB_STAFF)
                .displayName(lab.getName()).organization(lab).build();
    }

    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /** The id this account acts as: patient id, practitioner id or lab id (the frontend's {@code refId}). */
    public String subjectId() {
        return switch (role) {
            case PATIENT -> patient.getId();
            case DOCTOR -> practitioner.getId();
            case LAB_STAFF -> organization.getId();
        };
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
