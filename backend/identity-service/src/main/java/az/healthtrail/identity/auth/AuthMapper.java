package az.healthtrail.identity.auth;

import az.healthtrail.identity.account.Person;
import az.healthtrail.identity.account.Role;
import az.healthtrail.identity.account.UserAccount;
import az.healthtrail.shared.mapping.SharedMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = SharedMapperConfig.class)
public interface AuthMapper {

    @Mapping(target = "id", source = "account.id")
    @Mapping(target = "email", source = "account.email")
    @Mapping(target = "role", source = "account.role")
    @Mapping(target = "displayName", source = "person.name")
    @Mapping(target = "personId", source = "person.id")
    @Mapping(target = "organizationId", source = "person.organizationId")
    UserDto toDto(UserAccount account, Person person);

    default String toJson(Role role) {
        return role.clientName();
    }
}
