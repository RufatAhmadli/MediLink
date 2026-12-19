package az.healthtrail.booking.appointment;

import static az.healthtrail.booking.TestDates.baku;
import static org.assertj.core.api.Assertions.assertThat;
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
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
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
class BookingTest {

    @Autowired MockMvc mvc;
    @Autowired TestTokens tokens;
    @Autowired AppointmentRepository appointments;

    @Test
    void anInstantVisitIsBookedAtOnce() throws Exception {
        LocalDate monday = TestDates.in(20, DayOfWeek.MONDAY);
        Instant start = baku(monday, 11, 0);
        book("pt-book1", "vt-has-consult", start)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.status").value("BOOKED"))
                .andExpect(jsonPath("$.patientName").value("Test Patient"))
                .andExpect(jsonPath("$.practitionerName").value("Dr. Leyla Hasanova"))
                .andExpect(jsonPath("$.organizationId").value("org-bcc"))
                .andExpect(jsonPath("$.visitTypeName").value("Cardiology consultation"))
                .andExpect(jsonPath("$.priceAzn").value(60.0))
                .andExpect(jsonPath("$.startsAt").value(start.toString()))
                .andExpect(jsonPath("$.endsAt").value(baku(monday, 11, 30).toString()))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());

        mvc.perform(get("/api/availability").param("visitTypeId", "vt-has-consult").param("from", monday.toString())
                        .param("days", "1").header("Authorization", patient("pt-book1")))
                .andExpect(jsonPath("$.days[0].slots[*].start", not(hasItem(start.toString()))));
    }

    @Test
    void aRequestVisitWaitsForTheDoctor() throws Exception {
        book("pt-book2", "vt-has-echo", baku(TestDates.in(21, DayOfWeek.MONDAY), 14, 0))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.priceAzn").value(140.0));
    }

    @Test
    void theSameTimeCannotBeBookedTwice() throws Exception {
        Instant start = baku(TestDates.in(22, DayOfWeek.MONDAY), 9, 0);
        book("pt-book3", "vt-has-consult", start).andExpect(status().isCreated());
        book("pt-book4", "vt-has-ecg", start)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("That time is not free. Please pick another one."));
    }

    @Test
    void onlyOfferedTimesCanBeBooked() throws Exception {
        LocalDate monday = TestDates.in(23, DayOfWeek.MONDAY);
        book("pt-book5", "vt-has-consult", baku(monday, 3, 0)).andExpect(status().isConflict());      // before opening
        book("pt-book5", "vt-has-consult", baku(monday, 9, 10)).andExpect(status().isConflict());     // not on the half hour
        book("pt-book5", "vt-has-echo", baku(monday, 16, 30)).andExpect(status().isConflict());       // runs past closing
        book("pt-book5", "vt-has-consult", baku(monday.with(DayOfWeek.SUNDAY), 10, 0)).andExpect(status().isConflict());
        book("pt-book5", "vt-has-consult", Instant.now().plus(10, ChronoUnit.MINUTES)).andExpect(status().isConflict());
        book("pt-book5", "vt-nope", baku(monday, 9, 0)).andExpect(status().isBadRequest());
    }

    @Test
    void whenTwoPatientsPickTheSameTimeAtOnceOnlyOneGetsIt() throws Exception {
        Instant start = baku(TestDates.in(24, DayOfWeek.WEDNESDAY), 15, 0);
        int patients = 6;
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(patients);
        try {
            List<Callable<Integer>> attempts = java.util.stream.IntStream.range(0, patients)
                    .<Callable<Integer>>mapToObj(i -> () -> {
                        go.await();
                        return book("pt-race" + i, "vt-has-consult", start).andReturn().getResponse().getStatus();
                    })
                    .toList();
            List<Future<Integer>> results = attempts.stream().map(pool::submit).toList();
            go.countDown();
            List<Integer> statuses = new java.util.ArrayList<>();
            for (Future<Integer> result : results) {
                statuses.add(result.get());
            }
            assertThat(statuses).containsOnly(201, 409);
            assertThat(statuses).filteredOn(s -> s == 201).hasSize(1);
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void aPatientSeesOnlyTheirOwnVisitsLatestFirst() throws Exception {
        LocalDate thursday = TestDates.in(25, DayOfWeek.THURSDAY);
        book("pt-book6", "vt-ali-followup", baku(thursday, 10, 0));
        book("pt-book6", "vt-ali-consult", baku(thursday, 15, 0));
        book("pt-book7", "vt-ali-consult", baku(thursday, 12, 0));

        mvc.perform(get("/api/bookings").header("Authorization", patient("pt-book6")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].visitTypeId").value("vt-ali-consult"))
                .andExpect(jsonPath("$[1].visitTypeId").value("vt-ali-followup"));
    }

    @Test
    void cancellingFreesTheTime() throws Exception {
        LocalDate friday = TestDates.in(26, DayOfWeek.FRIDAY);
        Instant start = baku(friday, 10, 0);
        String id = idOf(book("pt-book8", "vt-ism-consult", start));

        mvc.perform(post("/api/bookings/{id}/cancel", id).header("Authorization", patient("pt-other")))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/bookings/{id}/cancel", id).header("Authorization", patient("pt-book8")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        mvc.perform(post("/api/bookings/{id}/cancel", id).header("Authorization", patient("pt-book8")))
                .andExpect(status().isConflict());

        book("pt-book9", "vt-ism-consult", start).andExpect(status().isCreated());
    }

    @Test
    void aVisitThatHasStartedCannotBeCancelled() throws Exception {
        Instant start = Instant.now().minus(10, ChronoUnit.MINUTES);
        Appointment started = appointments.save(Appointment.builder()
                .patientId("pt-book10").patientName("Test Patient")
                .practitionerId("pr-ismayilov").practitionerName("Dr. Kamran Ismayilov").organizationId("org-genclik")
                .visitTypeId("vt-ism-consult").visitTypeName("GP consultation").priceAzn(new BigDecimal("30"))
                .startsAt(start).endsAt(start.plus(20, ChronoUnit.MINUTES)).status(AppointmentStatus.BOOKED)
                .build());

        mvc.perform(post("/api/bookings/{id}/cancel", started.getId()).header("Authorization", patient("pt-book10")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("This visit has already started."));
    }

    @Test
    void onlyPatientsBook() throws Exception {
        mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"visitTypeId\":\"vt-has-consult\",\"start\":\"2030-01-07T05:00:00Z\"}")
                        .header("Authorization", tokens.bearer(tokens.doctor("pr-hasanova", "org-bcc"))))
                .andExpect(status().isForbidden());
    }

    private ResultActions book(String patientId, String visitTypeId, Instant start) throws Exception {
        return mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON)
                .content("{\"visitTypeId\":\"" + visitTypeId + "\",\"start\":\"" + start + "\"}")
                .header("Authorization", patient(patientId)));
    }

    private String patient(String patientId) {
        return tokens.bearer(tokens.patient(patientId));
    }

    private static String idOf(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    }
}
