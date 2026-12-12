package az.healthtrail.identity.organization;

public enum SubscriptionStatus {
    /** Free pilot period before the first payment. */
    TRIAL,
    ACTIVE,
    /** Payment failed; features stay on during a grace period. */
    PAST_DUE,
    CANCELLED;

    /** A live subscription keeps the facility connected to HealthTrail. */
    public boolean isLive() {
        return this != CANCELLED;
    }
}
