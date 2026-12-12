package az.healthtrail.identity.organization;

import az.healthtrail.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.Objects;

/**
 * A private clinic or an independent lab (FHIR Organization). It becomes a HealthTrail partner
 * by taking out a {@link Subscription}.
 */
@Entity
@Table(name = "organizations")
public class Organization extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private OrganizationType type;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(name = "short_name", nullable = false, length = 80)
    private String shortName;

    /** Baku district, e.g. Nasimi. */
    @Column(nullable = false, length = 80)
    private String area;

    @Column(nullable = false, length = 300)
    private String address;

    @Column(nullable = false, length = 40)
    private String phone;

    protected Organization() {
        // for JPA
    }

    public Organization(String id, OrganizationType type, String name, String shortName,
                        String area, String address, String phone) {
        super(id);
        this.type = Objects.requireNonNull(type, "type");
        this.name = Objects.requireNonNull(name, "name");
        this.shortName = Objects.requireNonNull(shortName, "shortName");
        this.area = Objects.requireNonNull(area, "area");
        this.address = Objects.requireNonNull(address, "address");
        this.phone = Objects.requireNonNull(phone, "phone");
    }

    public OrganizationType getType() {
        return type;
    }

    public boolean isLab() {
        return type == OrganizationType.LAB;
    }

    public boolean isClinic() {
        return type == OrganizationType.CLINIC;
    }

    public String getName() {
        return name;
    }

    public String getShortName() {
        return shortName;
    }

    public String getArea() {
        return area;
    }

    public String getAddress() {
        return address;
    }

    public String getPhone() {
        return phone;
    }
}
