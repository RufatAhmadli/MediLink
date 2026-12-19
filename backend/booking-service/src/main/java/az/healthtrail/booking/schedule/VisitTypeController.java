package az.healthtrail.booking.schedule;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** What a doctor offers, cheapest first, so a patient can pick a visit before looking for a time. */
@RestController
@RequiredArgsConstructor
public class VisitTypeController {

    private final VisitTypeRepository visitTypes;
    private final VisitTypeMapper mapper;

    @GetMapping("/api/bookings/visit-types")
    @Transactional(readOnly = true)
    public List<VisitTypeDto> forDoctor(@RequestParam String practitionerId) {
        return visitTypes.findByPractitionerIdAndActiveTrueOrderByPriceAzn(practitionerId).stream()
                .map(mapper::toDto).toList();
    }
}
