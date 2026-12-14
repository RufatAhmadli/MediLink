package az.healthtrail.records.timeline;

import az.healthtrail.records.consent.AccessAction;
import az.healthtrail.records.consent.ConsentScope;
import az.healthtrail.shared.security.CurrentUser;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * A doctor reads a patient's record, from every lab and clinic, only with the patient's consent. With a
 * lab-results-only consent the timeline leaves out other doctors' visit summaries.
 */
@RestController
@RequestMapping("/api/records/patients/{patientId}")
@RequiredArgsConstructor
@PreAuthorize("hasRole('DOCTOR')")
public class PatientRecordController {

    private final RecordQueries records;
    private final RecordAccess access;

    @GetMapping("/timeline")
    public List<TimelineItemDto> timeline(@PathVariable String patientId, CurrentUser user) {
        ConsentScope scope = access.checkDoctorMayRead(user, patientId, AccessAction.VIEWED_TIMELINE, null);
        return records.timeline(patientId).stream()
                .filter(item -> scope == ConsentScope.ALL || item.kind() == TimelineItemDto.Kind.LAB_RESULT)
                .toList();
    }

    @GetMapping("/trend")
    public List<TrendPointDto> trend(@PathVariable String patientId, @RequestParam @NotBlank String loinc,
                                     CurrentUser user) {
        access.checkDoctorMayRead(user, patientId, AccessAction.VIEWED_TREND, loinc);
        return records.trend(patientId, loinc);
    }
}
