package az.healthtrail.lab;

import az.healthtrail.shared.test.PostgresTestcontainer;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(PostgresTestcontainer.class)
class LabApplicationTests {

    @Test
    void startsAgainstARealDatabase() {
    }
}
