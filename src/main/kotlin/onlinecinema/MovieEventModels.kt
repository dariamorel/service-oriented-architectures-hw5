package onlinecinema

import com.fasterxml.jackson.databind.PropertyNamingStrategies
import com.fasterxml.jackson.databind.annotation.JsonNaming

enum class EventType {
    VIEW_STARTED,
    VIEW_FINISHED,
    VIEW_PAUSED,
    VIEW_RESUMED,
    LIKED,
    SEARCHED
}

enum class DeviceType {
    MOBILE,
    DESKTOP,
    TV,
    TABLET
}

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy::class)
data class MovieEventRequest(
    val eventId: String,
    val userId: String,
    val movieId: String,
    val eventType: EventType,
    val timestamp: String,
    val deviceType: DeviceType,
    val sessionId: String,
    val progressSeconds: Int
)

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy::class)
data class MovieEventResponse(
    val eventId: String
)
