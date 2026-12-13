package az.healthtrail.lab.patient;

import java.time.LocalDate;

/** A patient as identity-service describes them to other services: no contact details. */
public record PatientSummary(String id, String name, LocalDate birthDate, String sex, String identifier) {
}
