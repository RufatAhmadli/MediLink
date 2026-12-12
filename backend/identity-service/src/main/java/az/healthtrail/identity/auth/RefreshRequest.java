package az.healthtrail.identity.auth;

import jakarta.validation.constraints.NotBlank;

/** Body of refresh and logout: the refresh token the client got at login. */
public record RefreshRequest(@NotBlank String refreshToken) {
}
