package az.healthtrail.lab.catalog;

import java.math.BigDecimal;
import java.util.List;

/** A test in the catalog. {@code components} are the values a lab enters when publishing it. */
public record CatalogTestDto(String id, String name, String loinc, BigDecimal priceAzn, List<AnalyteDto> components) {
}
