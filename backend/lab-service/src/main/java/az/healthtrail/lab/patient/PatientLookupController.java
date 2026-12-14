package az.healthtrail.lab.patient;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Lab staff at the counter find the patient by the number on their HealthTrail card. */
@RestController
@RequestMapping("/api/lab/patients")
@RequiredArgsConstructor
@PreAuthorize("hasRole('LAB_STAFF')")
public class PatientLookupController {

    private final IdentityClient identity;

    @GetMapping
    public PatientSummary byNumber(@RequestParam @NotBlank @Size(max = 20) String number) {
        return identity.byNumber(number.strip());
    }
}
