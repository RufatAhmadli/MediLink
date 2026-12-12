package az.healthtrail.identity.directory;

import az.healthtrail.identity.organization.OrganizationType;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Public directory: clinics, labs and doctors. No login needed. */
@RestController
@RequestMapping("/api/directory")
@RequiredArgsConstructor
public class DirectoryController {

    private final DirectoryService directory;

    @GetMapping("/organizations")
    public List<OrganizationDto> listOrganizations(
            @RequestParam(required = false) @Pattern(regexp = "clinic|lab", message = "must be 'clinic' or 'lab'") String type) {
        return directory.listOrganizations(type == null ? null : OrganizationType.valueOf(type.toUpperCase(Locale.ROOT)));
    }

    @GetMapping("/organizations/{id}")
    public OrganizationDto getOrganization(@PathVariable String id) {
        return directory.getOrganization(id);
    }

    @GetMapping("/practitioners")
    public List<PractitionerDto> listPractitioners(@RequestParam(required = false) String organizationId) {
        return directory.listPractitioners(organizationId);
    }

    @GetMapping("/practitioners/{id}")
    public PractitionerDto getPractitioner(@PathVariable String id) {
        return directory.getPractitioner(id);
    }
}
