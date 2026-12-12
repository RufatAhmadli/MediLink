package az.healthtrail.identity.auth;

import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import az.healthtrail.shared.test.PostgresTestcontainer;
import com.jayway.jsonpath.JsonPath;
import java.util.concurrent.ThreadLocalRandom;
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
@Import(PostgresTestcontainer.class)
class SignupAndMeTest {

    @Autowired MockMvc mvc;

    @Test
    void aNewPatientIsSignedInAndSeesTheirProfile() throws Exception {
        int n = ThreadLocalRandom.current().nextInt(1000, 9999);
        String body = signUp("Nigar." + n + "@Example.com", "+994 55 111 " + n)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.role").value("patient"))
                .andExpect(jsonPath("$.user.email").value("nigar." + n + "@example.com"))
                .andReturn().getResponse().getContentAsString();
        String accessToken = JsonPath.read(body, "$.accessToken");

        mvc.perform(get("/api/me").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.displayName").value("Nigar Aliyeva"))
                .andExpect(jsonPath("$.patient.identifier", matchesPattern("MDL-\\d{4}-\\d{4}")))
                .andExpect(jsonPath("$.patient.sex").value("female"))
                .andExpect(jsonPath("$.patient.birthDate").value("1995-04-12"));
    }

    @Test
    void anEmailOrPhoneCanOnlyBeUsedOnce() throws Exception {
        int n = ThreadLocalRandom.current().nextInt(1000, 9999);
        signUp("dup" + n + "@example.com", "+994 70 222 " + n).andExpect(status().isCreated());
        signUp("DUP" + n + "@example.com", "+994 70 333 " + n).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("This email is already registered"));
        signUp("other" + n + "@example.com", "+994 70 222 " + n).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("This phone number is already registered"));
    }

    @Test
    void aShortPasswordIsRejected() throws Exception {
        mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON).content("""
                {"name":"A","email":"a@example.com","password":"short","phone":"+994 50 123 45 67",
                 "birthDate":"1990-01-01","sex":"female","area":"Sabail"}"""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void meNeedsAValidToken() throws Exception {
        mvc.perform(get("/api/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/me").header("Authorization", "Bearer not.a.jwt")).andExpect(status().isUnauthorized());
    }

    private ResultActions signUp(String email, String phone) throws Exception {
        return mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON).content("""
                {"name":"Nigar Aliyeva","email":"%s","password":"long-enough-1","phone":"%s",
                 "birthDate":"1995-04-12","sex":"female","area":"Sabail"}""".formatted(email, phone)));
    }
}
