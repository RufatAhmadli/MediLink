package az.healthtrail.records.result;

import az.healthtrail.records.timeline.TrendPointDto;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface LabResultRepository extends JpaRepository<LabResult, String> {

    @EntityGraph(attributePaths = "observations")
    List<LabResult> findByPatientIdOrderByIssuedAtDesc(String patientId);

    @Query("""
            select new az.healthtrail.records.timeline.TrendPointDto(
                r.issuedAt, o.value, o.unit, o.refLow, o.refHigh, o.interpretation, r.labId, r.id)
            from LabResult r join r.observations o
            where r.patientId = :patientId and o.loinc = :loinc
            order by r.issuedAt""")
    List<TrendPointDto> trend(String patientId, String loinc);
}
