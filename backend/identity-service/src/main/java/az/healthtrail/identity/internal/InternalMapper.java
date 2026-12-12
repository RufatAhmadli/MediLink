package az.healthtrail.identity.internal;

import az.healthtrail.identity.common.Sex;
import az.healthtrail.identity.patient.Patient;
import az.healthtrail.shared.mapping.SharedMapperConfig;
import java.util.Locale;
import org.mapstruct.Mapper;

@Mapper(config = SharedMapperConfig.class)
public interface InternalMapper {

    PatientSummaryDto toSummary(Patient patient);

    default String toJson(Sex sex) {
        return sex.name().toLowerCase(Locale.ROOT);
    }
}
