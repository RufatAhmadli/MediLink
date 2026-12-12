package az.healthtrail.identity.organization;

/** What a clinic or lab can do on HealthTrail. Each subscription plan unlocks a set of these. */
public enum PlanFeature {
    /** Receive verified lab results for your patients. */
    RESULT_DELIVERY,
    /** Doctors log in and open patient records (with the patient's consent). */
    DOCTOR_PORTAL,
    /** See the patient's full history from every connected clinic and lab, not only your own results. */
    FULL_HISTORY,
    /** Order lab tests electronically; the result returns to the ordering doctor. */
    E_REFERRALS,
    /** Usage and outcome analytics for the facility. */
    ANALYTICS,
    /** Connect the facility's own lab or hospital system (LIS/HIS) through the API. */
    LIS_HIS_API,
    /** Manage several branches under one account. */
    MULTI_BRANCH
}
