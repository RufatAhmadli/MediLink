package az.healthtrail.identity.auth;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import az.healthtrail.shared.test.PostgresTestcontainer;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** The seeded demo accounts (changeset 003) and one-click login. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestcontainer.class)
class DemoLoginTest {

    @Autowired MockMvc mvc;

    @Test
    void listsTheDemoAccountsPatientsFirst() throws Exception {
        mvc.perform(get("/api/auth/demo-accounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(10)))
                .andExpect(jsonPath("$[0].role").value("patient"))
                .andExpect(jsonPath("$[?(@.id == 'u-nur')].organizationId").value("lab-nur"));
    }

    @Test
    void oneClickLoginAsADoctorCarriesTheirClinic() throws Exception {
        String token = accessToken(demoLogin("u-hasanova")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("doctor"))
                .andExpect(jsonPath("$.user.personId").value("pr-hasanova"))
                .andExpect(jsonPath("$.user.organizationId").value("org-bcc")));

        mvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.user.displayName").value("Dr. Leyla Hasanova"))
                .andExpect(jsonPath("$.patient").doesNotExist());
    }

    @Test
    void demoPatientCanAlsoLogInWithThePassword() throws Exception {
        String token = accessToken(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"elshad@healthtrail.demo\",\"password\":\"healthtrail-demo\"}"))
                .andExpect(status().isOk()));

        mvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.patient.identifier").value("MDL-1043-7720"))
                .andExpect(jsonPath("$.patient.area").value("Narimanov"));
    }

    @Test
    void labStaffBelongToTheirLab() throws Exception {
        demoLogin("u-caspian")
                .andExpect(jsonPath("$.user.role").value("lab"))
                .andExpect(jsonPath("$.user.displayName").value("Orkhan Babayev"))
                .andExpect(jsonPath("$.user.organizationId").value("lab-caspian"));
    }

    @Test
    void unknownAccountsAreRejected() throws Exception {
        demoLogin("u-nobody").andExpect(status().isNotFound());
    }

    private ResultActions demoLogin(String userId) throws Exception {
        return mvc.perform(post("/api/auth/demo-login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":\"%s\"}".formatted(userId)));
    }

    private static String accessToken(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.accessToken");
    }
}
