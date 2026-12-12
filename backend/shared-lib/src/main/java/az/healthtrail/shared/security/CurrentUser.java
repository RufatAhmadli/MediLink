package az.healthtrail.shared.security;

import org.jspecify.annotations.Nullable;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * The caller, read from their access token. Add a {@code CurrentUser user} parameter to any controller method
 * that needs a login; Swagger UI does not show it as a parameter.
 *
 * @param accountId      login id ({@code u-…}), the token's {@code sub}
 * @param role           PATIENT, DOCTOR or LAB_STAFF
 * @param personId       patient, practitioner or lab staff id ({@code pt-…}, {@code pr-…}, {@code ls-…})
 * @param organizationId the doctor's clinic or the lab staff's lab; null for patients
 */
public record CurrentUser(
        String accountId,
        String role,
        String personId,
        @Nullable String organizationId,
        String name) {

    public static final String PATIENT = "PATIENT";
    public static final String DOCTOR = "DOCTOR";
    public static final String LAB_STAFF = "LAB_STAFF";

    public static CurrentUser from(Jwt token) {
        return new CurrentUser(token.getSubject(), token.getClaimAsString("role"), token.getClaimAsString("pid"),
                token.getClaimAsString("org"), token.getClaimAsString("name"));
    }

    public boolean isPatient() {
        return PATIENT.equals(role);
    }

    public boolean isDoctor() {
        return DOCTOR.equals(role);
    }

    public boolean isLabStaff() {
        return LAB_STAFF.equals(role);
    }
}
