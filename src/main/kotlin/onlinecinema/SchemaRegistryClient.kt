package onlinecinema

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

@Component
class SchemaRegistryClient(
    private val objectMapper: ObjectMapper,
    @Value("\${cinema.schema-registry.url}") private val schemaRegistryUrl: String,
    @Value("\${cinema.schema-registry.subject}") private val subject: String
) {
    private val client = HttpClient.newHttpClient()
    private val schemaId by lazy { loadLatestSchemaId() }

    fun latestSchemaId(): Int = schemaId

    private fun loadLatestSchemaId(): Int {
        val request = HttpRequest.newBuilder(URI.create("$schemaRegistryUrl/subjects/$subject/versions/latest"))
            .GET()
            .build()
        val response = client.send(request, HttpResponse.BodyHandlers.ofString())
        require(response.statusCode() in 200..299) { "schema $subject is not registered" }
        val json: JsonNode = objectMapper.readTree(response.body())
        return json.get("id").asInt()
    }
}
