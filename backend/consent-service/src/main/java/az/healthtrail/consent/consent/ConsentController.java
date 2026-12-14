package az.healthtrail.consent.consent;

import az.healthtrail.shared.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Patients decide which doctors may read their record; doctors see who shared with them. */
@RestController
@RequestMapping("/api/consents")
@RequiredArgsConstructor
public class ConsentController {

    private final ConsentService consents;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('PATIENT')")
    public ConsentDto share(@Valid @RequestBody ShareRequest request, CurrentUser user) {
        return consents.share(request, user);
    }

    @GetMapping
    @PreAuthorize("hasRole('PATIENT')")
    public List<ConsentDto> mine(CurrentUser user) {
        return consents.mine(user.personId());
    }

    /** Takes effect at once: the doctor's next read is refused. */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('PATIENT')")
    public ConsentDto revoke(@PathVariable String id, CurrentUser user) {
        return consents.revoke(id, user.personId());
    }

    @GetMapping("/shared-with-me")
    @PreAuthorize("hasRole('DOCTOR')")
    public List<ConsentDto> sharedWithMe(CurrentUser user) {
        return consents.sharedWith(user.personId());
    }
}
