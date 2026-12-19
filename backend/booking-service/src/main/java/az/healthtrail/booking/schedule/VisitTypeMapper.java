package az.healthtrail.booking.schedule;

import az.healthtrail.shared.mapping.SharedMapperConfig;
import org.mapstruct.Mapper;

@Mapper(config = SharedMapperConfig.class)
public interface VisitTypeMapper {

    VisitTypeDto toDto(VisitType visitType);
}
