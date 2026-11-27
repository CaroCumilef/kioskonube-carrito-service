package cl.kioskonube.carrito.messaging.kafka;

import cl.kioskonube.carrito.config.KafkaTopicosProperties;
import cl.kioskonube.carrito.messaging.event.EventoNavegacion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Productor Kafka del tópico de navegación. Única clase que conoce KafkaTemplate.
 * La analítica es secundaria: si Kafka falla se registra en el log y la operación del usuario continúa.
 */
@Component
public class NavegacionEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(NavegacionEventPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String topico;

    public NavegacionEventPublisher(KafkaTemplate<String, Object> kafkaTemplate, KafkaTopicosProperties props) {
        this.kafkaTemplate = kafkaTemplate;
        this.topico = props.topicos().navegacion();
    }

    public void publicar(EventoNavegacion evento) {
        try {
            // KEY = usuarioId: los eventos de un mismo usuario van a la misma partición (orden garantizado)
            kafkaTemplate.send(topico, evento.usuarioId(), evento).whenComplete((resultado, error) -> {
                if (error != null) {
                    log.error("[kafka] No se pudo publicar {} eventoId={}: {}", evento.tipo(), evento.eventoId(), error.getMessage());
                } else {
                    log.info("[kafka] {} publicado topico={} particion={} offset={} producto={}",
                            evento.tipo(), topico, resultado.getRecordMetadata().partition(),
                            resultado.getRecordMetadata().offset(), evento.productoId());
                }
            });
        } catch (Exception e) {
            log.error("[kafka] Error al enviar {} eventoId={}: {}", evento.tipo(), evento.eventoId(), e.getMessage());
        }
    }
}
