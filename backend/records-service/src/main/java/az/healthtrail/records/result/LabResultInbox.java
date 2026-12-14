package az.healthtrail.records.result;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Stores lab results arriving from lab-service. A result that is already stored is ignored, so resends are safe. */
@Slf4j
@Service
@RequiredArgsConstructor
public class LabResultInbox {

    private final LabResultRepository results;
    private final LabResultMapper mapper;

    /** Returns true if the result is new. */
    @Transactional
    public boolean receive(LabResultMessage message, String eventId) {
        if (results.existsById(message.reportId())) {
            log.info("Lab result {} already stored (event {}): ignored", message.reportId(), eventId);
            return false;
        }
        results.save(mapper.toEntity(message, eventId));
        return true;
    }
}
