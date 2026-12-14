package az.healthtrail.records.timeline;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import az.healthtrail.records.StubConsent;
import az.healthtrail.shared.test.PostgresTestcontainer;
import az.healthtrail.shared.test.TestTokens;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/** The demo history (changeset 003, context "demo") the pitch starts from. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({PostgresTestcontainer.class, TestTokens.class})
class DemoHistoryTest {

    @Autowired MockMvc mvc;
    @Autowired TestTokens tokens;

    @DynamicPropertySource
    static void consent(DynamicPropertyRegistry registry) {
        StubConsent.register(registry);
    }

    @Test
    void elshadHasTwoYearsOfResultsFromThreeLabsAndFourVisits() throws Exception {
        mvc.perform(get("/api/records/me/timeline").header("Authorization", tokens.bearer(tokens.patient("pt-elshad"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.kind == 'LAB_RESULT')].labResult.id", hasItems("rep-hist-elshad-01", "rep-hist-elshad-08")))
                .andExpect(jsonPath("$[?(@.kind == 'LAB_RESULT')]", hasSize(8)))
                .andExpect(jsonPath("$[?(@.kind == 'VISIT_SUMMARY')]", hasSize(4)))
                .andExpect(jsonPath("$[?(@.kind == 'LAB_RESULT')].labResult.verified", everyItem(is(false))));
    }

    @Test
    void hisHbA1cTrendCrossesThreeLabs() throws Exception {
        mvc.perform(get("/api/records/me/trend").param("loinc", "4548-4")
                        .header("Authorization", tokens.bearer(tokens.patient("pt-elshad"))))
                .andExpect(jsonPath("$[*].value", contains(8.6, 8.2, 7.7, 7.4, 7.1, 6.9, 7.2)))
                .andExpect(jsonPath("$[*].labId", hasItems("lab-merkez", "lab-caspian", "lab-nur")))
                .andExpect(jsonPath("$[*].interpretation", everyItem(is("HIGH"))));
    }

    @Test
    void creatinineRisesAboveTheRangeInTheLatestResult() throws Exception {
        StubConsent.grant("pt-elshad", "pr-hasanova", "ALL");
        mvc.perform(get("/api/records/patients/pt-elshad/trend").param("loinc", "2160-0")
                        .header("Authorization", tokens.bearer(tokens.doctor("pr-hasanova", "org-bcc"))))
                .andExpect(jsonPath("$[-1].value").value(118))
                .andExpect(jsonPath("$[-1].interpretation").value("HIGH"));
    }

    @Test
    void ayselsLowIronIsMarked() throws Exception {
        mvc.perform(get("/api/records/me/trend").param("loinc", "2276-4")
                        .header("Authorization", tokens.bearer(tokens.patient("pt-aysel"))))
                .andExpect(jsonPath("$[*].interpretation", contains("NORMAL", "NORMAL", "NORMAL", "LOW", "LOW", "NORMAL")));
    }
}
