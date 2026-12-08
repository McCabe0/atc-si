package dev.airspace.simulation.adapters.kafka

import org.springframework.kafka.core.KafkaTemplate
import org.springframework.stereotype.Component
import java.time.Duration
import java.util.concurrent.TimeUnit


@Component
class KafkaRecordPublisher(private val template: KafkaTemplate<String, String>) {

    fun publishAndConfirm(topic: String, key: String, value: String, timeout: Duration): PublishedRecord {
        val metadata = template.send(topic, key, value)
            .get(timeout.toMillis(), TimeUnit.MILLISECONDS)
            .recordMetadata
        return PublishedRecord(metadata.topic(), metadata.partition(), metadata.offset())
    }
}

data class PublishedRecord(val topic: String, val partition: Int, val offset: Long)
