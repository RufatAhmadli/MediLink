package az.healthtrail.identity.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import az.healthtrail.identity.account.Role;
import az.healthtrail.identity.account.UserAccount;
import az.healthtrail.identity.account.UserAccountRepository;
import az.healthtrail.identity.common.Sex;
import az.healthtrail.identity.patient.Patient;
import az.healthtrail.identity.patient.PatientRepository;
import az.healthtrail.shared.test.PostgresTestcontainer;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestcontainer.class)
class AuthControllerTest {

    private static final String PASSWORD = "correct-horse-42";

    @Autowired MockMvc mvc;
    @Autowired UserAccountRepository accounts;
    @Autowired PatientRepository patients;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired JwtDecoder jwtDecoder;

    String email;
    String patientId;

    /** A fresh patient for every test, with a unique email, phone and patient number. */
    @BeforeEach
    void createPatient() {
        int n = ThreadLocalRandom.current().nextInt(1000, 9999);
        email = "Test.User" + n + "@Example.com";
        UserAccount account = accounts.save(UserAccount.builder()
                .email(email).passwordHash(passwordEncoder.encode(PASSWORD)).role(Role.PATIENT).build());
        patientId = patients.save(Patient.builder()
                .name("Test User").birthDate(LocalDate.of(1990, 1, 1)).sex(Sex.FEMALE)
                .phone("+994 50 000 " + n).identifier("MDL-9%03d-%d".formatted(n % 1000, n))
                .area("Yasamal").userAccount(account).build()).getId();
    }

    @Test
    void loginReturnsTokensAndTheUser() throws Exception {
        String body = login(email.toLowerCase(), PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andExpect(jsonPath("$.user.role").value("patient"))
                .andExpect(jsonPath("$.user.personId").value(patientId))
                .andExpect(jsonPath("$.user.displayName").value("Test User"))
                .andReturn().getResponse().getContentAsString();

        var jwt = jwtDecoder.decode(JsonPath.read(body, "$.accessToken"));
        assertThat(jwt.getClaimAsString("role")).isEqualTo("PATIENT");
        assertThat(jwt.getClaimAsString("pid")).isEqualTo(patientId);
        assertThat(jwt.hasClaim("org")).isFalse();
    }

    @Test
    void wrongPasswordAndUnknownEmailGiveTheSame401() throws Exception {
        login(email, "wrong-password").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Email or password is incorrect"));
        login("nobody@example.com", PASSWORD).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Email or password is incorrect"));
    }

    @Test
    void invalidBodyIs400() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"not-an-email\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void refreshGivesANewPairAndTheOldTokenStopsWorking() throws Exception {
        String first = refreshTokenOf(login(email, PASSWORD));
        String second = refreshTokenOf(refresh(first).andExpect(status().isOk()));
        assertThat(second).isNotEqualTo(first);

        // The used token comes back: treated as stolen, so the newer token is revoked too.
        refresh(first).andExpect(status().isUnauthorized());
        refresh(second).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutEndsTheSession() throws Exception {
        String token = refreshTokenOf(login(email, PASSWORD));
        mvc.perform(post("/api/auth/logout").contentType(MediaType.APPLICATION_JSON).content(tokenJson(token)))
                .andExpect(status().isNoContent());
        refresh(token).andExpect(status().isUnauthorized());
    }

    @Test
    void aDisabledAccountCannotLogIn() throws Exception {
        UserAccount account = accounts.findByEmail(UserAccount.normalizeEmail(email)).orElseThrow();
        account.setEnabled(false);
        accounts.save(account);
        login(email, PASSWORD).andExpect(status().isUnauthorized());
    }

    private ResultActions login(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)));
    }

    private ResultActions refresh(String token) throws Exception {
        return mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON).content(tokenJson(token)));
    }

    private static String tokenJson(String token) {
        return "{\"refreshToken\":\"%s\"}".formatted(token);
    }

    private static String refreshTokenOf(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.refreshToken");
    }
}
