package az.healthtrail.consent;

import az.healthtrail.shared.test.PostgresTestcontainer;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(PostgresTestcontainer.class)
class ConsentApplicationTests {

    @Test
    void startsAgainstARealDatabase() {
    }
}
