package az.healthtrail.identity.directory;

import java.util.List;

/** A doctor as the frontend shows it. {@code sex} is "male" or "female". */
public record PractitionerDto(
        String id,
        String name,
        String sex,
        String specialty,
        String organizationId,
        List<String> languages,
        String bio,
        int yearsExperience) {
}
