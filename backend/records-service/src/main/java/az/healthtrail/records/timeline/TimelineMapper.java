package az.healthtrail.records.timeline;

import az.healthtrail.records.result.LabResult;
import az.healthtrail.records.result.ResultObservation;
import az.healthtrail.shared.mapping.SharedMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = SharedMapperConfig.class)
public interface TimelineMapper {

    @Mapping(target = "verified", source = "signed")
    LabResultDto toDto(LabResult result);

    ObservationDto toDto(ResultObservation observation);
}
