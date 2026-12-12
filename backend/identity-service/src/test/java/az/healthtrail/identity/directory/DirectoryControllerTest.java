package az.healthtrail.identity.directory;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import az.healthtrail.shared.test.PostgresTestcontainer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Calls the real endpoints against a real PostgreSQL loaded with the demo directory. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestcontainer.class)
class DirectoryControllerTest {

    @Autowired MockMvc mvc;

    @Test
    void listsAllOrganizationsSortedByName() throws Exception {
        mvc.perform(get("/api/directory/organizations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(7)))
                .andExpect(jsonPath("$[0].name").value("Ailə Medical Center"));
    }

    @Test
    void filtersByType() throws Exception {
        mvc.perform(get("/api/directory/organizations").param("type", "lab"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[*].type", everyItem(is("lab"))));
    }

    @Test
    void returnsOneOrganizationInTheFrontendFormat() throws Exception {
        mvc.perform(get("/api/directory/organizations/org-bcc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("org-bcc"))
                .andExpect(jsonPath("$.type").value("clinic"))
                .andExpect(jsonPath("$.shortName").value("Baku Cardio"))
                .andExpect(jsonPath("$.partner").value(true));
    }

    @Test
    void anOrganizationWithoutASubscriptionIsNotAPartner() throws Exception {
        mvc.perform(get("/api/directory/organizations/org-genclik"))
                .andExpect(jsonPath("$.partner").value(false));
        mvc.perform(get("/api/directory/organizations").param("type", "clinic"))
                .andExpect(jsonPath("$[?(@.id == 'org-genclik')].partner", contains(false)));
    }

    @Test
    void unknownOrganizationIs404ProblemDetail() throws Exception {
        mvc.perform(get("/api/directory/organizations/org-nope"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Organization 'org-nope' was not found"));
    }

    @Test
    void invalidTypeIs400() throws Exception {
        mvc.perform(get("/api/directory/organizations").param("type", "hospital"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void returnsADoctorWithLanguagesInOrder() throws Exception {
        mvc.perform(get("/api/directory/practitioners/pr-hasanova"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sex").value("female"))
                .andExpect(jsonPath("$.organizationId").value("org-bcc"))
                .andExpect(jsonPath("$.languages", contains("Azerbaijani", "Russian", "English")))
                .andExpect(jsonPath("$.yearsExperience").value(14));
    }

    @Test
    void listsDoctorsOfOneClinic() throws Exception {
        mvc.perform(get("/api/directory/practitioners").param("organizationId", "org-aile"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", contains("pr-aliyev", "pr-mahmudov")));
        mvc.perform(get("/api/directory/practitioners"))
                .andExpect(jsonPath("$", hasSize(5)));
    }

    @Test
    void unknownDoctorIs404() throws Exception {
        mvc.perform(get("/api/directory/practitioners/pr-nope"))
                .andExpect(status().isNotFound());
    }
}
