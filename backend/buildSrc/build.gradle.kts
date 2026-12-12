plugins {
    `kotlin-dsl`
}

repositories {
    gradlePluginPortal()
    mavenCentral()
}

dependencies {
    // Keep in step with the Spring Boot version used by every service.
    implementation("org.springframework.boot:spring-boot-gradle-plugin:4.1.3")
    implementation("io.spring.gradle:dependency-management-plugin:1.1.7")
}
