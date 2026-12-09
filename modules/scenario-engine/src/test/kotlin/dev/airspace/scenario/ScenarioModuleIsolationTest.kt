package dev.airspace.scenario

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/** P1-03: the scenario engine is pure Kotlin like the other domain modules (ADR-021). */
class ScenarioModuleIsolationTest {

    @Test
    fun `spring is not on the scenario classpath`() {
        assertThrows<ClassNotFoundException> { Class.forName("org.springframework.context.ApplicationContext") }
    }

    @Test
    fun `kafka is not on the scenario classpath`() {
        assertThrows<ClassNotFoundException> { Class.forName("org.apache.kafka.clients.producer.KafkaProducer") }
    }
}
