# kioskonube-carrito-service (puerto 8082)

- RabbitMQ: `POST /carrito/checkout` publica `carrito.checkout` en `carrito.exchange` (lo consume ordenes-service).
- Kafka: cada acción publica un evento en el tópico `kioskonube.navegacion` (CARRITO_AGREGADO, CARRITO_QUITADO, CHECKOUT),
  con key = usuarioId, para que analytics-service calcule métricas y recomendaciones.
