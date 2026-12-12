package az.healthtrail.identity.internal;

import java.time.LocalDate;

/** What other services need to show a patient: no phone, email or address. {@code sex} is "male" or "female". */
public record PatientSummaryDto(String id, String name, LocalDate birthDate, String sex, String identifier) {
}
