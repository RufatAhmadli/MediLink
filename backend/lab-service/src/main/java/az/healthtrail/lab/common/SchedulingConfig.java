package az.healthtrail.lab.common;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Runs {@code @Scheduled} jobs, such as the outbox relay. */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
