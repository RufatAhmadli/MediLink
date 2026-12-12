package az.healthtrail.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import az.healthtrail.identity.account.RefreshToken;
import az.healthtrail.identity.account.RefreshTokenRepository;
import az.healthtrail.identity.account.Role;
import az.healthtrail.identity.account.UserAccount;
import az.healthtrail.identity.account.UserAccountRepository;
import az.healthtrail.identity.common.Sex;
import az.healthtrail.identity.organization.Organization;
import az.healthtrail.identity.organization.OrganizationRepository;
import az.healthtrail.identity.organization.OrganizationType;
import az.healthtrail.identity.organization.Plan;
import az.healthtrail.identity.organization.PlanFeature;
import az.healthtrail.identity.organization.Subscription;
import az.healthtrail.identity.organization.SubscriptionRepository;
import az.healthtrail.identity.patient.Patient;
import az.healthtrail.identity.patient.PatientRepository;
import az.healthtrail.identity.practitioner.Practitioner;
import az.healthtrail.identity.practitioner.PractitionerRepository;
import az.healthtrail.shared.test.PostgresTestcontainer;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import jakarta.validation.ConstraintViolationException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/** Runs the real Liquibase changelog on a real PostgreSQL and checks the entities and constraints against it. */
@SpringBootTest
@Import(PostgresTestcontainer.class)
@Transactional
class IdentitySchemaTest {

    private static final String HASH = "$2a$10$abcdefghijklmnopqrstuuabcdefghijklmnopqrstuvwxyzABCDE";
    private static final Instant NOW = Instant.parse("2026-12-13T09:00:00Z");

    @Autowired OrganizationRepository organizations;
    @Autowired SubscriptionRepository subscriptions;
    @Autowired PractitionerRepository practitioners;
    @Autowired PatientRepository patients;
    @Autowired UserAccountRepository accounts;
    @Autowired RefreshTokenRepository refreshTokens;
    @Autowired EntityManager em;
    @Autowired JdbcTemplate jdbc;

    private Organization clinic() {
        return organizations.save(Organization.builder()
                .id("org-bcc").type(OrganizationType.CLINIC)
                .name("Baku Cardio Clinic").shortName("Baku Cardio").area("Nasimi")
                .address("41 Samad Vurgun St, Nasimi").phone("+994 12 555 01 10")
                .build());
    }

    private Organization lab() {
        return organizations.save(Organization.builder()
                .id("lab-nur").type(OrganizationType.LAB)
                .name("Nur Lab").shortName("Nur").area("Yasamal")
                .address("5 Hasan Bey Zardabi Ave").phone("+994 12 555 05 50")
                .build());
    }

    private Practitioner doctor(Organization clinic) {
        return practitioners.save(Practitioner.builder()
                .id("pr-hasanova").organization(clinic)
                .name("Dr. Leyla Hasanova").sex(Sex.FEMALE).specialty("Cardiologist")
                .languages(List.of("Azerbaijani", "Russian", "English"))
                .bio("Hypertension.").yearsExperience(14)
                .build());
    }

    private Patient patient() {
        return patients.save(Patient.builder()
                .id("pt-elshad").name("Elshad Mammadov").birthDate(LocalDate.of(1968, 3, 14)).sex(Sex.MALE)
                .phone("+994 50 412 37 81").email("Elshad@HealthTrail.demo")
                .identifier("MDL-1043-7720").area("Narimanov")
                .build());
    }

    private void flushAndClear() {
        em.flush();
        em.clear();
    }

    @Test
    void doctorAccountLinksToPractitionerAndClinic() {
        Practitioner hasanova = doctor(clinic());
        accounts.save(UserAccount.forDoctor("u-hasanova", " Leyla.Hasanova@HealthTrail.demo ", HASH, hasanova));
        flushAndClear();

        UserAccount loaded = accounts.findByEmail(UserAccount.normalizeEmail("leyla.hasanova@healthtrail.demo")).orElseThrow();
        assertThat(loaded.getRole()).isEqualTo(Role.DOCTOR);
        assertThat(loaded.subjectId()).isEqualTo("pr-hasanova");
        assertThat(loaded.getOrganization().getId()).isEqualTo("org-bcc");
        assertThat(loaded.getCreatedAt()).isNotNull();
        assertThat(practitioners.findById("pr-hasanova").orElseThrow().getLanguages())
                .containsExactly("Azerbaijani", "Russian", "English");
    }

    @Test
    void patientAndLabAccountsResolveTheirSubject() {
        Patient elshad = patient();
        Organization nur = lab();
        accounts.save(UserAccount.forPatient("u-elshad", "elshad@healthtrail.demo", HASH, elshad));
        accounts.save(UserAccount.forLabStaff("u-nur", "staff@nurlab.demo", HASH, nur));
        flushAndClear();

        assertThat(accounts.findById("u-elshad").orElseThrow().subjectId()).isEqualTo("pt-elshad");
        assertThat(accounts.findById("u-nur").orElseThrow().subjectId()).isEqualTo("lab-nur");
        assertThat(patients.findByPhone("+994 50 412 37 81").orElseThrow().getEmail())
                .isEqualTo("elshad@healthtrail.demo");
    }

    @Test
    void databaseRejectsAnAccountLinkedToTheWrongThings() {
        Organization nur = lab();
        Patient elshad = patient();
        flushAndClear();

        // A patient account that also claims a lab: the CHECK constraint must refuse it.
        assertThatThrownBy(() -> jdbc.update("""
                insert into user_accounts (id, email, password_hash, role, display_name, patient_id,
                                           organization_id, created_at, updated_at)
                values ('u-bad', 'bad@healthtrail.demo', ?, 'PATIENT', 'Bad', ?, ?, now(), now())
                """, HASH, elshad.getId(), nur.getId()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void validationRejectsADoctorAtALab() {
        Organization nur = lab();
        practitioners.save(Practitioner.builder()
                .organization(nur).name("Dr. Wrong Place").sex(Sex.MALE).specialty("Cardiologist")
                .yearsExperience(3).build());

        assertThatThrownBy(em::flush)
                .isInstanceOf(ConstraintViolationException.class)
                .hasMessageContaining("a doctor must belong to a clinic");
    }

    @Test
    void validationRejectsABadPatientNumber() {
        patients.save(Patient.builder()
                .name("Aysel Karimova").birthDate(LocalDate.of(1997, 5, 2)).sex(Sex.FEMALE)
                .phone("+994 55 100 20 30").identifier("12345").area("Sabail").build());

        assertThatThrownBy(em::flush).isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    void generatedIdsUseTheEntityPrefix() {
        Patient saved = patients.save(Patient.builder()
                .name("Aysel Karimova").birthDate(LocalDate.of(1997, 5, 2)).sex(Sex.FEMALE)
                .phone("+994 55 100 20 30").identifier("MDL-2001-3002").area("Sabail").build());
        em.flush();

        assertThat(saved.getId()).matches("pt-[a-z2-9]{10}");
    }

    @Test
    void anOrganizationHasAtMostOneLiveSubscription() {
        Organization bcc = clinic();
        subscriptions.save(Subscription.active(bcc, Plan.PRO, NOW, NOW.plus(30, ChronoUnit.DAYS)));
        em.flush();

        subscriptions.save(Subscription.trial(bcc, Plan.STARTER, NOW, NOW.plus(90, ChronoUnit.DAYS)));
        assertThatThrownBy(em::flush)
                .isInstanceOf(PersistenceException.class)
                .rootCause().hasMessageContaining("subscriptions_one_live_per_org");
    }

    @Test
    void cancelledSubscriptionsStayAsHistoryAndUnlockNothing() {
        Organization bcc = clinic();
        Subscription first = subscriptions.save(Subscription.trial(bcc, Plan.STARTER, NOW, NOW.plus(90, ChronoUnit.DAYS)));
        em.flush();
        first.cancel(NOW.plus(10, ChronoUnit.DAYS));
        em.flush();
        subscriptions.save(Subscription.active(bcc, Plan.PRO, NOW.plus(10, ChronoUnit.DAYS), NOW.plus(40, ChronoUnit.DAYS)));
        flushAndClear();

        Subscription live = subscriptions.findLiveByOrganizationId("org-bcc").orElseThrow();
        assertThat(live.getPlan()).isEqualTo(Plan.PRO);
        assertThat(live.allows(PlanFeature.E_REFERRALS)).isTrue();
        assertThat(subscriptions.findByOrganizationIdOrderByStartedAtDesc("org-bcc")).hasSize(2);
        assertThat(subscriptions.findById(first.getId()).orElseThrow().allows(PlanFeature.RESULT_DELIVERY)).isFalse();
    }

    @Test
    void reusingARefreshTokenFamilyCanRevokeAllOfIt() {
        Patient elshad = patient();
        UserAccount account = accounts.save(UserAccount.forPatient("u-elshad", "elshad@healthtrail.demo", HASH, elshad));
        RefreshToken first = refreshTokens.save(RefreshToken.issue(account, "a".repeat(64), NOW.plus(14, ChronoUnit.DAYS)));
        RefreshToken second = refreshTokens.save(first.rotate("b".repeat(64), NOW.plus(14, ChronoUnit.DAYS)));
        em.flush();

        int revoked = refreshTokens.revokeFamily(first.getFamilyId(), NOW);
        em.clear();

        assertThat(revoked).isEqualTo(2);
        assertThat(refreshTokens.findByTokenHash("b".repeat(64)).orElseThrow().isUsable(NOW)).isFalse();
        assertThat(second.getFamilyId()).isEqualTo(first.getFamilyId());
    }
}
