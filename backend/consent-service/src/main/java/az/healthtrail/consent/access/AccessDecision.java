package az.healthtrail.consent.access;

import az.healthtrail.consent.consent.ConsentScope;
import org.jspecify.annotations.Nullable;

/** {@code scope} says what may be shown when allowed: everything, or lab results only. */
public record AccessDecision(boolean allowed, @Nullable ConsentScope scope, @Nullable String consentId) {

    static AccessDecision denied() {
        return new AccessDecision(false, null, null);
    }
}
