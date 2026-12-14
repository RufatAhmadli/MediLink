package az.healthtrail.records.summary;

import az.healthtrail.shared.mapping.SharedMapperConfig;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper(config = SharedMapperConfig.class)
public interface VisitSummaryMapper {

    VisitSummaryDto toDto(VisitSummary summary);

    List<VisitSummaryDto> toDtos(List<VisitSummary> summaries);
}
