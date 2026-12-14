package az.healthtrail.lab.catalog;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CatalogTestRepository extends JpaRepository<CatalogTest, String> {

    @EntityGraph(attributePaths = "components")
    List<CatalogTest> findAllByOrderBySortOrder();

    @EntityGraph(attributePaths = "components")
    List<CatalogTest> findAllByIdIn(Collection<String> ids);
}
