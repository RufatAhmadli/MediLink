package az.healthtrail.identity.directory;

import az.healthtrail.identity.organization.Organization;
import az.healthtrail.identity.organization.OrganizationRepository;
import az.healthtrail.identity.organization.OrganizationType;
import az.healthtrail.identity.organization.SubscriptionRepository;
import az.healthtrail.identity.practitioner.Practitioner;
import az.healthtrail.identity.practitioner.PractitionerRepository;
import az.healthtrail.shared.web.NotFoundException;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read-only directory of clinics, labs and doctors, shown to anyone (also before login). */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DirectoryService {

    private static final Sort BY_NAME = Sort.by("name");

    private final OrganizationRepository organizations;
    private final SubscriptionRepository subscriptions;
    private final PractitionerRepository practitioners;
    private final DirectoryMapper mapper;

    public List<OrganizationDto> listOrganizations(@Nullable OrganizationType type) {
        List<Organization> found = type == null
                ? organizations.findAll(BY_NAME)
                : organizations.findByTypeOrderByName(type);
        Set<String> partnerIds = subscriptions.findLiveOrganizationIds();   // one query for the whole list
        return found.stream()
                .map(org -> mapper.toDto(org, partnerIds.contains(org.getId())))
                .toList();
    }

    public OrganizationDto getOrganization(String id) {
        Organization org = organizations.findById(id)
                .orElseThrow(() -> new NotFoundException("Organization", id));
        return mapper.toDto(org, subscriptions.findLiveByOrganizationId(id).isPresent());
    }

    public List<PractitionerDto> listPractitioners(@Nullable String organizationId) {
        List<Practitioner> found = organizationId == null
                ? practitioners.findAll(BY_NAME)
                : practitioners.findByOrganizationIdOrderByName(organizationId);
        return found.stream().map(mapper::toDto).toList();
    }

    public PractitionerDto getPractitioner(String id) {
        return practitioners.findById(id)
                .map(mapper::toDto)
                .orElseThrow(() -> new NotFoundException("Practitioner", id));
    }
}
