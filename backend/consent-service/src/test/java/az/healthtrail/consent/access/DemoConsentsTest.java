package az.healthtrail.consent.access;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import az.healthtrail.shared.test.PostgresTestcontainer;
import az.healthtrail.shared.test.TestTokens;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

/** The demo consents and access log (changeset 003, context "demo") the pitch starts from. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({PostgresTestcontainer.class, TestTokens.class})
class DemoConsentsTest {

    @Autowired MockMvc mvc;
    @Autowired TestTokens tokens;

    @Test
    void elshadSharesWithDrAliyevAndHisConsentForDrHasanovaHasExpired() throws Exception {
        mvc.perform(get("/api/consents").header("Authorization", tokens.bearer(tokens.patient("pt-elshad"))))
                .andExpect(jsonPath("$[*].doctorId", contains("pr-hasanova", "pr-aliyev")))
                .andExpect(jsonPath("$[*].status", contains("EXPIRED", "ACTIVE")));
    }

    @Test
    void drHasanovaSeesFaridButNotElshad() throws Exception {
        mvc.perform(get("/api/consents/shared-with-me").header("Authorization", tokens.bearer(tokens.doctor("pr-hasanova", "org-bcc"))))
                .andExpect(jsonPath("$[*].patientId", hasItem("pt-farid")))
                .andExpect(jsonPath("$[*].patientId", not(hasItem("pt-elshad"))));
    }

    @Test
    void elshadSeesWhoReadHisRecord() throws Exception {
        mvc.perform(get("/api/access-log").header("Authorization", tokens.bearer(tokens.patient("pt-elshad"))))
                .andExpect(jsonPath("$.length()").value(7))
                .andExpect(jsonPath("$[0].doctorName").value("Dr. Rauf Aliyev"))
                .andExpect(jsonPath("$[0].detail").value("4548-4"))
                .andExpect(jsonPath("$[*].doctorName", hasItems("Dr. Rauf Aliyev", "Dr. Leyla Hasanova")));
    }
}
