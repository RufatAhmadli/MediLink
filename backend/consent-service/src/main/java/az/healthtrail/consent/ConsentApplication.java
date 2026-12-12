package az.healthtrail.consent;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** consent-service: access requests, QR share tokens, revoking access, the tamper-evident access log. */
@SpringBootApplication
public class ConsentApplication {

    public static void main(String[] args) {
        SpringApplication.run(ConsentApplication.class, args);
    }
}
