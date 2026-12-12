package az.healthtrail.identity.practitioner;

import az.healthtrail.identity.common.Sex;
import az.healthtrail.identity.organization.Organization;
import az.healthtrail.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** A doctor working at a clinic (FHIR Practitioner together with its PractitionerRole). */
@Entity
@Table(name = "practitioners")
public class Practitioner extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

    @Column(nullable = false, length = 200)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 8)
    private Sex sex;

    @Column(nullable = false, length = 80)
    private String specialty;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(nullable = false, columnDefinition = "text[]")
    private List<String> languages = new ArrayList<>();

    @Column(nullable = false, columnDefinition = "text")
    private String bio;

    @Column(name = "years_experience", nullable = false)
    private int yearsExperience;

    protected Practitioner() {
        // for JPA
    }

    public Practitioner(String id, Organization organization, String name, Sex sex, String specialty,
                        List<String> languages, String bio, int yearsExperience) {
        super(id);
        this.organization = Objects.requireNonNull(organization, "organization");
        if (!organization.isClinic()) {
            throw new IllegalArgumentException("A doctor must belong to a clinic, not " + organization.getType());
        }
        if (yearsExperience < 0) {
            throw new IllegalArgumentException("yearsExperience must not be negative");
        }
        this.name = Objects.requireNonNull(name, "name");
        this.sex = Objects.requireNonNull(sex, "sex");
        this.specialty = Objects.requireNonNull(specialty, "specialty");
        this.languages = new ArrayList<>(languages);
        this.bio = Objects.requireNonNullElse(bio, "");
        this.yearsExperience = yearsExperience;
    }

    public Organization getOrganization() {
        return organization;
    }

    public String getName() {
        return name;
    }

    public Sex getSex() {
        return sex;
    }

    public String getSpecialty() {
        return specialty;
    }

    public List<String> getLanguages() {
        return List.copyOf(languages);
    }

    public String getBio() {
        return bio;
    }

    public int getYearsExperience() {
        return yearsExperience;
    }
}
