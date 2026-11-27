package cl.kioskonube.carrito.messaging.event;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Evento del tópico kioskonube.navegacion (clickstream).
 *
 * eventoId      UUID único: permite al consumidor descartar duplicados (idempotencia).
 * version       versión del contrato, para evolucionar el esquema sin romper consumidores.
 * tipo          qué hizo el usuario (PRODUCTO_VISTO, CARRITO_AGREGADO, CARRITO_QUITADO, CHECKOUT).
 * usuarioId     "sub" del JWT de Cognito. Es la KEY del mensaje: todos los eventos de un usuario
 *               caen en la misma partición y se procesan en orden.
 * productoId, nombreProducto, categoria, precio, cantidad
 *               datos del producto: con ellos analytics recomienda productos de la misma categoría
 *               sin consultar a otros microservicios.
 * origen        microservicio que publicó el evento (trazabilidad).
 * fecha         momento en que ocurrió (para ventanas de tiempo y métricas por minuto).
 */
public record EventoNavegacion(
        String eventoId,
        String version,
        TipoEventoNavegacion tipo,
        String usuarioId,
        Long productoId,
        String nombreProducto,
        String categoria,
        BigDecimal precio,
        Integer cantidad,
        String origen,
        Instant fecha
) {
}
