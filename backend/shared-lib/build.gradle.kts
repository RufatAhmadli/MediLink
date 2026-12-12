// Code shared by the services. Plain library: no Spring Boot application of its own.
plugins {
    id("healthtrail.java-conventions")
    `java-library`
    `java-test-fixtures`
}

dependencies {
    compileOnly("jakarta.persistence:jakarta.persistence-api")
    compileOnly("org.springframework.data:spring-data-commons")
    compileOnly("org.hibernate.orm:hibernate-core")
    compileOnly("org.springframework:spring-web")
    compileOnly("org.springframework.boot:spring-boot-autoconfigure")
    compileOnly("org.springdoc:springdoc-openapi-starter-webmvc-api:${Versions.SPRINGDOC}")

    // Test helpers every service reuses (a throwaway PostgreSQL in Docker).
    testFixturesApi("org.springframework.boot:spring-boot-testcontainers")
    testFixturesApi("org.testcontainers:testcontainers-postgresql")
    testFixturesImplementation("org.springframework.boot:spring-boot-test")
}
