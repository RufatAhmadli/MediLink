package az.healthtrail.records.result;

import az.healthtrail.shared.mapping.SharedMapperConfig;
import az.healthtrail.shared.mapping.ToNewEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = SharedMapperConfig.class)
public interface LabResultMapper {

    @ToNewEntity
    @Mapping(target = "id", source = "message.reportId")
    @Mapping(target = "sourceEventId", source = "eventId")
    LabResult toEntity(LabResultMessage message, String eventId);

    @ToNewEntity
    @Mapping(target = "id", ignore = true)   // generated on save
    ResultObservation toEntity(LabResultMessage.Observation observation);
}
