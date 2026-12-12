package az.healthtrail.identity.auth;

/**
 * Returned by login, sign up, refresh and demo login.
 *
 * @param accessToken  short-lived JWT for {@code Authorization: Bearer …}
 * @param expiresIn    seconds until the access token expires
 * @param refreshToken long-lived token for {@code POST /api/auth/refresh}; replaced on every use
 */
public record TokenResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        String refreshToken,
        UserDto user) {
}
