package az.healthtrail.consent.consent;

import az.healthtrail.shared.mapping.SharedMapperConfig;
import java.time.Instant;
import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = SharedMapperConfig.class)
public interface ConsentMapper {

    @Mapping(target = "status", expression = "java(consent.statusAt(now))")
    ConsentDto toDto(Consent consent, @Context Instant now);
}
