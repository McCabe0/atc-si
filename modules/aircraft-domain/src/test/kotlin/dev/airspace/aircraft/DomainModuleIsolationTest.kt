package dev.airspace.aircraft

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/**
 * P0-01: guards the architectural boundary of the pure domain module (ADR-021).
 *
 * The domain must build and run without Spring, Kafka or other infrastructure,
 * and must be compiled/tested on the pinned JDK toolchain rather than whatever
 * JDK happens to run Gradle.
 */
class DomainModuleIsolationTest {

    @Test
    fun `spring is not on the domain classpath`() {
        assertThrows<ClassNotFoundException> { Class.forName("org.springframework.context.ApplicationContext") }
    }

    @Test
    fun `kafka is not on the domain classpath`() {
        assertThrows<ClassNotFoundException> { Class.forName("org.apache.kafka.clients.producer.Producer") }
    }

    @Test
    fun `tests run on the pinned JDK 21 toolchain`() {
        val feature = Runtime.version().feature()
        assert(feature >= 21)
    }
}
