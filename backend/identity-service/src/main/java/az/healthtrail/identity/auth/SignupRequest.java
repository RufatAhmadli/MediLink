package az.healthtrail.identity.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** A patient creating their own account. Doctors and lab staff are added by their clinic or lab instead. */
public record SignupRequest(
        @NotBlank @Size(max = 200) String name,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 8, max = 72, message = "must be 8 to 72 characters") String password,
        @NotBlank @Pattern(regexp = "\\+?[0-9 ]{7,20}", message = "must be a phone number") String phone,
        @NotNull @Past LocalDate birthDate,
        @NotBlank @Pattern(regexp = "male|female", message = "must be 'male' or 'female'") String sex,
        @NotBlank @Size(max = 80) String area) {
}
