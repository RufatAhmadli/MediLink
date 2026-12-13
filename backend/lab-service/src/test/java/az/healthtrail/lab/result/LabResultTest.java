package az.healthtrail.lab.result;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import az.healthtrail.lab.StubServices;
import az.healthtrail.shared.test.PostgresTestcontainer;
import az.healthtrail.shared.test.TestTokens;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@Import({PostgresTestcontainer.class, TestTokens.class})
class LabResultTest {

    static final String HBA1C_AND_LIPID = """
            {"patientId":"pt-elshad","testIds":["hba1c","lipid"],
             "values":{"4548-4":7.25,"2093-3":5.0,"2089-1":3.4,"2571-8":1.2}}""";

    @Autowired MockMvc mvc;
    @Autowired TestTokens tokens;
    @Autowired JdbcTemplate jdbc;

    @DynamicPropertySource
    static void services(DynamicPropertyRegistry registry) {
        StubServices.register(registry);
    }

    @Test
    void labStaffPublishAResultWithInterpretedValues() throws Exception {
        publish("ls-nur", "lab-nur", HBA1C_AND_LIPID)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(containsString("rep-")))
                .andExpect(jsonPath("$.patientName").value("Elshad Mammadov"))
                .andExpect(jsonPath("$.patientNumber").value("MDL-1043-7720"))
                .andExpect(jsonPath("$.labId").value("lab-nur"))
                .andExpect(jsonPath("$.performerId").value("ls-nur"))
                .andExpect(jsonPath("$.testIds", contains("hba1c", "lipid")))
                .andExpect(jsonPath("$.observations[*].loinc", contains("4548-4", "2093-3", "2089-1", "2571-8")))
                .andExpect(jsonPath("$.observations[0].value").value(7.3))          // rounded to 1 decimal
                .andExpect(jsonPath("$.observations[0].unit").value("%"))
                .andExpect(jsonPath("$.observations[*].interpretation", contains("HIGH", "NORMAL", "HIGH", "NORMAL")))
                .andExpect(jsonPath("$.signingKeyId").isNotEmpty());
    }

    @Test
    void anAnalyteSharedByTwoTestsIsMeasuredOnce() throws Exception {
        publish("ls-nur", "lab-nur", """
                {"patientId":"pt-elshad","testIds":["cbc","hemoglobin"],"values":{"718-7":131,"6690-2":6.1,"777-3":240}}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.observations", hasSize(3)));
    }

    @Test
    void valuesMustMatchTheChosenTests() throws Exception {
        publish("ls-nur", "lab-nur", """
                {"patientId":"pt-elshad","testIds":["lipid"],"values":{"2093-3":5.0}}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Missing value for LDL (2089-1), Triglycerides (2571-8)"));
        publish("ls-nur", "lab-nur", """
                {"patientId":"pt-elshad","testIds":["hba1c"],"values":{"4548-4":6.0,"1989-3":40}}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Not part of the chosen tests: 1989-3"));
        publish("ls-nur", "lab-nur", """
                {"patientId":"pt-elshad","testIds":["mri"],"values":{"4548-4":6.0}}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Unknown test: mri"));
        publish("ls-nur", "lab-nur", """
                {"patientId":"pt-elshad","testIds":["hba1c"],"values":{"4548-4":-1}}""")
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownPatientIs404() throws Exception {
        publish("ls-nur", "lab-nur", HBA1C_AND_LIPID.replace("pt-elshad", "pt-nobody")).andExpect(status().isNotFound());
    }

    @Test
    void onlyLabStaffPublish() throws Exception {
        mvc.perform(post("/api/lab/results").contentType(MediaType.APPLICATION_JSON).content(HBA1C_AND_LIPID)
                        .header("Authorization", tokens.bearer(tokens.doctor("pr-hasanova", "org-bcc"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void eachLabSeesOnlyItsOwnResults() throws Exception {
        String id = idOf(publish("ls-merkez", "lab-merkez", HBA1C_AND_LIPID));
        String merkez = tokens.bearer(tokens.labStaff("ls-merkez", "lab-merkez"));
        String caspian = tokens.bearer(tokens.labStaff("ls-caspian", "lab-caspian"));

        mvc.perform(get("/api/lab/results").header("Authorization", merkez))
                .andExpect(jsonPath("$[*].id", contains(id)));
        mvc.perform(get("/api/lab/results/{id}", id).header("Authorization", merkez)).andExpect(status().isOk());
        mvc.perform(get("/api/lab/results").header("Authorization", caspian)).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/lab/results/{id}", id).header("Authorization", caspian)).andExpect(status().isNotFound());
    }

    @Test
    void aChangedValueBreaksTheSignature() throws Exception {
        String id = idOf(publish("ls-nur", "lab-nur", HBA1C_AND_LIPID));
        String patient = tokens.bearer(tokens.patient("pt-elshad"));

        mvc.perform(get("/api/lab/results/{id}/verify", id).header("Authorization", patient))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.signedBy").value("Test Lab Staff"));

        jdbc.update("UPDATE observations SET value = 5.4 WHERE report_id = ? AND loinc = '4548-4'", id);

        mvc.perform(get("/api/lab/results/{id}/verify", id).header("Authorization", patient))
                .andExpect(jsonPath("$.valid").value(false));
    }

    private ResultActions publish(String staffId, String labId, String body) throws Exception {
        return mvc.perform(post("/api/lab/results").contentType(MediaType.APPLICATION_JSON).content(body)
                .header("Authorization", tokens.bearer(tokens.labStaff(staffId, labId))));
    }

    private static String idOf(ResultActions result) throws Exception {
        return JsonPath.read(result.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }
}
