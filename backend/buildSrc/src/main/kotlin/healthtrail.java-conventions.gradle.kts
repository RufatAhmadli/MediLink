// Shared by every module: Java 21, Spring Boot's dependency versions, Lombok, MapStruct, JUnit 5.
import org.springframework.boot.gradle.plugin.SpringBootPlugin

plugins {
    java
    id("io.spring.dependency-management")
}

group = "az.healthtrail"
version = "0.1.0"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
}

dependencyManagement {
    imports {
        mavenBom(SpringBootPlugin.BOM_COORDINATES)
    }
}

dependencies {
    // Lombok (version from Spring Boot) generates getters, builders and constructors.
    compileOnly("org.projectlombok:lombok")
    annotationProcessor("org.projectlombok:lombok")
    testCompileOnly("org.projectlombok:lombok")
    testAnnotationProcessor("org.projectlombok:lombok")

    // MapStruct generates entity <-> DTO mappers. The binding lets it see Lombok's generated code.
    implementation("org.mapstruct:mapstruct:${Versions.MAPSTRUCT}")
    annotationProcessor("org.mapstruct:mapstruct-processor:${Versions.MAPSTRUCT}")
    annotationProcessor("org.projectlombok:lombok-mapstruct-binding:${Versions.LOMBOK_MAPSTRUCT_BINDING}")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<JavaCompile> {
    options.compilerArgs.addAll(listOf("-parameters", "-Xlint:all,-processing,-serial"))
}

tasks.withType<Test> {
    useJUnitPlatform()
}
