package az.healthtrail.lab;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import az.healthtrail.shared.security.CurrentUser;
import az.healthtrail.shared.test.PostgresTestcontainer;
import az.healthtrail.shared.test.TestTokens;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** The shared token check (shared-lib ServiceSecurityAutoConfiguration), seen from a real service. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({PostgresTestcontainer.class, TestTokens.class, ServiceSecurityTest.TestEndpoints.class})
class ServiceSecurityTest {

    @Autowired MockMvc mvc;
    @Autowired TestTokens tokens;

    @RestController
    static class TestEndpoints {

        @GetMapping("/api/lab/test/anyone")
        String anyone() {
            return "ok";
        }

        @GetMapping("/api/lab/test/whoami")
        CurrentUser whoami(CurrentUser user) {
            return user;
        }

        @GetMapping("/api/lab/test/staff-only")
        @PreAuthorize("hasRole('LAB_STAFF')")
        String staffOnly() {
            return "ok";
        }
    }

    @Test
    void requestsWithoutATokenAreRejected() throws Exception {
        mvc.perform(get("/api/lab/test/anyone")).andExpect(status().isUnauthorized());
    }

    @Test
    void aValidTokenIsAccepted() throws Exception {
        mvc.perform(get("/api/lab/test/anyone").header("Authorization", tokens.bearer(tokens.patient("pt-elshad"))))
                .andExpect(status().isOk())
                .andExpect(content().string("ok"));
    }

    @Test
    void forgedExpiredOrForeignTokensAreRejected() throws Exception {
        String expired = tokens.token(c -> c.subject("u-x").claim("role", "PATIENT")
                .issuedAt(Instant.now().minusSeconds(3600)).expiresAt(Instant.now().minusSeconds(1800)));
        String otherIssuer = tokens.token(c -> c.subject("u-x").claim("role", "PATIENT").issuer("someone-else"));
        String tampered = tokens.patient("pt-elshad").replaceFirst("\\.[^.]+\\.", ".eyJzdWIiOiJ1LWhhY2tlciJ9.");

        for (String token : new String[] {expired, otherIssuer, tampered, "not-a-jwt"}) {
            mvc.perform(get("/api/lab/test/anyone").header("Authorization", tokens.bearer(token)))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Test
    void rolesComeFromTheToken() throws Exception {
        mvc.perform(get("/api/lab/test/staff-only").header("Authorization", tokens.bearer(tokens.labStaff("ls-nur", "lab-nur"))))
                .andExpect(status().isOk());
        mvc.perform(get("/api/lab/test/staff-only").header("Authorization", tokens.bearer(tokens.patient("pt-elshad"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void controllersGetTheCallerFromTheToken() throws Exception {
        mvc.perform(get("/api/lab/test/whoami").header("Authorization", tokens.bearer(tokens.doctor("pr-hasanova", "org-bcc"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountId").value("u-pr-hasanova"))
                .andExpect(jsonPath("$.role").value("DOCTOR"))
                .andExpect(jsonPath("$.personId").value("pr-hasanova"))
                .andExpect(jsonPath("$.organizationId").value("org-bcc"))
                .andExpect(jsonPath("$.doctor").value(true));
    }

    @Test
    void currentUserIsNotAnApiParameter() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.paths['/api/lab/test/whoami'].get").exists())
                .andExpect(jsonPath("$.paths['/api/lab/test/whoami'].get.parameters").doesNotExist());
    }

    @Test
    void healthAndApiDocsStayPublic() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }
}
