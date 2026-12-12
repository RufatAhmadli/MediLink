package az.healthtrail.shared.security;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Settings under {@code healthtrail.security}, used by every service except identity.
 *
 * @param identityUrl where identity-service runs; its public signing key is read from
 *                    {@code <identityUrl>/.well-known/jwks.json}
 * @param issuer      the {@code iss} claim identity puts in every access token
 * @param publicPaths paths that need no token. {@code /internal/**} is for service-to-service calls over the
 *                    private network; the gateway never routes it.
 */
@ConfigurationProperties("healthtrail.security")
public record ServiceSecurityProperties(
        @DefaultValue("http://localhost:8081") String identityUrl,
        @DefaultValue("healthtrail-identity") String issuer,
        @DefaultValue({"/internal/**", "/v3/api-docs/**", "/actuator/health/**", "/error"}) List<String> publicPaths) {

    public String jwksUri() {
        return identityUrl.replaceAll("/+$", "") + "/.well-known/jwks.json";
    }
}
