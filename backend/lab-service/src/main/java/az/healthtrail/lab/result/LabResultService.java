package az.healthtrail.lab.result;

import az.healthtrail.lab.catalog.CatalogTest;
import az.healthtrail.lab.catalog.CatalogTestRepository;
import az.healthtrail.lab.catalog.TestDefinition;
import az.healthtrail.lab.outbox.Outbox;
import az.healthtrail.lab.patient.IdentityClient;
import az.healthtrail.lab.patient.PatientSummary;
import az.healthtrail.lab.signing.ResultSigner;
import az.healthtrail.shared.domain.Ids;
import az.healthtrail.shared.security.CurrentUser;
import az.healthtrail.shared.web.BadRequestException;
import az.healthtrail.shared.web.NotFoundException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Publishing lab results: check the values against the catalog, mark them low/normal/high, sign, save, and queue a
 * message for records-service in the same transaction.
 */
@Service
@RequiredArgsConstructor
public class LabResultService {

    private final CatalogTestRepository catalog;
    private final LabReportRepository reports;
    private final IdentityClient identity;
    private final ResultSigner signer;
    private final LabReportMapper mapper;
    private final Outbox outbox;
    private final Clock clock;

    @Transactional
    public LabReportDto publish(PublishResultRequest request, CurrentUser staff) {
        List<String> testIds = request.testIds().stream().distinct().toList();
        List<TestDefinition> analytes = analytesOf(testIds);
        checkValuesMatch(analytes, request.values());
        PatientSummary patient = identity.byId(request.patientId());

        List<Observation> observations = analytes.stream().<Observation>map(def -> {
            BigDecimal value = def.round(request.values().get(def.getLoinc()));
            return Observation.builder()
                    .loinc(def.getLoinc()).name(def.getName()).unit(def.getUnit()).value(value)
                    .refLow(def.getRefLow()).refHigh(def.getRefHigh()).interpretation(def.interpret(value))
                    .build();
        }).toList();

        LabReport report = LabReport.builder()
                .id(Ids.newId("rep"))
                .patientId(patient.id()).patientName(patient.name()).patientNumber(patient.identifier())
                .labId(staff.organizationId()).performerId(staff.personId()).performerName(staff.name())
                .testIds(new ArrayList<>(testIds))
                .issuedAt(clock.instant().truncatedTo(ChronoUnit.MILLIS))   // what PostgreSQL keeps, so it verifies later
                .observations(new ArrayList<>(observations))
                .signingKeyId(signer.keyId())
                .build();
        report.attachSignature(signer.sign(report));
        reports.save(report);
        outbox.add(LabResultMessage.TYPE, report.getId(), mapper.toMessage(report));   // same transaction
        return mapper.toDto(report);
    }

    @Transactional(readOnly = true)
    public List<LabReportDto> listForLab(String labId) {
        return mapper.toDtos(reports.findTop50ByLabIdOrderByIssuedAtDesc(labId));
    }

    /** Lab staff see only their own lab's results; others' look like they don't exist. */
    @Transactional(readOnly = true)
    public LabReportDto get(String id, String labId) {
        return reports.findWithObservationsById(id).filter(r -> r.getLabId().equals(labId)).map(mapper::toDto)
                .orElseThrow(() -> new NotFoundException("Lab report", id));
    }

    @Transactional(readOnly = true)
    public VerificationDto verify(String id) {
        LabReport report = reports.findWithObservationsById(id).orElseThrow(() -> new NotFoundException("Lab report", id));
        return mapper.toVerification(report, signer.verify(report));
    }

    /** The analytes of the chosen tests, in catalog order, each once (a CBC and a hemoglobin test share one). */
    private List<TestDefinition> analytesOf(List<String> testIds) {
        Map<String, CatalogTest> found = catalog.findAllByIdIn(testIds).stream()
                .collect(Collectors.toMap(CatalogTest::getId, Function.identity()));
        List<String> unknown = testIds.stream().filter(id -> !found.containsKey(id)).toList();
        if (!unknown.isEmpty()) {
            throw new BadRequestException("Unknown test: " + String.join(", ", unknown));
        }
        Map<String, TestDefinition> analytes = new LinkedHashMap<>();
        testIds.forEach(id -> found.get(id).getComponents().forEach(def -> analytes.putIfAbsent(def.getLoinc(), def)));
        return List.copyOf(analytes.values());
    }

    private static void checkValuesMatch(List<TestDefinition> analytes, Map<String, BigDecimal> values) {
        List<String> missing = analytes.stream().filter(def -> !values.containsKey(def.getLoinc()))
                .map(def -> def.getShortName() + " (" + def.getLoinc() + ")").toList();
        if (!missing.isEmpty()) {
            throw new BadRequestException("Missing value for " + String.join(", ", missing));
        }
        Set<String> extra = new HashSet<>(values.keySet());
        analytes.forEach(def -> extra.remove(def.getLoinc()));
        if (!extra.isEmpty()) {
            throw new BadRequestException("Not part of the chosen tests: " + String.join(", ", extra.stream().sorted().toList()));
        }
    }
}
