package az.healthtrail.identity.labstaff;

import az.healthtrail.identity.account.Role;
import az.healthtrail.identity.account.UserAccount;
import az.healthtrail.identity.organization.Organization;
import az.healthtrail.shared.domain.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/** A person working at a lab, who publishes results. Every published result can be traced to one of them. */
@Entity
@Table(name = "lab_staff")
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LabStaff extends BaseEntity {

    @NotBlank
    @Size(max = 200)
    private String name;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Organization lab;

    @NotNull
    @Setter(AccessLevel.NONE)
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(unique = true, updatable = false)
    private UserAccount userAccount;

    @AssertTrue(message = "lab staff must work at a lab")
    boolean isAtLab() {
        return lab == null || lab.isLab();
    }

    @AssertTrue(message = "lab staff need a LAB_STAFF account")
    boolean isAccountRoleValid() {
        return userAccount == null || userAccount.getRole() == Role.LAB_STAFF;
    }

    @Override
    protected String idPrefix() {
        return "ls";
    }
}
