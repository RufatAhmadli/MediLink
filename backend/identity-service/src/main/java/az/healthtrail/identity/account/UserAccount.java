package az.healthtrail.identity.account;

import az.healthtrail.identity.organization.Organization;
import az.healthtrail.identity.patient.Patient;
import az.healthtrail.identity.practitioner.Practitioner;
import az.healthtrail.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;

/**
 * A login. Each account is linked to exactly what its role needs (the database enforces this too):
 * a patient account to a patient, a doctor account to a doctor and their clinic, a lab-staff account to a lab.
 */
@Entity
@Table(name = "user_accounts")
public class UserAccount extends BaseEntity {

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    /** BCrypt hash. The password itself is never stored. */
    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Role role;

    @Column(name = "display_name", nullable = false, length = 200)
    private String displayName;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "patient_id", unique = true)
    private Patient patient;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "practitioner_id", unique = true)
    private Practitioner practitioner;

    /** The doctor's clinic or the staff member's lab. Goes into the login token for plan checks. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organization_id")
    private Organization organization;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    protected UserAccount() {
        // for JPA
    }

    private UserAccount(String id, String email, String passwordHash, Role role, String displayName) {
        super(id);
        this.email = normalizeEmail(email);
        this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash");
        this.role = role;
        this.displayName = Objects.requireNonNull(displayName, "displayName");
    }

    public static UserAccount forPatient(String id, String email, String passwordHash, Patient patient) {
        UserAccount account = new UserAccount(id, email, passwordHash, Role.PATIENT, patient.getName());
        account.patient = patient;
        return account;
    }

    public static UserAccount forDoctor(String id, String email, String passwordHash, Practitioner practitioner) {
        UserAccount account = new UserAccount(id, email, passwordHash, Role.DOCTOR, practitioner.getName());
        account.practitioner = practitioner;
        account.organization = practitioner.getOrganization();
        return account;
    }

    public static UserAccount forLabStaff(String id, String email, String passwordHash, Organization lab) {
        if (!lab.isLab()) {
            throw new IllegalArgumentException("Lab staff must belong to a lab, not " + lab.getType());
        }
        UserAccount account = new UserAccount(id, email, passwordHash, Role.LAB_STAFF, lab.getName());
        account.organization = lab;
        return account;
    }

    public static String normalizeEmail(String email) {
        return Objects.requireNonNull(email, "email").trim().toLowerCase(Locale.ROOT);
    }

    /**
     * The id of what this account acts as: the patient id, the doctor's practitioner id or the lab id.
     * The frontend calls this {@code refId}.
     */
    public String subjectId() {
        return switch (role) {
            case PATIENT -> patient.getId();
            case DOCTOR -> practitioner.getId();
            case LAB_STAFF -> organization.getId();
        };
    }

    public void recordLogin(Instant when) {
        lastLoginAt = Objects.requireNonNull(when, "when");
    }

    public void changePasswordHash(String newPasswordHash) {
        passwordHash = Objects.requireNonNull(newPasswordHash, "newPasswordHash");
    }

    public void disable() {
        enabled = false;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Patient getPatient() {
        return patient;
    }

    public Practitioner getPractitioner() {
        return practitioner;
    }

    public Organization getOrganization() {
        return organization;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public Instant getLastLoginAt() {
        return lastLoginAt;
    }
}
