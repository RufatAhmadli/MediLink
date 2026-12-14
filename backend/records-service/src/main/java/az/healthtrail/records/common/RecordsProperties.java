package az.healthtrail.records.common;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * records-service settings under {@code healthtrail.records}.
 *
 * @param consentUrl where consent-service is reached on the private network ({@code CONSENT_URL})
 */
@ConfigurationProperties("healthtrail.records")
public record RecordsProperties(@DefaultValue("http://localhost:8084") String consentUrl) {
}
