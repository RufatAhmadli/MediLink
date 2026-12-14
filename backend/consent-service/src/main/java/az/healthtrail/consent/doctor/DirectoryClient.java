package az.healthtrail.consent.doctor;

import az.healthtrail.shared.security.ServiceSecurityProperties;
import az.healthtrail.shared.web.BadRequestException;
import az.healthtrail.shared.web.ServiceClients;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Looks doctors up in identity-service's directory, so a patient can only share with a real doctor. */
@Component
public class DirectoryClient {

    private final RestClient http;

    public DirectoryClient(ServiceSecurityProperties properties) {
        this.http = ServiceClients.forBaseUrl(properties.identityUrl());
    }

    public Doctor doctor(String doctorId) {
        try {
            return http.get().uri("/api/directory/practitioners/{id}", doctorId).retrieve()
                    .onStatus(HttpStatus.NOT_FOUND::equals, (req, res) -> {
                        throw new BadRequestException("Unknown doctor: " + doctorId);
                    })
                    .body(Doctor.class);
        } catch (BadRequestException e) {
            throw e;
        } catch (RestClientException e) {
            throw new ErrorResponseException(HttpStatusCode.valueOf(502), e);
        }
    }
}
