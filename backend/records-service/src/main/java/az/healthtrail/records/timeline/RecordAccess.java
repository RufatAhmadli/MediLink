package az.healthtrail.records.timeline;

import az.healthtrail.records.consent.AccessAction;
import az.healthtrail.records.consent.ConsentClient;
import az.healthtrail.records.consent.ConsentScope;
import az.healthtrail.shared.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.client.RestClientException;

/**
 * Lets a doctor read a patient's record only with the patient's active consent. consent-service logs every allowed
 * read for the patient's access log. If consent-service can't be reached, the read is refused: no consent, no data.
 */
@Component
@RequiredArgsConstructor
public class RecordAccess {

    private final ConsentClient consent;

    /** Returns what the patient shared with this doctor; throws 403 if nothing. */
    public ConsentScope checkDoctorMayRead(CurrentUser doctor, String patientId, AccessAction action,
                                           @Nullable String detail) {
        ConsentClient.Decision decision;
        try {
            decision = consent.check(new ConsentClient.Check(patientId, doctor.personId(), doctor.name(),
                    doctor.organizationId(), action, detail));
        } catch (RestClientException e) {
            throw new ErrorResponseException(HttpStatus.SERVICE_UNAVAILABLE, ProblemDetail.forStatusAndDetail(
                    HttpStatus.SERVICE_UNAVAILABLE, "Consent can't be checked right now. Try again shortly."), e);
        }
        if (decision == null || !decision.allowed() || decision.scope() == null) {
            throw new ErrorResponseException(HttpStatus.FORBIDDEN, ProblemDetail.forStatusAndDetail(
                    HttpStatus.FORBIDDEN, "This patient has not shared their record with you."), null);
        }
        return decision.scope();
    }
}
