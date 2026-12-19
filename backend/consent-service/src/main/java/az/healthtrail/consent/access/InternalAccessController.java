package az.healthtrail.consent.access;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** records-service asks here before showing a doctor a patient's record. Private network only. */
@RestController
@RequestMapping("/internal/access-checks")
@RequiredArgsConstructor
public class InternalAccessController {

    private final AccessService access;

    @PostMapping
    public AccessDecision check(@Valid @RequestBody AccessCheckRequest request) {
        return access.check(request);
    }
}
