package onlinecinema

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.stereotype.Component
import java.time.Instant
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.random.Random

@Component
class EventGenerator(
    private val producer: MovieEventProducer,
    @Value("\${cinema.generator.enabled}") private val enabled: Boolean,
    @Value("\${cinema.generator.interval-ms}") private val intervalMs: Long
) : ApplicationRunner {
    private val log = LoggerFactory.getLogger(javaClass)
    private val executor = Executors.newSingleThreadExecutor()
    private val users = (1..20).map { "user-$it" }
    private val movies = (1..12).map { "movie-$it" }
    private val devices = DeviceType.entries

    override fun run(args: ApplicationArguments) {
        if (!enabled) {
            return
        }

        executor.submit {
            while (!Thread.currentThread().isInterrupted) {
                try {
                    generateSession()
                    TimeUnit.MILLISECONDS.sleep(intervalMs)
                } catch (error: Exception) {
                    log.warn("event generation failed", error)
                    TimeUnit.MILLISECONDS.sleep(intervalMs)
                }
            }
        }
    }

    private fun generateSession() {
        val userId = users.random()
        val movieId = movies.random()
        val deviceType = devices.random()
        val sessionId = UUID.randomUUID().toString()
        val firstProgress = Random.nextInt(5, 90)
        val secondProgress = firstProgress + Random.nextInt(30, 300)
        val finalProgress = secondProgress + Random.nextInt(300, 5400)

        publish(userId, movieId, EventType.SEARCHED, deviceType, sessionId, 0)
        publish(userId, movieId, EventType.VIEW_STARTED, deviceType, sessionId, firstProgress)

        if (Random.nextBoolean()) {
            publish(userId, movieId, EventType.VIEW_PAUSED, deviceType, sessionId, secondProgress)
            publish(userId, movieId, EventType.VIEW_RESUMED, deviceType, sessionId, secondProgress + Random.nextInt(1, 10))
        }

        publish(userId, movieId, EventType.VIEW_FINISHED, deviceType, sessionId, finalProgress)

        if (Random.nextInt(100) < 35) {
            publish(userId, movieId, EventType.LIKED, deviceType, sessionId, finalProgress)
        }
    }

    private fun publish(
        userId: String,
        movieId: String,
        eventType: EventType,
        deviceType: DeviceType,
        sessionId: String,
        progressSeconds: Int
    ) {
        producer.publish(
            MovieEventRequest(
                eventId = UUID.randomUUID().toString(),
                userId = userId,
                movieId = movieId,
                eventType = eventType,
                timestamp = Instant.now().toString(),
                deviceType = deviceType,
                sessionId = sessionId,
                progressSeconds = progressSeconds
            )
        )
    }
}
