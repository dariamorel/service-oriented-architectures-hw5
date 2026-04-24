package onlinecinema

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.stereotype.Service
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.min

@Service
class MovieEventProducer(
    private val kafkaTemplate: KafkaTemplate<String, ByteArray>,
    private val validator: MovieEventValidator,
    private val avroMessageEncoder: AvroMessageEncoder,
    @Value("\${cinema.kafka.topic}") private val topic: String,
    @Value("\${cinema.producer.max-attempts}") private val maxAttempts: Int,
    @Value("\${cinema.producer.initial-backoff-ms}") private val initialBackoffMs: Long
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val scheduler = Executors.newSingleThreadScheduledExecutor()

    fun publish(request: MovieEventRequest): String {
        val record = validator.toRecord(request)
        val payload = avroMessageEncoder.encode(validator.schema, record)
        publishWithRetry(request.userId, payload, request, 1).join()
        return request.eventId
    }

    private fun publishWithRetry(
        key: String,
        payload: ByteArray,
        request: MovieEventRequest,
        attempt: Int
    ): CompletableFuture<Unit> {
        val result = CompletableFuture<Unit>()

        kafkaTemplate.send(topic, key, payload).whenComplete { _, error ->
            if (error == null) {
                log.info(
                    "published event_id={} event_type={} timestamp={}",
                    request.eventId,
                    request.eventType,
                    request.timestamp
                )
                result.complete(Unit)
            } else if (attempt >= maxAttempts) {
                result.completeExceptionally(error)
            } else {
                val delay = min(initialBackoffMs * (1L shl (attempt - 1)), 5000L)
                scheduler.schedule(
                    {
                        publishWithRetry(key, payload, request, attempt + 1).whenComplete { _, retryError ->
                            if (retryError == null) {
                                result.complete(Unit)
                            } else {
                                result.completeExceptionally(retryError)
                            }
                        }
                    },
                    delay,
                    TimeUnit.MILLISECONDS
                )
            }
        }

        return result
    }
}
