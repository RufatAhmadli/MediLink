package az.healthtrail.records.consent;

import az.healthtrail.records.common.RecordsProperties;
import az.healthtrail.shared.web.ServiceClients;
import org.jspecify.annotations.Nullable;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Asks consent-service whether a doctor may read a record; an allowed read is logged there. */
@Component
public class ConsentClient {

    public record Check(String patientId, String doctorId, String doctorName, String organizationId,
                        AccessAction action, @Nullable String detail) {
    }

    public record Decision(boolean allowed, @Nullable ConsentScope scope, @Nullable String consentId) {
    }

    private final RestClient http;

    public ConsentClient(RecordsProperties properties) {
        this.http = ServiceClients.forBaseUrl(properties.consentUrl());
    }

    public Decision check(Check check) {
        return http.post().uri("/internal/access-checks").contentType(MediaType.APPLICATION_JSON).body(check)
                .retrieve().body(Decision.class);
    }
}
