package az.healthtrail.records.summary;

import az.healthtrail.shared.security.CurrentUser;
import java.time.Clock;
import java.util.ArrayList;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class VisitSummaryService {

    private final VisitSummaryRepository summaries;
    private final VisitSummaryMapper mapper;
    private final Clock clock;

    @Transactional
    public VisitSummaryDto write(String patientId, WriteSummaryRequest request, CurrentUser doctor) {
        VisitSummary summary = summaries.save(VisitSummary.builder()
                .patientId(patientId)
                .authorId(doctor.personId()).authorName(doctor.name()).organizationId(doctor.organizationId())
                .writtenAt(clock.instant())
                .reason(request.reason().strip())
                .findings(request.findings().strip())
                .diagnoses(new ArrayList<>(request.diagnoses()))
                .treatment(blankToNull(request.treatment()))
                .recommendations(blankToNull(request.recommendations()))
                .followUp(blankToNull(request.followUp()))
                .build());
        return mapper.toDto(summary);
    }

    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }
}
