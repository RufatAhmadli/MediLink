package az.healthtrail.records.timeline;

import az.healthtrail.shared.security.CurrentUser;
import org.springframework.stereotype.Component;

/**
 * Decides whether a doctor may read a patient's record. For now any doctor may; consent-service will make this
 * "only with the patient's consent" and log every read for the patient's access log.
 */
@Component
public class RecordAccess {

    public void checkDoctorMayRead(CurrentUser doctor, String patientId) {
        // consent check comes with consent-service
    }
}
