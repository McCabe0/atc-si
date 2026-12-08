import org.springframework.boot.gradle.plugin.SpringBootPlugin

// Simulation deployable (ADR-030). Spring lives here, never in modules/* (ADR-021).
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.spring) // opens Spring-annotated classes so they can be proxied
    alias(libs.plugins.spring.boot)
}

kotlin {
    jvmToolchain(libs.versions.jvm.get().toInt())
    compilerOptions {
        allWarningsAsErrors = true
    }
}

dependencies {
    // Gradle-native BOM import: Spring Boot's tested versions, resolved by Gradle itself.
    implementation(platform(SpringBootPlugin.BOM_COORDINATES))

    // Dependency direction: app -> domain, never domain -> app.
    implementation(project(":modules:aircraft-domain"))

    implementation(libs.spring.boot.starter.webmvc)
    implementation(libs.spring.boot.starter.actuator)
    implementation(libs.spring.boot.starter.kafka)
    implementation(libs.kotlin.reflect)

    testImplementation(libs.spring.boot.starter.webmvc.test)
    testImplementation(libs.spring.boot.testcontainers)
    testImplementation(libs.testcontainers.kafka)
    testImplementation(libs.testcontainers.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

// Plain `test` never needs Docker. Tests tagged "integration" (Testcontainers) run only
// via `integrationTest`, so Docker is an explicit prerequisite (test-strategy.md).
tasks.test {
    useJUnitPlatform {
        excludeTags("integration")
    }
}

val integrationTest by tasks.registering(Test::class) {
    description = "Runs Docker-backed integration tests (tag: integration)."
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform {
        includeTags("integration")
    }
    shouldRunAfter(tasks.test)
}
