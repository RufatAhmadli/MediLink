package az.healthtrail.records.timeline;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import az.healthtrail.records.LabResultMessages;
import az.healthtrail.records.StubConsent;
import az.healthtrail.shared.test.PostgresTestcontainer;
import az.healthtrail.shared.test.TestTokens;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/** A patient's record from two labs and one doctor, seen by the patient and by a doctor. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({PostgresTestcontainer.class, TestTokens.class})
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class TimelineTest {

    static final String PATIENT = "pt-timeline";

    @Autowired MockMvc mvc;
    @Autowired TestTokens tokens;

    @DynamicPropertySource
    static void consent(DynamicPropertyRegistry registry) {
        StubConsent.register(registry);
    }

    @BeforeAll
    void recordWithTwoResultsAndASummary() throws Exception {
        StubConsent.grant(PATIENT, "pr-hasanova", "ALL");
        deliver(LabResultMessages.message("rep-tl-june", PATIENT).replace("2026-12-14T08:30:00.123Z", "2026-06-01T08:30:00Z"));
        deliver(LabResultMessages.message("rep-tl-sept", PATIENT).replace("2026-12-14T08:30:00.123Z", "2026-09-01T08:30:00Z")
                .replace("\"lab-nur\"", "\"lab-caspian\"").replace("\"value\":7.2", "\"value\":6.8"));
        mvc.perform(post("/api/records/patients/{id}/summaries", PATIENT).contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", tokens.bearer(tokens.doctor("pr-aliyev", "org-aile")))
                        .content("""
                                {"reason":"Follow-up","findings":"HbA1c improving.","diagnoses":[{"code":"E11","name":"Type 2 diabetes mellitus"}]}"""))
                .andExpect(status().isCreated());
    }

    @Test
    void thePatientSeesTheirTimelineNewestFirst() throws Exception {
        mvc.perform(get("/api/records/me/timeline").header("Authorization", tokens.bearer(tokens.patient(PATIENT))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].kind", contains("VISIT_SUMMARY", "LAB_RESULT", "LAB_RESULT")))
                .andExpect(jsonPath("$[1].labResult.id").value("rep-tl-sept"))
                .andExpect(jsonPath("$[1].labResult.labId").value("lab-caspian"))
                .andExpect(jsonPath("$[1].labResult.verified").value(true))
                .andExpect(jsonPath("$[1].labResult.observations[0].interpretation").value("HIGH"))
                .andExpect(jsonPath("$[0].visitSummary.authorId").value("pr-aliyev"));
    }

    @Test
    void thePatientSeesOneValueAcrossLabsOldestFirst() throws Exception {
        mvc.perform(get("/api/records/me/trend").param("loinc", "4548-4")
                        .header("Authorization", tokens.bearer(tokens.patient(PATIENT))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].value", contains(7.2, 6.8)))
                .andExpect(jsonPath("$[*].labId", contains("lab-nur", "lab-caspian")))
                .andExpect(jsonPath("$[0].refHigh").value(5.6));
    }

    @Test
    void otherPatientsSeeNothingOfIt() throws Exception {
        mvc.perform(get("/api/records/me/timeline").header("Authorization", tokens.bearer(tokens.patient("pt-someone-else"))))
                .andExpect(jsonPath("$[?(@.labResult.id == 'rep-tl-june')]").isEmpty());
        mvc.perform(get("/api/records/patients/{id}/timeline", PATIENT)
                        .header("Authorization", tokens.bearer(tokens.patient("pt-someone-else"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void aDoctorReadsTheWholeRecord() throws Exception {
        String doctor = tokens.bearer(tokens.doctor("pr-hasanova", "org-bcc"));
        mvc.perform(get("/api/records/patients/{id}/timeline", PATIENT).header("Authorization", doctor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
        mvc.perform(get("/api/records/patients/{id}/trend", PATIENT).param("loinc", "2345-7").header("Authorization", doctor))
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void labStaffHaveNoRecordAccess() throws Exception {
        String staff = tokens.bearer(tokens.labStaff("ls-nur", "lab-nur"));
        mvc.perform(get("/api/records/me/timeline").header("Authorization", staff)).andExpect(status().isForbidden());
        mvc.perform(get("/api/records/patients/{id}/timeline", PATIENT).header("Authorization", staff)).andExpect(status().isForbidden());
    }

    private void deliver(String body) throws Exception {
        mvc.perform(post("/internal/lab-results").contentType(MediaType.APPLICATION_JSON)
                        .header("X-Event-Id", "evt-" + body.hashCode()).content(body))
                .andExpect(status().isCreated());
    }
}
