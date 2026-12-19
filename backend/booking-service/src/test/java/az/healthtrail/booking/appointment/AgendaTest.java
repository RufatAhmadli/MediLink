package az.healthtrail.booking.appointment;

import static az.healthtrail.booking.TestDates.baku;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import az.healthtrail.booking.TestDates;
import az.healthtrail.shared.test.PostgresTestcontainer;
import az.healthtrail.shared.test.TestTokens;
import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@Import({PostgresTestcontainer.class, TestTokens.class})
class AgendaTest {

    @Autowired MockMvc mvc;
    @Autowired TestTokens tokens;
    @Autowired AppointmentRepository appointments;

    @Test
    void aDoctorSeesTheirDayInOrderWithoutCancelledVisits() throws Exception {
        LocalDate tuesday = TestDates.in(30, DayOfWeek.TUESDAY);
        book("pt-agenda1", "vt-mah-consult", baku(tuesday, 15, 0));
        book("pt-agenda2", "vt-mah-consult", baku(tuesday, 11, 0));
        String cancelled = idOf(book("pt-agenda3", "vt-mah-consult", baku(tuesday, 13, 0)));
        mvc.perform(post("/api/bookings/{id}/cancel", cancelled).header("Authorization", patient("pt-agenda3")));
        book("pt-agenda4", "vt-mah-consult", baku(tuesday.plusDays(1), 11, 0));   // another day

        mvc.perform(get("/api/bookings/agenda").param("date", tuesday.toString()).header("Authorization", mahmudov()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].patientId", contains("pt-agenda2", "pt-agenda1")))
                .andExpect(jsonPath("$[0].status").value("PENDING"));
    }

    @Test
    void aDoctorApprovesARequest() throws Exception {
        String id = idOf(book("pt-agenda5", "vt-mah-consult", baku(TestDates.in(31, DayOfWeek.MONDAY), 12, 0)));

        mvc.perform(get("/api/bookings/requests").header("Authorization", mahmudov()))
                .andExpect(jsonPath("$[*].id", hasItem(id)));
        mvc.perform(post("/api/bookings/{id}/approve", id).header("Authorization", mahmudov()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BOOKED"));
        mvc.perform(get("/api/bookings/requests").header("Authorization", mahmudov()))
                .andExpect(jsonPath("$[*].id", not(hasItem(id))));
        mvc.perform(post("/api/bookings/{id}/decline", id).header("Authorization", mahmudov()))
                .andExpect(status().isConflict());
    }

    @Test
    void decliningFreesTheTime() throws Exception {
        Instant start = baku(TestDates.in(32, DayOfWeek.MONDAY), 12, 0);
        String id = idOf(book("pt-agenda6", "vt-mah-consult", start));

        mvc.perform(post("/api/bookings/{id}/decline", id).header("Authorization", mahmudov()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DECLINED"));
        mvc.perform(get("/api/bookings").header("Authorization", patient("pt-agenda6")))
                .andExpect(jsonPath("$[0].status").value("DECLINED"));
        book("pt-agenda7", "vt-mah-consult", start).andExpect(status().isCreated());
    }

    @Test
    void aDoctorCanOnlyAnswerTheirOwnRequests() throws Exception {
        String id = idOf(book("pt-agenda8", "vt-mah-consult", baku(TestDates.in(33, DayOfWeek.MONDAY), 12, 0)));
        mvc.perform(post("/api/bookings/{id}/approve", id)
                        .header("Authorization", tokens.bearer(tokens.doctor("pr-hasanova", "org-bcc"))))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/bookings/{id}/approve", id).header("Authorization", patient("pt-agenda8")))
                .andExpect(status().isForbidden());
    }

    @Test
    void anInstantBookingNeedsNoAnswer() throws Exception {
        String id = idOf(book("pt-agenda9", "vt-has-consult", baku(TestDates.in(34, DayOfWeek.MONDAY), 9, 0)));
        mvc.perform(post("/api/bookings/{id}/approve", id)
                        .header("Authorization", tokens.bearer(tokens.doctor("pr-hasanova", "org-bcc"))))
                .andExpect(status().isConflict());
    }

    @Test
    void aRequestWhoseTimeHasPassedCanOnlyBeDeclined() throws Exception {
        Instant start = Instant.now().minus(1, ChronoUnit.HOURS);
        Appointment late = appointments.save(Appointment.builder()
                .patientId("pt-agenda10").patientName("Test Patient")
                .practitionerId("pr-mahmudov").practitionerName("Dr. Tural Mahmudov").organizationId("org-aile")
                .visitTypeId("vt-mah-consult").visitTypeName("Neurology consultation").priceAzn(new BigDecimal("70"))
                .startsAt(start).endsAt(start.plus(40, ChronoUnit.MINUTES)).status(AppointmentStatus.PENDING)
                .build());

        mvc.perform(post("/api/bookings/{id}/approve", late.getId()).header("Authorization", mahmudov()))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/bookings/{id}/decline", late.getId()).header("Authorization", mahmudov()))
                .andExpect(status().isOk());
    }

    private ResultActions book(String patientId, String visitTypeId, Instant start) throws Exception {
        return mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON)
                .content("{\"visitTypeId\":\"" + visitTypeId + "\",\"start\":\"" + start + "\"}")
                .header("Authorization", patient(patientId)));
    }

    private String patient(String patientId) {
        return tokens.bearer(tokens.patient(patientId));
    }

    private String mahmudov() {
        return tokens.bearer(tokens.doctor("pr-mahmudov", "org-aile"));
    }

    private static String idOf(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    }
}
