package dev.airspace.simulation.adapters.kafka

import org.apache.kafka.clients.admin.Admin
import org.apache.kafka.clients.admin.AdminClientConfig
import org.apache.kafka.clients.admin.NewTopic
import org.apache.kafka.clients.consumer.ConsumerConfig
import org.apache.kafka.clients.consumer.ConsumerRecord
import org.apache.kafka.clients.consumer.KafkaConsumer
import org.apache.kafka.common.serialization.StringDeserializer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assertions.fail
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.kafka.KafkaContainer
import java.time.Duration
import java.time.Instant
import java.util.UUID


@Tag("integration")
@Testcontainers
@SpringBootTest
class KafkaRoundTripIntegrationTest(@Autowired private val publisher: KafkaRecordPublisher) {

    companion object {
        private const val KAFKA_IMAGE = "apache/kafka:4.4.0"
        private const val TOPIC = "sim.aircraft.telemetry.v1"
        private const val PARTITIONS = 3
        private val WAIT_LIMIT: Duration = Duration.ofSeconds(10)

        @Container
        @ServiceConnection
        @JvmStatic
        val kafka: KafkaContainer = KafkaContainer(KAFKA_IMAGE)
            .withEnv("KAFKA_AUTO_CREATE_TOPICS_ENABLE", "false")

        @BeforeAll
        @JvmStatic
        fun provisionTopic() {
            Admin.create(mapOf(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG to kafka.bootstrapServers)).use { admin ->
                admin.createTopics(listOf(NewTopic(TOPIC, PARTITIONS, 1.toShort()))).all().get()
            }
        }
    }

    @Test
    fun `published record is consumed with the same key and value`() {
        val key = UUID.randomUUID().toString()
        val value = "value"
        val published = publisher.publishAndConfirm(TOPIC, key, value, WAIT_LIMIT)

        assertEquals(TOPIC, published.topic)
        assertTrue(published.partition in 0 until PARTITIONS, "Unexpected partition ${published.partition}")
        assertTrue(published.offset >= 0, "Broker should assign a non-negative offset")

        // What the consumer reads must be exactly what the broker confirmed.
        val consumed = consumeFirstMatching(key)
        assertEquals(key, consumed.key())
        assertEquals(value, consumed.value())
        assertEquals(published.partition, consumed.partition())
        assertEquals(published.offset, consumed.offset())
    }

    @Test
    fun `same key always lands on the same partition`() {
        val key = UUID.randomUUID().toString()

        val records = (1..10).map { index ->
            publisher.publishAndConfirm(TOPIC, key, "value-$index", WAIT_LIMIT)
        }

        val partitions = records.map { it.partition }.toSet()
        assertEquals(1, partitions.size, "One key should map to one partition, but saw $partitions")

        val offsets = records.map { it.offset }
        assertTrue(
            offsets.zipWithNext().all { (earlier, later) -> later > earlier },
            "Offsets for one key should strictly increase in send order, but were $offsets",
        )
    }

    /**
     * Polls until a record with [key] arrives or [WAIT_LIMIT] passes. No sleeps: poll blocks for us.
     * Throws (via fail) on timeout, so a missing record fails the test instead of hanging it.
     */
    private fun consumeFirstMatching(key: String): ConsumerRecord<String, String> {
        val config = mapOf<String, Any>(
            ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG to kafka.bootstrapServers,
            ConsumerConfig.GROUP_ID_CONFIG to "round-trip-test-${UUID.randomUUID()}",
            ConsumerConfig.AUTO_OFFSET_RESET_CONFIG to "earliest",
            ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG to false,
        )

        KafkaConsumer(config, StringDeserializer(), StringDeserializer()).use { consumer ->
            consumer.subscribe(listOf(TOPIC))
            val deadline = Instant.now().plus(WAIT_LIMIT)
            while (Instant.now().isBefore(deadline)) {
                // Returns as soon as records arrive; early polls are often empty while the group joins.
                val match = consumer.poll(Duration.ofMillis(250)).firstOrNull { it.key() == key }
                if (match != null) return match
            }
        }
        return fail("No record with key $key arrived on $TOPIC within $WAIT_LIMIT")
    }
}
