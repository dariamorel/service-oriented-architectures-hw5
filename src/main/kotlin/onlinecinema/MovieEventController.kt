package onlinecinema

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import java.util.concurrent.CompletionException

@RestController
class MovieEventController(
    private val producer: MovieEventProducer
) {
    @PostMapping("/events")
    fun publish(@RequestBody request: MovieEventRequest): ResponseEntity<Any> {
        return try {
            ResponseEntity.ok(MovieEventResponse(producer.publish(request)))
        } catch (error: IllegalArgumentException) {
            ResponseEntity.status(HttpStatus.BAD_REQUEST).body(mapOf("error" to error.message))
        } catch (error: CompletionException) {
            ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(mapOf("error" to "failed to publish event"))
        }
    }
}
