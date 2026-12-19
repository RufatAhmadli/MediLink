package az.healthtrail.booking.appointment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import az.healthtrail.shared.test.PostgresTestcontainer;
import az.healthtrail.shared.test.TestTokens;
import java.time.LocalTime;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@Import({PostgresTestcontainer.class, TestTokens.class})
class DemoAppointmentsTest {

    @Autowired MockMvc mvc;
    @Autowired TestTokens tokens;
    @Autowired AppointmentRepository appointments;

    @Test
    void faridHasPastAndUpcomingVisits() throws Exception {
        mvc.perform(get("/api/bookings").header("Authorization", tokens.bearer(tokens.patient("pt-farid"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", contains("apt-demo-farid-03", "apt-demo-farid-02", "apt-demo-farid-01")))
                .andExpect(jsonPath("$[0].status").value("PENDING"))
                .andExpect(jsonPath("$[2].status").value("FULFILLED"));
    }

    @Test
    void drHasanovaHasARequestToAnswer() throws Exception {
        mvc.perform(get("/api/bookings/requests").header("Authorization", tokens.bearer(tokens.doctor("pr-hasanova", "org-bcc"))))
                .andExpect(jsonPath("$[*].id", hasItem("apt-demo-farid-03")))
                .andExpect(jsonPath("$[?(@.id == 'apt-demo-farid-03')].patientName", hasItem("Farid Novruzov")));
    }

    @Test
    void timesAreBakuTimeAndLastAsLongAsTheVisit() {
        Appointment echo = appointments.findById("apt-demo-farid-03").orElseThrow();
        assertThat(LocalTime.ofInstant(echo.getStartsAt(), ZoneId.of("Asia/Baku"))).isEqualTo(LocalTime.of(15, 0));
        assertThat(echo.getEndsAt()).isEqualTo(echo.getStartsAt().plusSeconds(3600));
        assertThat(echo.getCreatedAt()).isBefore(echo.getStartsAt());
    }
}
