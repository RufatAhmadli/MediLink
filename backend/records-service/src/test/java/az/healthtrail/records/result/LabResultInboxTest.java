package az.healthtrail.records.result;

import static az.healthtrail.records.LabResultMessages.message;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import az.healthtrail.shared.test.PostgresTestcontainer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** lab-service's outbox delivers published results here, possibly more than once. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestcontainer.class)
class LabResultInboxTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired LabResultRepository results;

    @Test
    void storesANewResultWithItsValuesAndSignature() throws Exception {
        deliver("rep-inbox1", "evt-1", message("rep-inbox1", "pt-farid")).andExpect(status().isCreated());

        LabResult stored = results.findByPatientIdOrderByIssuedAtDesc("pt-farid").stream()
                .filter(r -> r.getId().equals("rep-inbox1")).findFirst().orElseThrow();
        assertThat(stored.getLabId()).isEqualTo("lab-nur");
        assertThat(stored.isSigned()).isTrue();
        assertThat(stored.getSourceEventId()).isEqualTo("evt-1");
        assertThat(stored.getObservations()).extracting(ResultObservation::getLoinc).containsExactly("4548-4", "2345-7");
        assertThat(stored.getObservations().getFirst().getInterpretation()).isEqualTo(Interpretation.HIGH);
    }

    @Test
    void aResentResultIsStoredOnce() throws Exception {
        deliver("rep-inbox2", "evt-2", message("rep-inbox2", "pt-farid")).andExpect(status().isCreated());
        deliver("rep-inbox2", "evt-2", message("rep-inbox2", "pt-farid")).andExpect(status().isOk());

        assertThat(jdbc.queryForObject("SELECT count(*) FROM lab_results WHERE id = 'rep-inbox2'", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM result_observations WHERE result_id = 'rep-inbox2'", Integer.class)).isEqualTo(2);
    }

    @Test
    void incompleteMessagesAreRejected() throws Exception {
        deliver("rep-inbox3", "evt-3", message("rep-inbox3", "pt-farid").replace("\"signature\":\"c2lnbmF0dXJl\",", ""))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/internal/lab-results").contentType(MediaType.APPLICATION_JSON).content(message("rep-inbox4", "pt-farid")))
                .andExpect(status().isBadRequest());   // no X-Event-Id
    }

    private ResultActions deliver(String reportId, String eventId, String body) throws Exception {
        return mvc.perform(post("/internal/lab-results").contentType(MediaType.APPLICATION_JSON)
                .header("X-Event-Id", eventId).content(body));
    }
}
