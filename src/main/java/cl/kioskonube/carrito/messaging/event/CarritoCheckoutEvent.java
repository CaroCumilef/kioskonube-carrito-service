package cl.kioskonube.carrito.messaging.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Evento RabbitMQ (carrito.exchange / carrito.checkout) que consume ordenes-service. */
public record CarritoCheckoutEvent(String clienteEmail, List<Item> items, Instant fecha) {

    public record Item(Long productoId, String nombreProducto, int cantidad, BigDecimal precioUnitario) {
    }
}
