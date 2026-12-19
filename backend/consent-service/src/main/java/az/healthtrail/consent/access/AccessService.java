package az.healthtrail.consent.access;

import az.healthtrail.consent.consent.Consent;
import az.healthtrail.consent.consent.ConsentRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Decides doctors' reads from the patient's consents, and keeps the patient's access log. */
@Service
@RequiredArgsConstructor
public class AccessService {

    private final ConsentRepository consents;
    private final AccessEventRepository events;
    private final AccessEventMapper mapper;
    private final Clock clock;

    /** Allowed only under an active consent; an allowed read is logged in the same step, so none goes unrecorded. */
    @Transactional
    public AccessDecision check(AccessCheckRequest request) {
        Instant now = clock.instant();
        Consent consent = consents.findByDoctorIdAndPatientIdAndRevokedAtIsNull(request.doctorId(), request.patientId())
                .stream().filter(c -> c.isActiveAt(now))
                .max(Comparator.comparing(Consent::getStartsAt))
                .orElse(null);
        if (consent == null) {
            return AccessDecision.denied();
        }
        events.save(AccessEvent.builder()
                .patientId(request.patientId())
                .doctorId(request.doctorId()).doctorName(request.doctorName()).organizationId(request.organizationId())
                .action(request.action()).detail(request.detail())
                .consentId(consent.getId())
                .recordedAt(now)
                .build());
        return new AccessDecision(true, consent.getScope(), consent.getId());
    }

    @Transactional(readOnly = true)
    public List<AccessEventDto> log(String patientId) {
        return mapper.toDtos(events.findTop100ByPatientIdOrderByRecordedAtDesc(patientId));
    }
}
