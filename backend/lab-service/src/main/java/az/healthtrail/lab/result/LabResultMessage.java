package az.healthtrail.lab.result;

import java.time.Instant;
import java.util.List;

/**
 * "Lab result published", sent to records-service through the outbox. Carries the signature, so records can show
 * the result as verified and anyone can check it later with {@code /api/lab/results/{reportId}/verify}.
 */
public record LabResultMessage(
        String reportId,
        String patientId,
        String labId,
        String performerId,
        String performerName,
        List<String> testIds,
        Instant issuedAt,
        List<ObservationDto> observations,
        String signature,
        String signingKeyId) {

    public static final String TYPE = "LabResultPublished";
}
