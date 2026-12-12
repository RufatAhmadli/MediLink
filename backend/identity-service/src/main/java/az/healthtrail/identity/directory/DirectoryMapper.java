package az.healthtrail.identity.directory;

import az.healthtrail.identity.common.Sex;
import az.healthtrail.identity.organization.Organization;
import az.healthtrail.identity.organization.OrganizationType;
import az.healthtrail.identity.practitioner.Practitioner;
import az.healthtrail.shared.mapping.SharedMapperConfig;
import java.util.Locale;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = SharedMapperConfig.class)
public interface DirectoryMapper {

    /** {@code partner} is not stored on the organization: it comes from its subscription. */
    OrganizationDto toDto(Organization organization, boolean partner);

    @Mapping(target = "organizationId", source = "organization.id")
    PractitionerDto toDto(Practitioner practitioner);

    // The frontend uses lowercase values: "clinic", "lab", "male", "female".
    default String toJson(OrganizationType type) {
        return type.name().toLowerCase(Locale.ROOT);
    }

    default String toJson(Sex sex) {
        return sex.name().toLowerCase(Locale.ROOT);
    }
}
