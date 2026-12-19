package az.healthtrail.consent.consent;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import az.healthtrail.consent.StubIdentity;
import az.healthtrail.shared.test.PostgresTestcontainer;
import az.healthtrail.shared.test.TestTokens;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@Import({PostgresTestcontainer.class, TestTokens.class})
class ConsentTest {

    @Autowired MockMvc mvc;
    @Autowired TestTokens tokens;

    @DynamicPropertySource
    static void identity(DynamicPropertyRegistry registry) {
        StubIdentity.register(registry);
    }

    @Test
    void aPatientSharesTheirRecordWithADoctor() throws Exception {
        share("pt-share1", """
                {"doctorId":"pr-hasanova","scope":"ALL","days":30}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.patientId").value("pt-share1"))
                .andExpect(jsonPath("$.patientName").value("Test Patient"))
                .andExpect(jsonPath("$.doctorName").value("Dr. Leyla Hasanova"))
                .andExpect(jsonPath("$.doctorOrganizationId").value("org-bcc"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.endsAt").exists());

        mvc.perform(get("/api/consents/shared-with-me").header("Authorization", doctor("pr-hasanova")))
                .andExpect(jsonPath("$[*].patientId", hasItem("pt-share1")));
    }

    @Test
    void untilRevokedHasNoEndDate() throws Exception {
        share("pt-share2", """
                {"doctorId":"pr-aliyev","scope":"LAB_RESULTS"}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.scope").value("LAB_RESULTS"))
                .andExpect(jsonPath("$.endsAt").doesNotExist());
    }

    @Test
    void revokingTakesTheDoctorsAccessAway() throws Exception {
        String id = JsonPath.read(share("pt-share3", """
                {"doctorId":"pr-hasanova","scope":"ALL"}""").andReturn().getResponse().getContentAsString(), "$.id");

        mvc.perform(delete("/api/consents/{id}", id).header("Authorization", patient("pt-share3")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REVOKED"));
        mvc.perform(get("/api/consents/shared-with-me").header("Authorization", doctor("pr-hasanova")))
                .andExpect(jsonPath("$[*].patientId", not(hasItem("pt-share3"))));
        mvc.perform(get("/api/consents").header("Authorization", patient("pt-share3")))
                .andExpect(jsonPath("$[0].status").value("REVOKED"));
    }

    @Test
    void sharingAgainReplacesTheEarlierConsent() throws Exception {
        share("pt-share4", """
                {"doctorId":"pr-aliyev","scope":"LAB_RESULTS"}""");
        share("pt-share4", """
                {"doctorId":"pr-aliyev","scope":"ALL"}""");
        mvc.perform(get("/api/consents").header("Authorization", patient("pt-share4")))
                .andExpect(jsonPath("$[0].scope").value("ALL"))
                .andExpect(jsonPath("$[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$[1].status").value("REVOKED"));
    }

    @Test
    void patientsCannotRevokeOthersConsents() throws Exception {
        String id = JsonPath.read(share("pt-share5", """
                {"doctorId":"pr-hasanova","scope":"ALL"}""").andReturn().getResponse().getContentAsString(), "$.id");
        mvc.perform(delete("/api/consents/{id}", id).header("Authorization", patient("pt-intruder")))
                .andExpect(status().isNotFound());
    }

    @Test
    void onlyRealDoctorsAndSensiblePeriods() throws Exception {
        share("pt-share6", """
                {"doctorId":"pr-nobody","scope":"ALL"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Unknown doctor: pr-nobody"));
        share("pt-share6", """
                {"doctorId":"pr-hasanova","scope":"ALL","days":0}""").andExpect(status().isBadRequest());
        share("pt-share6", """
                {"doctorId":"pr-hasanova","scope":"EVERYTHING"}""").andExpect(status().isBadRequest());
    }

    @Test
    void onlyPatientsShareAndOnlyDoctorsListTheirPatients() throws Exception {
        mvc.perform(post("/api/consents").contentType(MediaType.APPLICATION_JSON).header("Authorization", doctor("pr-aliyev"))
                        .content("""
                                {"doctorId":"pr-hasanova","scope":"ALL"}"""))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/consents/shared-with-me").header("Authorization", patient("pt-share7")))
                .andExpect(status().isForbidden());
    }

    private ResultActions share(String patientId, String body) throws Exception {
        return mvc.perform(post("/api/consents").contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", patient(patientId)).content(body));
    }

    private String patient(String id) {
        return tokens.bearer(tokens.patient(id));
    }

    private String doctor(String id) {
        return tokens.bearer(tokens.doctor(id, "org-x"));
    }
}
