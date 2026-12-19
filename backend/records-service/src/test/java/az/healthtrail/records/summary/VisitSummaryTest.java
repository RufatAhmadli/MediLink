package az.healthtrail.records.summary;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import az.healthtrail.shared.test.PostgresTestcontainer;
import az.healthtrail.shared.test.TestTokens;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@Import({PostgresTestcontainer.class, TestTokens.class})
class VisitSummaryTest {

    static final String SUMMARY = """
            {"reason":"Diabetes follow-up; new lab results.",
             "findings":"HbA1c 7.2% from Nur Lab, up from 6.9%.",
             "diagnoses":[{"code":"E11","name":"Type 2 diabetes mellitus"}],
             "treatment":"Continue metformin.","recommendations":"  ","followUp":"HbA1c in 3 months."}""";

    @Autowired MockMvc mvc;
    @Autowired TestTokens tokens;

    @Test
    void aDoctorWritesASummary() throws Exception {
        write(tokens.doctor("pr-hasanova", "org-bcc"), SUMMARY)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(containsString("vs-")))
                .andExpect(jsonPath("$.patientId").value("pt-farid"))
                .andExpect(jsonPath("$.authorId").value("pr-hasanova"))
                .andExpect(jsonPath("$.authorName").value("Test Doctor"))
                .andExpect(jsonPath("$.organizationId").value("org-bcc"))
                .andExpect(jsonPath("$.diagnoses[0].code").value("E11"))
                .andExpect(jsonPath("$.recommendations").doesNotExist())
                .andExpect(jsonPath("$.writtenAt").exists());
    }

    @Test
    void onlyDoctorsWriteSummaries() throws Exception {
        write(tokens.patient("pt-farid"), SUMMARY).andExpect(status().isForbidden());
        write(tokens.labStaff("ls-nur", "lab-nur"), SUMMARY).andExpect(status().isForbidden());
    }

    @Test
    void diagnosesMustBeIcd10Codes() throws Exception {
        write(tokens.doctor("pr-hasanova", "org-bcc"), SUMMARY.replace("\"E11\"", "\"diabetes\""))
                .andExpect(status().isBadRequest());
        write(tokens.doctor("pr-hasanova", "org-bcc"), SUMMARY.replace("\"findings\":\"HbA1c 7.2% from Nur Lab, up from 6.9%.\"", "\"findings\":\"\""))
                .andExpect(status().isBadRequest());
    }

    private ResultActions write(String token, String body) throws Exception {
        return mvc.perform(post("/api/records/patients/pt-farid/summaries").contentType(MediaType.APPLICATION_JSON)
                .content(body).header("Authorization", "Bearer " + token));
    }
}
