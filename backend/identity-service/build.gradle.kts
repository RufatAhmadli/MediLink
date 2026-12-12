// identity-service: login, user accounts, patients, doctors, clinics and labs, subscription plans.
plugins {
    id("healthtrail.service-conventions")
}

dependencies {
    // Issues and checks JWTs (Nimbus), and hashes passwords with BCrypt.
    implementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")
    testImplementation("org.springframework.boot:spring-boot-starter-security-test")
}
