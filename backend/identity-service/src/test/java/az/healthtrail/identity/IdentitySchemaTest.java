package az.healthtrail.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import az.healthtrail.identity.account.RefreshToken;
import az.healthtrail.identity.account.RefreshTokenRepository;
import az.healthtrail.identity.account.Role;
import az.healthtrail.identity.account.UserAccount;
import az.healthtrail.identity.account.UserAccountRepository;
import az.healthtrail.identity.common.Sex;
import az.healthtrail.identity.labstaff.LabStaff;
import az.healthtrail.identity.labstaff.LabStaffRepository;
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
import org.springframework.transaction.annotation.Transactional;

/**
 * Runs the real Liquibase changelog on a real PostgreSQL and checks the entities and constraints against it.
 * The demo data is left out (context "test"), so the tests start from empty tables.
 */
@SpringBootTest(properties = "spring.liquibase.contexts=test")
@Import(PostgresTestcontainer.class)
@Transactional
class IdentitySchemaTest {

    private static final String HASH = "$2a$10$abcdefghijklmnopqrstuuabcdefghijklmnopqrstuvwxyzABCDE";
    private static final Instant NOW = Instant.parse("2026-12-13T09:00:00Z");

    @Autowired OrganizationRepository organizations;
    @Autowired SubscriptionRepository subscriptions;
    @Autowired PractitionerRepository practitioners;
    @Autowired PatientRepository patients;
    @Autowired LabStaffRepository labStaff;
    @Autowired UserAccountRepository accounts;
    @Autowired RefreshTokenRepository refreshTokens;
    @Autowired EntityManager em;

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

    private UserAccount account(String email, Role role) {
        return accounts.save(UserAccount.builder().email(email).passwordHash(HASH).role(role).build());
    }

    private Practitioner.PractitionerBuilder<?, ?> hasanova(Organization clinic) {
        return Practitioner.builder()
                .id("pr-hasanova").organization(clinic)
                .name("Dr. Leyla Hasanova").sex(Sex.FEMALE).specialty("Cardiologist")
                .languages(List.of("Azerbaijani", "Russian", "English"))
                .bio("Hypertension.").yearsExperience(14);
    }

    private Patient.PatientBuilder<?, ?> elshad(UserAccount account) {
        return Patient.builder()
                .id("pt-elshad").name("Elshad Mammadov").birthDate(LocalDate.of(1968, 3, 14)).sex(Sex.MALE)
                .phone("+994 50 412 37 81").email("Elshad@HealthTrail.demo")
                .identifier("MDL-1043-7720").area("Narimanov").userAccount(account);
    }

    private void flushAndClear() {
        em.flush();
        em.clear();
    }

    @Test
    void doctorProfilePointsToItsLogin() {
        UserAccount login = account(" Leyla.Hasanova@HealthTrail.demo ", Role.DOCTOR);
        practitioners.save(hasanova(clinic()).userAccount(login).build());
        flushAndClear();

        UserAccount loaded = accounts.findByEmail("leyla.hasanova@healthtrail.demo").orElseThrow();
        Practitioner doctor = practitioners.findByUserAccountId(loaded.getId()).orElseThrow();
        assertThat(doctor.getId()).isEqualTo("pr-hasanova");
        assertThat(doctor.getOrganization().getId()).isEqualTo("org-bcc");
        assertThat(doctor.getLanguages()).containsExactly("Azerbaijani", "Russian", "English");
    }

    @Test
    void aDoctorCanBeListedWithoutALogin() {
        practitioners.save(hasanova(clinic()).build());
        flushAndClear();

        assertThat(practitioners.findById("pr-hasanova").orElseThrow().getUserAccount()).isNull();
    }

    @Test
    void patientAndLabStaffResolveFromTheirLogin() {
        UserAccount patientLogin = account("elshad@healthtrail.demo", Role.PATIENT);
        patients.save(elshad(patientLogin).build());
        UserAccount staffLogin = account("staff@nurlab.demo", Role.LAB_STAFF);
        labStaff.save(LabStaff.builder().name("Günel Hüseynli").lab(lab()).userAccount(staffLogin).build());
        flushAndClear();

        Patient patient = patients.findByUserAccountId(patientLogin.getId()).orElseThrow();
        assertThat(patient.getId()).isEqualTo("pt-elshad");
        assertThat(patient.getEmail()).isEqualTo("elshad@healthtrail.demo");
        LabStaff staff = labStaff.findByUserAccountId(staffLogin.getId()).orElseThrow();
        assertThat(staff.getLab().getId()).isEqualTo("lab-nur");
        assertThat(staff.getId()).matches("ls-[a-z2-9]{10}");
    }

    @Test
    void aLoginWithTheWrongRoleIsRejected() {
        UserAccount doctorLogin = account("leyla.hasanova@healthtrail.demo", Role.DOCTOR);
        patients.save(elshad(doctorLogin).build());

        assertThatThrownBy(em::flush)
                .isInstanceOf(ConstraintViolationException.class)
                .hasMessageContaining("a patient needs a PATIENT account");
    }

    @Test
    void oneLoginBelongsToOnePersonOnly() {
        UserAccount login = account("leyla.hasanova@healthtrail.demo", Role.DOCTOR);
        Organization bcc = clinic();
        practitioners.save(hasanova(bcc).userAccount(login).build());
        practitioners.save(hasanova(bcc).id("pr-copy").userAccount(login).build());

        assertThatThrownBy(em::flush)
                .isInstanceOf(PersistenceException.class)
                .rootCause().hasMessageContaining("practitioners_user_account_key");
    }

    @Test
    void validationRejectsADoctorAtALab() {
        practitioners.save(hasanova(lab()).build());

        assertThatThrownBy(em::flush)
                .isInstanceOf(ConstraintViolationException.class)
                .hasMessageContaining("a doctor must belong to a clinic");
    }

    @Test
    void validationRejectsABadPatientNumber() {
        patients.save(elshad(account("aysel@healthtrail.demo", Role.PATIENT)).identifier("12345").build());

        assertThatThrownBy(em::flush).isInstanceOf(ConstraintViolationException.class);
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
        UserAccount login = account("elshad@healthtrail.demo", Role.PATIENT);
        RefreshToken first = refreshTokens.save(RefreshToken.issue(login, "a".repeat(64), NOW.plus(14, ChronoUnit.DAYS)));
        RefreshToken second = refreshTokens.save(first.rotate("b".repeat(64), NOW.plus(14, ChronoUnit.DAYS)));
        em.flush();

        int revoked = refreshTokens.revokeFamily(first.getFamilyId(), NOW);
        em.clear();

        assertThat(revoked).isEqualTo(2);
        assertThat(refreshTokens.findByTokenHash("b".repeat(64)).orElseThrow().isUsable(NOW)).isFalse();
        assertThat(second.getFamilyId()).isEqualTo(first.getFamilyId());
    }
}
