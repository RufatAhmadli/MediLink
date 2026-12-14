package az.healthtrail.lab.patient;

import az.healthtrail.shared.security.ServiceSecurityProperties;
import az.healthtrail.shared.web.NotFoundException;
import az.healthtrail.shared.web.ServiceClients;
import java.util.function.Supplier;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Asks identity-service about patients ({@code /internal/patients}, private network only). */
@Component
public class IdentityClient {

    private final RestClient http;

    public IdentityClient(ServiceSecurityProperties properties) {
        this.http = ServiceClients.forBaseUrl(properties.identityUrl());
    }

    public PatientSummary byId(String patientId) {
        return call(patientId, () -> http.get().uri("/internal/patients/{id}", patientId));
    }

    public PatientSummary byNumber(String number) {
        return call(number, () -> http.get().uri(b -> b.path("/internal/patients").queryParam("number", number).build()));
    }

    private PatientSummary call(String key, Supplier<RestClient.RequestHeadersSpec<?>> request) {
        try {
            return request.get().retrieve()
                    .onStatus(HttpStatus.NOT_FOUND::equals, (req, res) -> {
                        throw new NotFoundException("Patient", key);
                    })
                    .body(PatientSummary.class);
        } catch (NotFoundException e) {
            throw e;
        } catch (RestClientException e) {
            throw new ErrorResponseException(HttpStatusCode.valueOf(502), e);
        }
    }
}
