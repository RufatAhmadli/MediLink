package az.healthtrail.records.timeline;

import az.healthtrail.shared.security.CurrentUser;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The signed-in patient's own record. */
@RestController
@RequestMapping("/api/records/me")
@RequiredArgsConstructor
@PreAuthorize("hasRole('PATIENT')")
public class MyRecordController {

    private final RecordQueries records;

    @GetMapping("/timeline")
    public List<TimelineItemDto> timeline(CurrentUser user) {
        return records.timeline(user.personId());
    }

    /** {@code ?loinc=4548-4} for HbA1c. */
    @GetMapping("/trend")
    public List<TrendPointDto> trend(@RequestParam @NotBlank String loinc, CurrentUser user) {
        return records.trend(user.personId(), loinc);
    }
}
