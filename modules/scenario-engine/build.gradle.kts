// Scenario generation (ADR-026). Pure Kotlin (ADR-021): no Spring, Kafka, wall clocks, networking
// or persistence. Randomness only from explicitly seeded java.util.SplittableRandom (JDK, no library).
plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(libs.versions.jvm.get().toInt())
    compilerOptions {
        allWarningsAsErrors = true
    }
}

dependencies {
    // api: RegisterAircraft exposes aircraft values (and, through them, SimulationId/LogicalTick).
    api(project(":modules:aircraft-domain"))

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}
