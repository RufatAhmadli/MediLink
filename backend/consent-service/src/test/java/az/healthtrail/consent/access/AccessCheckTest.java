package az.healthtrail.consent.access;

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

/** records-service asks before each doctor read; the patient sees the reads in their access log. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({PostgresTestcontainer.class, TestTokens.class})
class AccessCheckTest {

    @Autowired MockMvc mvc;
    @Autowired TestTokens tokens;

    @DynamicPropertySource
    static void identity(DynamicPropertyRegistry registry) {
        StubIdentity.register(registry);
    }

    @Test
    void withoutConsentTheDoctorIsRefusedAndNothingIsLogged() throws Exception {
        check("pt-acc1", "pr-hasanova", "VIEWED_TIMELINE")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allowed").value(false));
        mvc.perform(get("/api/access-log").header("Authorization", tokens.bearer(tokens.patient("pt-acc1"))))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void withConsentTheReadIsAllowedAndLogged() throws Exception {
        String consentId = share("pt-acc2", "pr-hasanova", "LAB_RESULTS");

        check("pt-acc2", "pr-hasanova", "VIEWED_TIMELINE")
                .andExpect(jsonPath("$.allowed").value(true))
                .andExpect(jsonPath("$.scope").value("LAB_RESULTS"))
                .andExpect(jsonPath("$.consentId").value(consentId));
        check("pt-acc2", "pr-aliyev", "VIEWED_TIMELINE").andExpect(jsonPath("$.allowed").value(false));

        mvc.perform(get("/api/access-log").header("Authorization", tokens.bearer(tokens.patient("pt-acc2"))))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].doctorName").value("Dr. Leyla Hasanova"))
                .andExpect(jsonPath("$[0].organizationId").value("org-bcc"))
                .andExpect(jsonPath("$[0].action").value("VIEWED_TIMELINE"))
                .andExpect(jsonPath("$[0].consentId").value(consentId));
    }

    @Test
    void afterRevokingTheNextReadIsRefused() throws Exception {
        String consentId = share("pt-acc3", "pr-hasanova", "ALL");
        check("pt-acc3", "pr-hasanova", "VIEWED_TIMELINE").andExpect(jsonPath("$.allowed").value(true));

        mvc.perform(delete("/api/consents/{id}", consentId).header("Authorization", tokens.bearer(tokens.patient("pt-acc3"))))
                .andExpect(status().isOk());

        check("pt-acc3", "pr-hasanova", "VIEWED_TIMELINE").andExpect(jsonPath("$.allowed").value(false));
    }

    @Test
    void theAccessLogIsForPatientsOnly() throws Exception {
        mvc.perform(get("/api/access-log").header("Authorization", tokens.bearer(tokens.doctor("pr-hasanova", "org-bcc"))))
                .andExpect(status().isForbidden());
    }

    private String share(String patientId, String doctorId, String scope) throws Exception {
        String body = mvc.perform(post("/api/consents").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", tokens.bearer(tokens.patient(patientId)))
                        .content("{\"doctorId\":\"%s\",\"scope\":\"%s\"}".formatted(doctorId, scope)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private ResultActions check(String patientId, String doctorId, String action) throws Exception {
        return mvc.perform(post("/internal/access-checks").contentType(MediaType.APPLICATION_JSON).content("""
                {"patientId":"%s","doctorId":"%s","doctorName":"Dr. Leyla Hasanova","organizationId":"org-bcc","action":"%s"}"""
                .formatted(patientId, doctorId, action)));
    }
}
