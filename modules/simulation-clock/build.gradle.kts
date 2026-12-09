// Logical simulation time and session lifecycle (ADR-009). Pure Kotlin (ADR-021): no Spring,
// Kafka, wall clocks, networking or persistence. aircraft-domain depends on this, never the reverse.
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
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}
