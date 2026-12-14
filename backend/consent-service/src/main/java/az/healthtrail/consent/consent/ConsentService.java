package az.healthtrail.consent.consent;

import az.healthtrail.consent.doctor.Doctor;
import az.healthtrail.consent.doctor.DirectoryClient;
import az.healthtrail.shared.security.CurrentUser;
import az.healthtrail.shared.web.NotFoundException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Patients share their record with doctors and take it back. */
@Service
@RequiredArgsConstructor
public class ConsentService {

    private final ConsentRepository consents;
    private final DirectoryClient directory;
    private final ConsentMapper mapper;
    private final Clock clock;

    /** Sharing again with the same doctor replaces what was shared before, so there is one answer per doctor. */
    @Transactional
    public ConsentDto share(ShareRequest request, CurrentUser patient) {
        Doctor doctor = directory.doctor(request.doctorId());
        Instant now = clock.instant();
        consents.findByDoctorIdAndPatientIdAndRevokedAtIsNull(doctor.id(), patient.personId())
                .forEach(old -> old.revoke(now));
        Consent consent = consents.save(Consent.builder()
                .patientId(patient.personId()).patientName(patient.name())
                .doctorId(doctor.id()).doctorName(doctor.name()).doctorOrganizationId(doctor.organizationId())
                .scope(request.scope())
                .startsAt(now)
                .endsAt(request.days() == null ? null : now.plus(Duration.ofDays(request.days())))
                .build());
        return mapper.toDto(consent, now);
    }

    @Transactional(readOnly = true)
    public List<ConsentDto> mine(String patientId) {
        Instant now = clock.instant();
        return consents.findByPatientIdOrderByStartsAtDesc(patientId).stream().map(c -> mapper.toDto(c, now)).toList();
    }

    @Transactional
    public ConsentDto revoke(String consentId, String patientId) {
        Consent consent = consents.findByIdAndPatientId(consentId, patientId)
                .orElseThrow(() -> new NotFoundException("Consent", consentId));
        Instant now = clock.instant();
        consent.revoke(now);
        return mapper.toDto(consent, now);
    }

    /** The doctor's patients: everyone whose record they may read right now. */
    @Transactional(readOnly = true)
    public List<ConsentDto> sharedWith(String doctorId) {
        Instant now = clock.instant();
        return consents.findByDoctorIdAndRevokedAtIsNullOrderByStartsAtDesc(doctorId).stream()
                .filter(c -> c.isActiveAt(now)).map(c -> mapper.toDto(c, now)).toList();
    }
}
