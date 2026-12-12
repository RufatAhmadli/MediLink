package az.healthtrail.identity.directory;

/** A clinic or lab as the frontend shows it. {@code type} is "clinic" or "lab". */
public record OrganizationDto(
        String id,
        String type,
        String name,
        String shortName,
        String area,
        String address,
        String phone,
        boolean partner) {
}
