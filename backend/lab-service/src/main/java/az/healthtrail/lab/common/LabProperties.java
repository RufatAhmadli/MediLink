package az.healthtrail.lab.common;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * lab-service settings under {@code healthtrail.lab}.
 *
 * @param signingKey PKCS#8 PEM RSA private key that signs results ({@code LAB_SIGNING_KEY}). Empty: a temporary key
 *                   is generated, and results signed before a restart no longer verify. Set it in production.
 * @param recordsUrl where records-service is reached on the private network ({@code RECORDS_URL})
 */
@ConfigurationProperties("healthtrail.lab")
public record LabProperties(String signingKey, @DefaultValue("http://localhost:8083") String recordsUrl) {
}
