package cl.kioskonube.carrito.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record CheckoutResponse(String estado, int unidades, BigDecimal total, Instant fecha) {
}
