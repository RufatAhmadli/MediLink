package az.healthtrail.booking.availability;

import static az.healthtrail.booking.TestDates.baku;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import az.healthtrail.booking.TestDates;
import az.healthtrail.booking.appointment.Appointment;
import az.healthtrail.booking.appointment.AppointmentRepository;
import az.healthtrail.booking.appointment.AppointmentStatus;
import az.healthtrail.shared.test.PostgresTestcontainer;
import az.healthtrail.shared.test.TestTokens;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@Import({PostgresTestcontainer.class, TestTokens.class})
class AvailabilityTest {

    @Autowired MockMvc mvc;
    @Autowired TestTokens tokens;
    @Autowired AppointmentRepository appointments;

    @Test
    void offersEveryHalfHourWhereTheWholeVisitFits() throws Exception {
        LocalDate monday = TestDates.in(10, DayOfWeek.MONDAY);
        availability("vt-has-consult", monday, 1)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.practitionerId").value("pr-hasanova"))
                .andExpect(jsonPath("$.bookingMode").value("INSTANT"))
                .andExpect(jsonPath("$.timeZone").value("Asia/Baku"))
                .andExpect(jsonPath("$.days[0].date").value(monday.toString()))
                .andExpect(jsonPath("$.days[0].slots", hasSize(16)))   // 09:00 … 16:30, each 30 min, closes 17:00
                .andExpect(jsonPath("$.days[0].slots[0].start").value(baku(monday, 9, 0).toString()))
                .andExpect(jsonPath("$.days[0].slots[0].end").value(baku(monday, 9, 30).toString()))
                .andExpect(jsonPath("$.days[0].slots[15].start").value(baku(monday, 16, 30).toString()));

        availability("vt-has-echo", monday, 1)   // 60 minutes: the last start is 16:00
                .andExpect(jsonPath("$.days[0].slots", hasSize(15)))
                .andExpect(jsonPath("$.days[0].slots[14].start").value(baku(monday, 16, 0).toString()));
    }

    @Test
    void followsTheWeeklyHours() throws Exception {
        LocalDate saturday = TestDates.in(11, DayOfWeek.SATURDAY);
        availability("vt-has-consult", saturday, 2)
                .andExpect(jsonPath("$.days", hasSize(2)))
                .andExpect(jsonPath("$.days[0].slots", hasSize(8)))     // Saturday 10:00–14:00
                .andExpect(jsonPath("$.days[1].slots", hasSize(0)));    // Sunday off
    }

    @Test
    void leavesOutTimeThatIsAlreadyTaken() throws Exception {
        LocalDate tuesday = TestDates.in(12, DayOfWeek.TUESDAY);
        save(tuesday, 10, 0, 45, AppointmentStatus.BOOKED);     // 10:00–10:45 blocks 10:00 and 10:30
        save(tuesday, 13, 0, 30, AppointmentStatus.PENDING);    // a request holds its time too
        save(tuesday, 15, 0, 30, AppointmentStatus.CANCELLED);  // a cancelled one frees it again

        availability("vt-has-consult", tuesday, 1)
                .andExpect(jsonPath("$.days[0].slots", hasSize(13)))
                .andExpect(jsonPath("$.days[0].slots[*].start", not(hasItem(baku(tuesday, 10, 0).toString()))))
                .andExpect(jsonPath("$.days[0].slots[*].start", not(hasItem(baku(tuesday, 10, 30).toString()))))
                .andExpect(jsonPath("$.days[0].slots[*].start", not(hasItem(baku(tuesday, 13, 0).toString()))))
                .andExpect(jsonPath("$.days[0].slots[*].start", hasItem(baku(tuesday, 11, 0).toString())))
                .andExpect(jsonPath("$.days[0].slots[*].start", hasItem(baku(tuesday, 15, 0).toString())));
    }

    @Test
    void neverOffersTimeWithinTheNextHour() throws Exception {
        String inAnHour = Instant.now().plus(FreeTime.NOTICE).minusSeconds(5).toString();
        mvc.perform(get("/api/availability").param("visitTypeId", "vt-mah-consult").header("Authorization", patient()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.days", hasSize(7)))
                .andExpect(jsonPath("$.days[*].slots[*].start", everyItem(greaterThanOrEqualTo(inAnHour))));
    }

    @Test
    void refusesUnknownVisitsAndLongRanges() throws Exception {
        mvc.perform(get("/api/availability").param("visitTypeId", "vt-nope").header("Authorization", patient()))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/availability").param("visitTypeId", "vt-has-consult").param("days", "60")
                        .header("Authorization", patient()))
                .andExpect(status().isBadRequest());
    }

    private ResultActions availability(String visitTypeId, LocalDate from, int days) throws Exception {
        return mvc.perform(get("/api/availability").param("visitTypeId", visitTypeId)
                .param("from", from.toString()).param("days", String.valueOf(days)).header("Authorization", patient()));
    }

    private String patient() {
        return tokens.bearer(tokens.patient("pt-elshad"));
    }

    private void save(LocalDate day, int hour, int minute, int minutes, AppointmentStatus status) {
        Instant start = baku(day, hour, minute);
        appointments.save(Appointment.builder()
                .patientId("pt-other").patientName("Other Patient")
                .practitionerId("pr-hasanova").practitionerName("Dr. Leyla Hasanova").organizationId("org-bcc")
                .visitTypeId("vt-has-consult").visitTypeName("Cardiology consultation").priceAzn(new BigDecimal("60"))
                .startsAt(start).endsAt(start.plusSeconds(minutes * 60L)).status(status)
                .build());
    }
}
