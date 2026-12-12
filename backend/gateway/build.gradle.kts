// gateway: the single public entry point. Routes /api/** to the right microservice.
plugins {
    id("healthtrail.java-conventions")
    id("org.springframework.boot")
}

dependencyManagement {
    imports {
        // Spring Cloud release that matches Spring Boot 4.1.x
        mavenBom("org.springframework.cloud:spring-cloud-dependencies:2025.1.5")
    }
}

dependencies {
    implementation("org.springframework.cloud:spring-cloud-starter-gateway-server-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    // One Swagger UI for all services: http://localhost:8080/
    implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:${Versions.SPRINGDOC}")
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
}

tasks.named<org.springframework.boot.gradle.tasks.bundling.BootJar>("bootJar") {
    archiveFileName = "app.jar"
}
tasks.named<Jar>("jar") {
    enabled = false
}
