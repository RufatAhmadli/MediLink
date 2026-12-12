// Every business microservice: Spring MVC, its own PostgreSQL database (JPA + Liquibase), health checks.
plugins {
    id("healthtrail.java-conventions")
    id("org.springframework.boot")
}

dependencies {
    implementation(project(":shared-lib"))
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-liquibase")
    // Checks the access token of every request (see shared-lib ServiceSecurityAutoConfiguration).
    implementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")
    // OpenAPI description at /v3/api-docs; the gateway shows all services in one Swagger UI.
    implementation("org.springdoc:springdoc-openapi-starter-webmvc-api:${Versions.SPRINGDOC}")
    runtimeOnly("org.postgresql:postgresql")

    testImplementation(testFixtures(project(":shared-lib")))
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("org.springframework.boot:spring-boot-starter-data-jpa-test")
    testImplementation("org.springframework.boot:spring-boot-starter-security-test")
}

// One predictable file name, so a single Dockerfile can package any service.
tasks.named<org.springframework.boot.gradle.tasks.bundling.BootJar>("bootJar") {
    archiveFileName = "app.jar"
}
tasks.named<Jar>("jar") {
    enabled = false
}
