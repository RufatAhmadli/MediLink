package az.healthtrail.lab.result;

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

/** Lab staff publish signed results and see their lab's list. Anyone logged in can check a signature. */
@RestController
@RequestMapping("/api/lab/results")
@RequiredArgsConstructor
public class LabResultController {

    private final LabResultService results;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('LAB_STAFF')")
    public LabReportDto publish(@Valid @RequestBody PublishResultRequest request, CurrentUser user) {
        return results.publish(request, user);
    }

    @GetMapping
    @PreAuthorize("hasRole('LAB_STAFF')")
    public List<LabReportDto> list(CurrentUser user) {
        return results.listForLab(user.organizationId());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('LAB_STAFF')")
    public LabReportDto get(@PathVariable String id, CurrentUser user) {
        return results.get(id, user.organizationId());
    }

    @GetMapping("/{id}/verify")
    public VerificationDto verify(@PathVariable String id) {
        return results.verify(id);
    }
}
