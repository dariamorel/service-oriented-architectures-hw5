package onlinecinema

import org.apache.avro.Schema
import org.apache.avro.generic.GenericData
import org.apache.avro.generic.GenericRecord
import org.springframework.core.io.ClassPathResource
import org.springframework.stereotype.Component
import java.time.Instant
import java.util.UUID

@Component
class MovieEventValidator {
    val schema: Schema = ClassPathResource("avro/movie_event.avsc").inputStream.use {
        Schema.Parser().parse(it)
    }

    fun toRecord(request: MovieEventRequest): GenericRecord {
        require(request.userId.isNotBlank()) { "user_id is required" }
        require(request.movieId.isNotBlank()) { "movie_id is required" }
        require(request.sessionId.isNotBlank()) { "session_id is required" }
        require(request.progressSeconds >= 0) { "progress_seconds must be non-negative" }

        val eventId = UUID.fromString(request.eventId).toString()
        val timestamp = Instant.parse(request.timestamp).toEpochMilli()
        val record = GenericData.Record(schema)

        record.put("event_id", eventId)
        record.put("user_id", request.userId)
        record.put("movie_id", request.movieId)
        record.put("event_type", GenericData.EnumSymbol(schema.getField("event_type").schema(), request.eventType.name))
        record.put("timestamp", timestamp)
        record.put("device_type", GenericData.EnumSymbol(schema.getField("device_type").schema(), request.deviceType.name))
        record.put("session_id", request.sessionId)
        record.put("progress_seconds", request.progressSeconds)

        require(GenericData.get().validate(schema, record)) { "event does not match Avro schema" }

        return record
    }
}
