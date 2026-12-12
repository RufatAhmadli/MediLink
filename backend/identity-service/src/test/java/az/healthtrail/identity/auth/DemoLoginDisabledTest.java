package az.healthtrail.identity.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import az.healthtrail.shared.test.PostgresTestcontainer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** With real data, demo login is switched off and its endpoints do not exist. */
@SpringBootTest(properties = "healthtrail.auth.demo-login=false")
@AutoConfigureMockMvc
@Import(PostgresTestcontainer.class)
class DemoLoginDisabledTest {

    @Autowired MockMvc mvc;

    @Test
    void demoEndpointsAreGone() throws Exception {
        mvc.perform(get("/api/auth/demo-accounts")).andExpect(status().isNotFound());
        mvc.perform(post("/api/auth/demo-login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":\"u-elshad\"}")).andExpect(status().isNotFound());
    }
}
