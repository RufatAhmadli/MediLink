package az.healthtrail.lab.catalog;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The tests labs offer. Open to anyone logged in: patients see prices, lab staff pick tests to publish. */
@RestController
@RequestMapping("/api/lab/catalog")
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CatalogController {

    private final CatalogTestRepository tests;
    private final CatalogMapper mapper;

    @GetMapping
    public List<CatalogTestDto> list() {
        return mapper.toDtos(tests.findAllByOrderBySortOrder());
    }
}
