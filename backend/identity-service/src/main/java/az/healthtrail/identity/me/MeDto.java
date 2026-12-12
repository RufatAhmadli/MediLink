package az.healthtrail.identity.me;

import az.healthtrail.identity.auth.UserDto;

/** The signed-in user. {@code patient} holds the full profile for patients and is null for everyone else. */
public record MeDto(UserDto user, PatientProfileDto patient) {
}
