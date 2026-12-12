package az.healthtrail.identity.auth;

/**
 * The signed-in user, in the shape the frontend already uses.
 *
 * @param role           "patient", "doctor" or "lab"
 * @param personId       patient, practitioner or lab staff id
 * @param organizationId clinic of a doctor or lab of lab staff; null for patients
 */
public record UserDto(
        String id,
        String email,
        String role,
        String displayName,
        String personId,
        String organizationId) {
}
