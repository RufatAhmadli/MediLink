package az.healthtrail.identity.patient;

import az.healthtrail.identity.common.Sex;
import az.healthtrail.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;

/**
 * A patient (FHIR Patient). Only who they are lives here; their medical data lives in records-service
 * and is shared only with their consent.
 */
@Entity
@Table(name = "patients")
public class Patient extends BaseEntity {

    @Column(nullable = false, length = 200)
    private String name;

    @Column(name = "birth_date", nullable = false)
    private LocalDate birthDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 8)
    private Sex sex;

    /** Patients sign up with their phone number, so it is unique. */
    @Column(nullable = false, unique = true, length = 40)
    private String phone;

    @Column(unique = true, length = 254)
    private String email;

    /** HealthTrail patient number shown on the patient's card, e.g. MDL-1043-7720. */
    @Column(nullable = false, unique = true, length = 20)
    private String identifier;

    @Column(nullable = false, length = 80)
    private String area;

    protected Patient() {
        // for JPA
    }

    public Patient(String id, String name, LocalDate birthDate, Sex sex, String phone, String email,
                   String identifier, String area) {
        super(id);
        this.name = Objects.requireNonNull(name, "name");
        this.birthDate = Objects.requireNonNull(birthDate, "birthDate");
        if (birthDate.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("birthDate is in the future");
        }
        this.sex = Objects.requireNonNull(sex, "sex");
        this.phone = Objects.requireNonNull(phone, "phone");
        this.email = email == null || email.isBlank() ? null : email.trim().toLowerCase(Locale.ROOT);
        this.identifier = Objects.requireNonNull(identifier, "identifier");
        this.area = Objects.requireNonNull(area, "area");
    }

    public String getName() {
        return name;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public Sex getSex() {
        return sex;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }

    public String getIdentifier() {
        return identifier;
    }

    public String getArea() {
        return area;
    }
}
