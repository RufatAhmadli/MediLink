package az.healthtrail.lab.patient;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import az.healthtrail.lab.StubServices;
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

@SpringBootTest
@AutoConfigureMockMvc
@Import({PostgresTestcontainer.class, TestTokens.class})
class PatientLookupTest {

    @Autowired MockMvc mvc;
    @Autowired TestTokens tokens;

    @DynamicPropertySource
    static void services(DynamicPropertyRegistry registry) {
        StubServices.register(registry);
    }

    @Test
    void labStaffFindAPatientByCardNumber() throws Exception {
        mvc.perform(get("/api/lab/patients").param("number", "MDL-1043-7720")
                        .header("Authorization", tokens.bearer(tokens.labStaff("ls-nur", "lab-nur"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("pt-elshad"))
                .andExpect(jsonPath("$.name").value("Elshad Mammadov"));
    }

    @Test
    void unknownNumberIs404() throws Exception {
        mvc.perform(get("/api/lab/patients").param("number", "MDL-0000-0000")
                        .header("Authorization", tokens.bearer(tokens.labStaff("ls-nur", "lab-nur"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void onlyLabStaffCanSearch() throws Exception {
        mvc.perform(get("/api/lab/patients").param("number", "MDL-1043-7720")
                        .header("Authorization", tokens.bearer(tokens.patient("pt-aysel"))))
                .andExpect(status().isForbidden());
    }
}
