package az.healthtrail.identity.me;

import java.time.LocalDate;

/** A patient's own details, as the frontend's Patient type. {@code sex} is "male" or "female". */
public record PatientProfileDto(
        String id,
        String name,
        LocalDate birthDate,
        String sex,
        String phone,
        String email,
        String identifier,
        String area) {
}
