// identity-service: login, user accounts, patients, doctors, clinics and labs, subscription plans.
// It issues the access tokens, so it has its own security setup (security/SecurityConfig) instead of the shared one.
plugins {
    id("healthtrail.service-conventions")
}
