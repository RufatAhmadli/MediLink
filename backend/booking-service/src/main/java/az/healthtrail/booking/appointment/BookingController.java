package az.healthtrail.booking.appointment;

import az.healthtrail.shared.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** A patient's own visits: book, list, cancel. */
@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookings;

    /** Instant visits come back BOOKED; request visits come back PENDING until the doctor answers. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('PATIENT')")
    public AppointmentDto book(@Valid @RequestBody BookRequest request, CurrentUser user) {
        return bookings.book(request, user);
    }

    @GetMapping
    @PreAuthorize("hasRole('PATIENT')")
    public List<AppointmentDto> mine(CurrentUser user) {
        return bookings.mine(user.personId());
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasRole('PATIENT')")
    public AppointmentDto cancel(@PathVariable String id, CurrentUser user) {
        return bookings.cancel(id, user.personId());
    }
}
