package cl.kioskonube.carrito.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Nombres de tópicos centralizados en application.yml (kioskonube.kafka.topicos). */
@Validated
@ConfigurationProperties(prefix = "kioskonube.kafka")
public record KafkaTopicosProperties(@NotNull @Valid Topicos topicos) {

    public record Topicos(@NotBlank String navegacion) {
    }
}
