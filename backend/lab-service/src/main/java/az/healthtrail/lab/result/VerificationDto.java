package az.healthtrail.lab.result;

import java.time.Instant;

/** Whether a lab report is exactly what the lab signed. {@code valid} is false if anything was changed. */
public record VerificationDto(String reportId, boolean valid, String labId, String signedBy, Instant signedAt, String keyId) {
}
