package az.healthtrail.booking.availability;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** When a patient can book a visit: the doctor's working hours minus the time already taken. */
@RestController
@RequiredArgsConstructor
public class AvailabilityController {

    private final AvailabilityService availability;

    @GetMapping("/api/availability")
    public AvailabilityDto forVisit(
            @RequestParam String visitTypeId,
            @RequestParam(required = false) @Nullable LocalDate from,
            @RequestParam(defaultValue = "7") @Min(1) @Max(21) int days) {
        return availability.forVisit(visitTypeId, from, days);
    }
}
