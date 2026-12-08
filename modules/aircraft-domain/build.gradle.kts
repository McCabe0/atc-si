// Pure Kotlin domain (ADR-021): no Spring, Kafka, clocks, networking or persistence.
// Only the Kotlin standard library may appear on the main classpath.
plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    // Compile and test on JDK 21, regardless of the JDK running Gradle.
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
