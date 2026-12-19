package az.healthtrail.lab.outbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import az.healthtrail.lab.StubServices;
import az.healthtrail.shared.test.PostgresTestcontainer;
import az.healthtrail.shared.test.TestTokens;
import com.jayway.jsonpath.JsonPath;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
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

/** Published results reach records-service through the outbox, also when records is down for a while. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({PostgresTestcontainer.class, TestTokens.class})
class OutboxRelayTest {

    @Autowired MockMvc mvc;
    @Autowired TestTokens tokens;
    @Autowired JdbcTemplate jdbc;
    @Autowired OutboxRelay relay;

    @DynamicPropertySource
    static void services(DynamicPropertyRegistry registry) {
        StubServices.register(registry);
    }

    @BeforeEach
    void recordsIsUp() {
        StubServices.recordsStatus = 200;
        StubServices.RECORDS_RECEIVED.clear();
    }

    @AfterEach
    void sendNothingLeftOver() {
        jdbc.update("UPDATE outbox_events SET status = 'SENT', sent_at = now() WHERE status = 'PENDING'");
    }

    @Test
    void aPublishedResultIsQueuedAndSentToRecords() throws Exception {
        String reportId = publish();
        assertThat(event(reportId)).containsEntry("status", "PENDING").containsEntry("type", "LabResultPublished");

        relay.sendDue();

        assertThat(StubServices.RECORDS_RECEIVED).hasSize(1);
        String body = StubServices.RECORDS_RECEIVED.getFirst();
        assertThat((String) JsonPath.read(body, "$.reportId")).isEqualTo(reportId);
        assertThat((String) JsonPath.read(body, "$.patientId")).isEqualTo("pt-elshad");
        List<String> loincs = JsonPath.read(body, "$.observations[*].loinc");
        assertThat(loincs).containsExactly("4548-4");
        assertThat((String) JsonPath.read(body, "$.signature"))
                .isEqualTo(jdbc.queryForObject("SELECT signature FROM lab_reports WHERE id = ?", String.class, reportId));
        assertThat(event(reportId)).containsEntry("status", "SENT").containsEntry("attempts", 1);

        relay.sendDue();
        assertThat(StubServices.RECORDS_RECEIVED).as("sent once").hasSize(1);
    }

    @Test
    void whileRecordsIsDownTheResultWaitsAndIsSentLater() throws Exception {
        StubServices.recordsStatus = 503;
        String reportId = publish();

        relay.sendDue();
        Map<String, Object> failed = event(reportId);
        assertThat(failed).containsEntry("status", "PENDING").containsEntry("attempts", 1);
        assertThat(((Timestamp) failed.get("next_attempt_at")).toInstant()).isAfter(Instant.now());
        assertThat((String) failed.get("last_error")).contains("503");

        relay.sendDue();
        assertThat(event(reportId)).as("not retried before its time").containsEntry("attempts", 1);

        StubServices.recordsStatus = 200;
        // An hour back: the database's clock (Docker) can run slightly ahead of the service's.
        jdbc.update("UPDATE outbox_events SET next_attempt_at = now() - INTERVAL '1 hour' WHERE aggregate_id = ?", reportId);
        relay.sendDue();

        assertThat(event(reportId)).containsEntry("status", "SENT").containsEntry("attempts", 2);
        assertThat(StubServices.RECORDS_RECEIVED).hasSize(1);
    }

    @Test
    void waitsGrowAfterEachFailureUpToTenMinutes() {
        OutboxEvent event = OutboxEvent.builder().type("t").aggregateId("a").payload("{}").nextAttemptAt(Instant.EPOCH).build();
        Instant now = Instant.parse("2026-12-14T10:00:00Z");
        long[] expectedSeconds = {5, 10, 20, 40, 80, 160, 320, 600, 600};
        for (long seconds : expectedSeconds) {
            event.markFailed("down", now);
            assertThat(event.getNextAttemptAt()).isEqualTo(now.plusSeconds(seconds));
        }
    }

    private String publish() throws Exception {
        String body = mvc.perform(post("/api/lab/results").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"patientId":"pt-elshad","testIds":["hba1c"],"values":{"4548-4":7.2}}""")
                        .header("Authorization", tokens.bearer(tokens.labStaff("ls-nur", "lab-nur"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private Map<String, Object> event(String reportId) {
        return jdbc.queryForMap("SELECT * FROM outbox_events WHERE aggregate_id = ?", reportId);
    }
}
