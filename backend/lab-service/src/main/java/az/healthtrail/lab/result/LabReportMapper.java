package az.healthtrail.lab.result;

import az.healthtrail.shared.mapping.SharedMapperConfig;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = SharedMapperConfig.class)
public interface LabReportMapper {

    LabReportDto toDto(LabReport report);

    List<LabReportDto> toDtos(List<LabReport> reports);

    ObservationDto toDto(Observation observation);

    @Mapping(target = "reportId", source = "id")
    LabResultMessage toMessage(LabReport report);

    @Mapping(target = "reportId", source = "report.id")
    @Mapping(target = "signedBy", source = "report.performerName")
    @Mapping(target = "signedAt", source = "report.issuedAt")
    @Mapping(target = "keyId", source = "report.signingKeyId")
    VerificationDto toVerification(LabReport report, boolean valid);
}
