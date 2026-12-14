package az.healthtrail.consent.access;

import az.healthtrail.shared.mapping.SharedMapperConfig;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper(config = SharedMapperConfig.class)
public interface AccessEventMapper {

    AccessEventDto toDto(AccessEvent event);

    List<AccessEventDto> toDtos(List<AccessEvent> events);
}
