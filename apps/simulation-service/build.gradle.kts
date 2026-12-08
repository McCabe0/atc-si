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
    implementation(libs.kotlin.reflect)

    testImplementation(libs.spring.boot.starter.webmvc.test)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}
