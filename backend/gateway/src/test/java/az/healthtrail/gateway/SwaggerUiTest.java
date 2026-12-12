package az.healthtrail.gateway;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class SwaggerUiTest {

    @Autowired MockMvc mvc;

    @Test
    void rootOpensTheDocs() throws Exception {
        mvc.perform(get("/")).andExpect(redirectedUrl("/swagger-ui.html"));
    }

    @Test
    void swaggerUiListsEveryService() throws Exception {
        mvc.perform(get("/v3/api-docs/swagger-config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.urls[*].name").value(containsInAnyOrder(
                        "identity", "lab", "records", "consent", "booking")))
                .andExpect(jsonPath("$.urls[?(@.name == 'identity')].url").value("/api-docs/identity"))
                .andExpect(jsonPath("$['urls.primaryName']").value("identity"));   // selected when the page opens
    }

    @Test
    void swaggerUiPageIsServed() throws Exception {
        mvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("swagger-ui")));
    }
}
