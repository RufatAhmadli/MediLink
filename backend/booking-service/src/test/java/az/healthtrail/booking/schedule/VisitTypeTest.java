package az.healthtrail.booking.schedule;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import az.healthtrail.shared.test.PostgresTestcontainer;
import az.healthtrail.shared.test.TestTokens;
import java.time.DayOfWeek;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Import({PostgresTestcontainer.class, TestTokens.class})
class VisitTypeTest {

    @Autowired MockMvc mvc;
    @Autowired TestTokens tokens;
    @Autowired ScheduleRepository schedules;

    @Test
    void listsWhatADoctorOffersCheapestFirst() throws Exception {
        mvc.perform(get("/api/bookings/visit-types").param("practitionerId", "pr-hasanova")
                        .header("Authorization", tokens.bearer(tokens.patient("pt-elshad"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[*].id", contains("vt-has-consult", "vt-has-ecg", "vt-has-echo")))
                .andExpect(jsonPath("$[0].durationMinutes").value(30))
                .andExpect(jsonPath("$[0].priceAzn").value(60.0))
                .andExpect(jsonPath("$[0].bookingMode").value("INSTANT"))
                .andExpect(jsonPath("$[2].bookingMode").value("REQUEST"));
    }

    @Test
    void needsALogin() throws Exception {
        mvc.perform(get("/api/bookings/visit-types").param("practitionerId", "pr-hasanova"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @Transactional
    void demoDoctorsWorkWeekdaysAndSomeSaturdays() {
        Schedule hasanova = schedules.findById("pr-hasanova").orElseThrow();
        assertThat(hasanova.zone().getId()).isEqualTo("Asia/Baku");
        assertThat(hasanova.hoursOn(DayOfWeek.MONDAY))
                .containsExactly(new WorkingHours(1, LocalTime.of(9, 0), LocalTime.of(17, 0)));
        assertThat(hasanova.hoursOn(DayOfWeek.SATURDAY))
                .containsExactly(new WorkingHours(6, LocalTime.of(10, 0), LocalTime.of(14, 0)));
        assertThat(hasanova.hoursOn(DayOfWeek.SUNDAY)).isEmpty();
        assertThat(schedules.findById("pr-aliyev").orElseThrow().hoursOn(DayOfWeek.SATURDAY)).isEmpty();
    }
}
