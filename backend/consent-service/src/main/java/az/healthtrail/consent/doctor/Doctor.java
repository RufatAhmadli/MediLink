package az.healthtrail.consent.doctor;

/** A doctor from identity-service's public directory (only what consent needs). */
public record Doctor(String id, String name, String organizationId) {
}
