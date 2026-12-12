package az.healthtrail.identity.auth;

import az.healthtrail.identity.account.Role;
import az.healthtrail.identity.account.UserAccount;
import az.healthtrail.identity.account.UserAccountRepository;
import az.healthtrail.identity.common.Sex;
import az.healthtrail.identity.patient.Patient;
import az.healthtrail.identity.patient.PatientRepository;
import az.healthtrail.shared.web.ConflictException;
import java.security.SecureRandom;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Creates a patient login and profile in one step, then logs the patient in. */
@Service
@RequiredArgsConstructor
public class SignupService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserAccountRepository accounts;
    private final PatientRepository patients;
    private final PasswordEncoder passwordEncoder;
    private final AuthService auth;

    @Transactional
    public TokenResponse signUp(SignupRequest request) {
        String email = UserAccount.normalizeEmail(request.email());
        String phone = request.phone().trim();
        if (accounts.existsByEmail(email)) {
            throw new ConflictException("This email is already registered");
        }
        if (patients.existsByPhone(phone)) {
            throw new ConflictException("This phone number is already registered");
        }
        UserAccount account = accounts.save(UserAccount.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(Role.PATIENT)
                .build());
        patients.save(Patient.builder()
                .name(request.name().trim())
                .birthDate(request.birthDate())
                .sex(Sex.valueOf(request.sex().toUpperCase(Locale.ROOT)))
                .phone(phone)
                .email(email)
                .identifier(newPatientNumber())
                .area(request.area().trim())
                .userAccount(account)
                .build());
        return auth.startSession(account);
    }

    /** A random, unused number like MDL-1043-7720. */
    private String newPatientNumber() {
        String number;
        do {
            number = "MDL-%04d-%04d".formatted(RANDOM.nextInt(10_000), RANDOM.nextInt(10_000));
        } while (patients.existsByIdentifier(number));
        return number;
    }
}
