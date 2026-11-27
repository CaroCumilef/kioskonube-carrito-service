package cl.kioskonube.carrito.messaging.kafka;

import org.apache.kafka.common.errors.SerializationException;
import org.apache.kafka.common.serialization.Serializer;
import tools.jackson.databind.json.JsonMapper;

/**
 * Serializer de Kafka que convierte los DTO de eventos a JSON (UTF-8).
 * Se configura en application.yml: spring.kafka.producer.value-serializer.
 */
public class JsonEventoSerializer implements Serializer<Object> {

    private final JsonMapper mapper = JsonMapper.builder().build();

    @Override
    public byte[] serialize(String topic, Object data) {
        if (data == null) {
            return null;
        }
        try {
            return mapper.writeValueAsBytes(data);
        } catch (Exception e) {
            throw new SerializationException("No se pudo serializar el evento para el tópico " + topic, e);
        }
    }
}
