package az.healthtrail.lab.common;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * lab-service settings under {@code healthtrail.lab}.
 *
 * @param signingKey PKCS#8 PEM RSA private key that signs results ({@code LAB_SIGNING_KEY}). Empty: a temporary key
 *                   is generated, and results signed before a restart no longer verify. Set it in production.
 */
@ConfigurationProperties("healthtrail.lab")
public record LabProperties(String signingKey) {
}
