package az.healthtrail.identity.auth;

import jakarta.validation.constraints.NotBlank;

/** @param userId a demo account id from {@code GET /api/auth/demo-accounts}, e.g. "u-elshad" */
public record DemoLoginRequest(@NotBlank String userId) {
}
