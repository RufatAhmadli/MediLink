package az.healthtrail.lab.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import az.healthtrail.shared.test.PostgresTestcontainer;
import az.healthtrail.shared.test.TestTokens;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@Import({PostgresTestcontainer.class, TestTokens.class})
class CatalogControllerTest {

    @Autowired MockMvc mvc;
    @Autowired TestTokens tokens;
    @Autowired CatalogTestRepository tests;

    @Test
    void listsTheCatalogInOrderWithPanelComponents() throws Exception {
        mvc.perform(get("/api/lab/catalog").header("Authorization", tokens.bearer(tokens.patient("pt-elshad"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(10)))
                .andExpect(jsonPath("$[0].id").value("hba1c"))
                .andExpect(jsonPath("$[0].priceAzn").value(18.0))
                .andExpect(jsonPath("$[0].components[0].unit").value("%"))
                .andExpect(jsonPath("$[0].components[0].refHigh").value(5.6))
                .andExpect(jsonPath("$[?(@.id == 'lipid')].components[*].loinc", contains("2093-3", "2089-1", "2571-8")));
    }

    @Test
    void needsALogin() throws Exception {
        mvc.perform(get("/api/lab/catalog")).andExpect(status().isUnauthorized());
    }

    @Test
    void interpretsValuesAgainstTheReferenceRange() {
        TestDefinition hba1c = tests.findAllByIdIn(java.util.List.of("hba1c")).getFirst().getComponents().getFirst();
        assertThat(hba1c.interpret(new BigDecimal("7.2"))).isEqualTo(Interpretation.HIGH);
        assertThat(hba1c.interpret(new BigDecimal("5.6"))).isEqualTo(Interpretation.NORMAL);
        assertThat(hba1c.interpret(new BigDecimal("3.9"))).isEqualTo(Interpretation.LOW);
        assertThat(hba1c.round(new BigDecimal("7.25"))).isEqualByComparingTo("7.3");
    }
}
