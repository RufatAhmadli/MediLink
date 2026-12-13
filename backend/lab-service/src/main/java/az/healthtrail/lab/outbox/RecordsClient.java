package az.healthtrail.lab.outbox;

import az.healthtrail.lab.common.LabProperties;
import az.healthtrail.lab.common.ServiceClients;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Delivers messages to records-service ({@code /internal/…}, private network only). */
@Component
public class RecordsClient {

    private final RestClient http;

    public RecordsClient(LabProperties properties) {
        this.http = ServiceClients.forBaseUrl(properties.recordsUrl());
    }

    /** Throws if records-service did not answer 2xx. The event id lets records ignore a message it already has. */
    public void deliver(OutboxEvent event) {
        http.post().uri("/internal/lab-results")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Event-Id", event.getId())
                .body(event.getPayload())
                .retrieve()
                .toBodilessEntity();
    }
}
