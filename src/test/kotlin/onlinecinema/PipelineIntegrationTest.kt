package onlinecinema

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.util.UUID

class PipelineIntegrationTest {
    private val client = HttpClient.newHttpClient()
    private val producerUrl = System.getenv("PRODUCER_URL") ?: "http://localhost:8080"
    private val clickHouseUrl = System.getenv("CLICKHOUSE_URL") ?: "http://localhost:8123"
    private val clickHouseUser = System.getenv("CLICKHOUSE_USER") ?: "cinema"
    private val clickHousePassword = System.getenv("CLICKHOUSE_PASSWORD") ?: "cinema"

    @Test
    fun `event is published through producer and appears in clickhouse`() {
        waitForProducer()
        waitForClickHouse()

        val eventId = UUID.randomUUID().toString()
        val timestamp = Instant.now().toString()
        val body = """
            {
              "event_id": "$eventId",
              "user_id": "test-user-$eventId",
              "movie_id": "test-movie-1",
              "event_type": "VIEW_STARTED",
              "timestamp": "$timestamp",
              "device_type": "DESKTOP",
              "session_id": "test-session-$eventId",
              "progress_seconds": 42
            }
        """.trimIndent()

        val response = client.send(
            HttpRequest.newBuilder(URI.create("$producerUrl/events"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build(),
            HttpResponse.BodyHandlers.ofString()
        )

        assertEquals(200, response.statusCode(), response.body())
        assertTrue(response.body().contains(eventId), response.body())

        val row = waitForEvent(eventId)
        assertEquals(eventId, row[0])
        assertEquals("test-user-$eventId", row[1])
        assertEquals("test-movie-1", row[2])
        assertEquals("VIEW_STARTED", row[3])
        assertEquals("DESKTOP", row[4])
        assertEquals("test-session-$eventId", row[5])
        assertEquals("42", row[6])
    }

    private fun waitForProducer() {
        retry {
            val response = client.send(
                HttpRequest.newBuilder(URI.create("$producerUrl/actuator/health")).GET().build(),
                HttpResponse.BodyHandlers.ofString()
            )
            response.statusCode() == 200
        }
    }

    private fun waitForClickHouse() {
        retry {
            val response = queryClickHouse("SELECT 1")
            response.statusCode() == 200
        }
    }

    private fun waitForEvent(eventId: String): List<String> {
        var lastBody = ""
        retry {
            val response = queryClickHouse(
                """
                SELECT event_id, user_id, movie_id, event_type, device_type, session_id, progress_seconds
                FROM raw_movie_events
                WHERE event_id = '$eventId'
                FORMAT TabSeparated
                """.trimIndent()
            )
            lastBody = response.body().trim()
            response.statusCode() == 200 && lastBody.isNotBlank()
        }
        return lastBody.lineSequence().first().split('\t')
    }

    private fun queryClickHouse(query: String): HttpResponse<String> {
        val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8)
        val user = URLEncoder.encode(clickHouseUser, StandardCharsets.UTF_8)
        val password = URLEncoder.encode(clickHousePassword, StandardCharsets.UTF_8)
        return client.send(
            HttpRequest.newBuilder(URI.create("$clickHouseUrl/?user=$user&password=$password&query=$encoded")).GET().build(),
            HttpResponse.BodyHandlers.ofString()
        )
    }

    private fun retry(condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 90_000
        while (System.currentTimeMillis() < deadline) {
            try {
                if (condition()) {
                    return
                }
            } catch (_: Exception) {
            }
            Thread.sleep(1000)
        }
        error("condition was not met before timeout")
    }
}
