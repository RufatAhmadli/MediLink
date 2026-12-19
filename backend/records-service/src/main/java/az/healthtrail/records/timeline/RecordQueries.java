package az.healthtrail.records.timeline;

import az.healthtrail.records.result.LabResultRepository;
import az.healthtrail.records.summary.VisitSummaryMapper;
import az.healthtrail.records.summary.VisitSummaryRepository;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reads a patient's record: the timeline and the trend of one analyte across all labs. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RecordQueries {

    private final LabResultRepository results;
    private final VisitSummaryRepository summaries;
    private final TimelineMapper mapper;
    private final VisitSummaryMapper summaryMapper;

    /** Lab results and visit summaries, newest first. */
    public List<TimelineItemDto> timeline(String patientId) {
        Stream<TimelineItemDto> labResults = results.findByPatientIdOrderByIssuedAtDesc(patientId).stream()
                .map(mapper::toDto).map(TimelineItemDto::of);
        Stream<TimelineItemDto> visits = summaries.findByPatientIdOrderByWrittenAtDesc(patientId).stream()
                .map(summaryMapper::toDto).map(TimelineItemDto::of);
        return Stream.concat(labResults, visits)
                .sorted(Comparator.comparing(TimelineItemDto::date).reversed())
                .toList();
    }

    /** Oldest first, ready to draw. */
    public List<TrendPointDto> trend(String patientId, String loinc) {
        return results.trend(patientId, loinc);
    }
}
