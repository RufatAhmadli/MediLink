package az.healthtrail.identity.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Settings under {@code healthtrail.auth}.
 *
 * @param issuer          the {@code iss} claim of every access token
 * @param accessTokenTtl  how long an access token is valid; short, because it cannot be revoked
 * @param refreshTokenTtl how long a refresh token is valid
 * @param privateKey      RSA private key (PKCS#8, PEM or base64). Empty: a new key is generated at startup,
 *                        which is fine locally but logs everyone out on every restart.
 * @param demoLogin       allows one-click login into the seeded {@code .demo} accounts. Turn off with real data.
 */
@Validated
@ConfigurationProperties("healthtrail.auth")
public record AuthProperties(
        @NotBlank String issuer,
        @NotNull Duration accessTokenTtl,
        @NotNull Duration refreshTokenTtl,
        String privateKey,
        boolean demoLogin) {
}
