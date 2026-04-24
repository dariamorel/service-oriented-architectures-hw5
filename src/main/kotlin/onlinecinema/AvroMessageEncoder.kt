package onlinecinema

import org.apache.avro.Schema
import org.apache.avro.generic.GenericDatumWriter
import org.apache.avro.generic.GenericRecord
import org.apache.avro.io.EncoderFactory
import org.springframework.stereotype.Component
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer

@Component
class AvroMessageEncoder(
    private val schemaRegistryClient: SchemaRegistryClient
) {
    fun encode(schema: Schema, record: GenericRecord): ByteArray {
        val payload = ByteArrayOutputStream()
        val encoder = EncoderFactory.get().binaryEncoder(payload, null)
        GenericDatumWriter<GenericRecord>(schema).write(record, encoder)
        encoder.flush()

        val buffer = ByteBuffer.allocate(5 + payload.size())
        buffer.put(0)
        buffer.putInt(schemaRegistryClient.latestSchemaId())
        buffer.put(payload.toByteArray())
        return buffer.array()
    }
}
