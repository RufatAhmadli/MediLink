package az.healthtrail.shared.security;

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

/** Turns the token's {@code role} claim (PATIENT, DOCTOR, LAB_STAFF) into ROLE_PATIENT and so on. */
public final class JwtRoles {

    private JwtRoles() {
    }

    /** Lets controllers use {@code @PreAuthorize("hasRole('LAB_STAFF')")}. */
    public static JwtAuthenticationConverter authenticationConverter() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName("role");
        authorities.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }
}
