package az.healthtrail.records;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/** records-service: results, timeline, visit summaries, the doctor's results inbox, FHIR endpoints. */
@SpringBootApplication
@ConfigurationPropertiesScan
public class RecordsApplication {

    public static void main(String[] args) {
        SpringApplication.run(RecordsApplication.class, args);
    }
}
