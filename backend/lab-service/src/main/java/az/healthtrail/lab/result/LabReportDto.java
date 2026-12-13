package az.healthtrail.lab.result;

import java.time.Instant;
import java.util.List;

/** A published lab result as the lab sees it. */
public record LabReportDto(
        String id,
        String patientId,
        String patientName,
        String patientNumber,
        String labId,
        String performerId,
        String performerName,
        List<String> testIds,
        Instant issuedAt,
        List<ObservationDto> observations,
        String signingKeyId) {
}
