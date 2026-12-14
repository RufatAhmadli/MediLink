package az.healthtrail.lab.catalog;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

/** A test a patient can order, e.g. "Lipid panel", and the analytes it measures. Reference data. */
@Entity
@Immutable
@Table(name = "catalog_tests")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CatalogTest {

    @Id
    private String id;

    private String name;

    /** LOINC code of the whole test or panel. */
    private String loinc;

    private BigDecimal priceAzn;

    private short sortOrder;

    @ManyToMany
    @JoinTable(name = "catalog_test_components",
            joinColumns = @JoinColumn(name = "catalog_test_id"),
            inverseJoinColumns = @JoinColumn(name = "loinc"))
    @OrderColumn(name = "position")
    private List<TestDefinition> components = new ArrayList<>();
}
