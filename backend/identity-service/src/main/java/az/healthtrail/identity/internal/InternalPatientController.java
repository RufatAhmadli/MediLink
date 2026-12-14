package az.healthtrail.identity.internal;

import az.healthtrail.identity.patient.PatientRepository;
import az.healthtrail.shared.web.NotFoundException;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Patient lookups for other services (lab, records, consent, booking), e.g. to show names on a doctor's list.
 * Reached only over the private network: the gateway has no route to {@code /internal}.
 */
@RestController
@RequestMapping("/internal/patients")
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InternalPatientController {

    private final PatientRepository patients;
    private final InternalMapper mapper;

    @GetMapping("/{id}")
    public PatientSummaryDto get(@PathVariable String id) {
        return patients.findById(id).map(mapper::toSummary).orElseThrow(() -> new NotFoundException("Patient", id));
    }

    /** Many at once: {@code ?ids=pt-a,pt-b}. Unknown ids are left out. */
    @GetMapping(params = "ids")
    public List<PatientSummaryDto> getMany(@RequestParam @Size(max = 200) List<String> ids) {
        return patients.findAllById(ids).stream().map(mapper::toSummary).toList();
    }

    /** By the patient number on their card: {@code ?number=MDL-1043-7720}. Used by lab staff at the counter. */
    @GetMapping(params = "number")
    public PatientSummaryDto getByNumber(@RequestParam String number) {
        String identifier = number.strip().toUpperCase(Locale.ROOT);
        return patients.findByIdentifier(identifier).map(mapper::toSummary)
                .orElseThrow(() -> new NotFoundException("Patient", identifier));
    }
}
