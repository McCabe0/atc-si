package dev.airspace.clock

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/** P1-02: the clock module is pure Kotlin like the aircraft domain (ADR-021). */
class ClockModuleIsolationTest {

    @Test
    fun `spring is not on the clock classpath`() {
        assertThrows<ClassNotFoundException> { Class.forName("org.springframework.context.ApplicationContext") }
    }

    @Test
    fun `kafka is not on the clock classpath`() {
        assertThrows<ClassNotFoundException> { Class.forName("org.apache.kafka.clients.producer.KafkaProducer") }
    }

    @Test
    fun `aircraft domain is not on the clock classpath`() {
        // Dependency direction: aircraft-domain -> simulation-clock, never the reverse.
        assertThrows<ClassNotFoundException> { Class.forName("dev.airspace.aircraft.AircraftState") }
    }
}
