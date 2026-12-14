package az.healthtrail.lab.catalog;

import az.healthtrail.shared.mapping.SharedMapperConfig;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper(config = SharedMapperConfig.class)
public interface CatalogMapper {

    CatalogTestDto toDto(CatalogTest test);

    List<CatalogTestDto> toDtos(List<CatalogTest> tests);

    AnalyteDto toDto(TestDefinition definition);
}
