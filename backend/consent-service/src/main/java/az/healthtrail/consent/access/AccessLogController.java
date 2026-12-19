package az.healthtrail.consent.access;

import az.healthtrail.shared.security.CurrentUser;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The patient sees every time a doctor read their record, newest first. */
@RestController
@RequestMapping("/api/access-log")
@RequiredArgsConstructor
public class AccessLogController {

    private final AccessService access;

    @GetMapping
    @PreAuthorize("hasRole('PATIENT')")
    public List<AccessEventDto> mine(CurrentUser user) {
        return access.log(user.personId());
    }
}
