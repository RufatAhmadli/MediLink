package az.healthtrail.records.timeline;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import az.healthtrail.records.StubConsent;
import az.healthtrail.shared.test.PostgresTestcontainer;
import az.healthtrail.shared.test.TestTokens;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/** Doctors read a record only with the patient's consent (asked from consent-service), using the demo history. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({PostgresTestcontainer.class, TestTokens.class})
class RecordAccessTest {

    @Autowired MockMvc mvc;
    @Autowired TestTokens tokens;

    @DynamicPropertySource
    static void consent(DynamicPropertyRegistry registry) {
        StubConsent.register(registry);
    }

    @AfterEach
    void consentIsUp() {
        StubConsent.down = false;
    }

    @Test
    void withoutConsentTheDoctorIsRefused() throws Exception {
        mvc.perform(get("/api/records/patients/pt-gunay/timeline").header("Authorization", doctor("pr-aliyev", "org-aile")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("This patient has not shared their record with you."));
    }

    @Test
    void theCheckTellsConsentWhoReadWhat() throws Exception {
        StubConsent.grant("pt-aysel", "pr-huseynova", "ALL");
        StubConsent.CHECKS.clear();

        mvc.perform(get("/api/records/patients/pt-aysel/trend").param("loinc", "2276-4")
                        .header("Authorization", doctor("pr-huseynova", "org-sahil")))
                .andExpect(status().isOk());

        assertThat(StubConsent.CHECKS).singleElement().asString()
                .contains("\"patientId\":\"pt-aysel\"", "\"doctorId\":\"pr-huseynova\"", "\"organizationId\":\"org-sahil\"",
                        "\"action\":\"VIEWED_TREND\"", "\"detail\":\"2276-4\"");
    }

    @Test
    void aLabResultsOnlyConsentHidesVisitSummaries() throws Exception {
        StubConsent.grant("pt-farid", "pr-aliyev", "LAB_RESULTS");
        mvc.perform(get("/api/records/patients/pt-farid/timeline").header("Authorization", doctor("pr-aliyev", "org-aile")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[*].kind", everyItem(is("LAB_RESULT"))));
    }

    @Test
    void ifConsentCannotBeCheckedNothingIsShown() throws Exception {
        StubConsent.grant("pt-elshad", "pr-aliyev", "ALL");
        StubConsent.down = true;
        mvc.perform(get("/api/records/patients/pt-elshad/timeline").header("Authorization", doctor("pr-aliyev", "org-aile")))
                .andExpect(status().isServiceUnavailable());
    }

    private String doctor(String id, String clinic) {
        return tokens.bearer(tokens.doctor(id, clinic));
    }
}
