package az.healthtrail.booking.appointment;

import az.healthtrail.shared.security.CurrentUser;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The doctor's day, and their answers to requested visits. */
@RestController
@RequestMapping("/api/bookings")
@PreAuthorize("hasRole('DOCTOR')")
@RequiredArgsConstructor
public class AgendaController {

    private final AgendaService agenda;

    @GetMapping("/agenda")
    public List<AppointmentDto> day(@RequestParam(required = false) @Nullable LocalDate date, CurrentUser user) {
        return agenda.day(user.personId(), date);
    }

    @GetMapping("/requests")
    public List<AppointmentDto> requests(CurrentUser user) {
        return agenda.requests(user.personId());
    }

    @PostMapping("/{id}/approve")
    public AppointmentDto approve(@PathVariable String id, CurrentUser user) {
        return agenda.approve(id, user.personId());
    }

    @PostMapping("/{id}/decline")
    public AppointmentDto decline(@PathVariable String id, CurrentUser user) {
        return agenda.decline(id, user.personId());
    }
}
