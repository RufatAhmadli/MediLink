package az.healthtrail.identity.organization;

import az.healthtrail.shared.domain.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/** A private clinic or an independent lab (FHIR Organization). Becomes a partner by taking a {@link Subscription}. */
@Entity
@Table(name = "organizations")
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Organization extends BaseEntity {

    @NotNull
    @Setter(AccessLevel.NONE)
    @Enumerated(EnumType.STRING)
    private OrganizationType type;

    @NotBlank
    @Size(max = 200)
    private String name;

    @NotBlank
    @Size(max = 80)
    private String shortName;

    /** Baku district, e.g. Nasimi. */
    @NotBlank
    @Size(max = 80)
    private String area;

    @NotBlank
    @Size(max = 300)
    private String address;

    @NotBlank
    @Size(max = 40)
    private String phone;

    public boolean isLab() {
        return type == OrganizationType.LAB;
    }

    public boolean isClinic() {
        return type == OrganizationType.CLINIC;
    }

    @Override
    protected String idPrefix() {
        return isLab() ? "lab" : "org";
    }
}
