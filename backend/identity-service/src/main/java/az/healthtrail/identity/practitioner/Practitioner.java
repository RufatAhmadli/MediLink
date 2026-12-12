package az.healthtrail.identity.practitioner;

import az.healthtrail.identity.account.Role;
import az.healthtrail.identity.account.UserAccount;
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
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** A doctor working at a clinic (FHIR Practitioner together with its PractitionerRole). */
@Entity
@Table(name = "practitioners")
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Practitioner extends BaseEntity {

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Organization organization;

    @NotBlank
    @Size(max = 200)
    private String name;

    @NotNull
    @Enumerated(EnumType.STRING)
    private Sex sex;

    @NotBlank
    @Size(max = 80)
    private String specialty;

    @Builder.Default
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(columnDefinition = "text[]")
    private List<String> languages = new ArrayList<>();

    @NotNull
    @Builder.Default
    @Column(columnDefinition = "text")
    private String bio = "";

    @PositiveOrZero
    private int yearsExperience;

    /** Null while the doctor is only listed in the directory and has no login yet. */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(unique = true)
    private UserAccount userAccount;

    @AssertTrue(message = "a doctor must belong to a clinic")
    boolean isAtClinic() {
        return organization == null || organization.isClinic();
    }

    @AssertTrue(message = "a doctor needs a DOCTOR account")
    boolean isAccountRoleValid() {
        return userAccount == null || userAccount.getRole() == Role.DOCTOR;
    }

    @Override
    protected String idPrefix() {
        return "pr";
    }
}
