package az.healthtrail.identity.internal;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import az.healthtrail.shared.test.PostgresTestcontainer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

/** Endpoints other services call: patient lookup and the public signing key. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestcontainer.class)
class InternalApiTest {

    @Autowired MockMvc mvc;

    @Test
    void looksUpOnePatientWithoutContactDetails() throws Exception {
        mvc.perform(get("/internal/patients/pt-elshad"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Elshad Mammadov"))
                .andExpect(jsonPath("$.identifier").value("MDL-1043-7720"))
                .andExpect(jsonPath("$.phone").doesNotExist())
                .andExpect(jsonPath("$.email").doesNotExist());
    }

    @Test
    void looksUpManyPatientsAndSkipsUnknownIds() throws Exception {
        mvc.perform(get("/internal/patients").param("ids", "pt-aysel,pt-farid,pt-nope"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", containsInAnyOrder("pt-aysel", "pt-farid")));
    }

    @Test
    void looksUpAPatientByTheNumberOnTheirCard() throws Exception {
        mvc.perform(get("/internal/patients").param("number", " mdl-1043-7720 "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("pt-elshad"));
        mvc.perform(get("/internal/patients").param("number", "MDL-0000-0000")).andExpect(status().isNotFound());
    }

    @Test
    void unknownPatientIs404() throws Exception {
        mvc.perform(get("/internal/patients/pt-nope")).andExpect(status().isNotFound());
    }

    @Test
    void publishesThePublicSigningKeyOnly() throws Exception {
        mvc.perform(get("/.well-known/jwks.json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keys[0].kty").value("RSA"))
                .andExpect(jsonPath("$.keys[0].kid").exists())
                .andExpect(jsonPath("$.keys[0].d").doesNotExist());   // "d" would be the private key
    }
}
