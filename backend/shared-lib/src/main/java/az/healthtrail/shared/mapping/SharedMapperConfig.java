package az.healthtrail.shared.mapping;

import org.mapstruct.MapperConfig;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

/**
 * Settings for every MapStruct mapper: {@code @Mapper(config = SharedMapperConfig.class)}.
 * Mappers become Spring beans, and a DTO field nobody maps fails the build instead of staying empty.
 */
@MapperConfig(
        componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface SharedMapperConfig {
}
