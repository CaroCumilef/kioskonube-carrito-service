package cl.kioskonube.carrito.service;

import cl.kioskonube.carrito.domain.CarritoItem;
import cl.kioskonube.carrito.dto.AgregarItemRequest;
import cl.kioskonube.carrito.dto.CarritoResponse;
import cl.kioskonube.carrito.dto.CheckoutResponse;
import cl.kioskonube.carrito.exception.CarritoVacioException;
import cl.kioskonube.carrito.exception.ItemNoEncontradoException;
import cl.kioskonube.carrito.messaging.event.CarritoCheckoutEvent;
import cl.kioskonube.carrito.messaging.event.EventoNavegacion;
import cl.kioskonube.carrito.messaging.event.TipoEventoNavegacion;
import cl.kioskonube.carrito.messaging.kafka.NavegacionEventPublisher;
import cl.kioskonube.carrito.messaging.producer.CarritoEventPublisher;
import cl.kioskonube.carrito.repository.CarritoItemRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Lógica de negocio del carrito. No conoce RabbitMQ ni Kafka directamente:
 *  - CarritoEventPublisher -> RabbitMQ (checkout transaccional hacia ordenes-service)
 *  - NavegacionEventPublisher -> Kafka (clickstream para analítica y recomendaciones)
 */
@Service
public class CarritoService {

    private static final Logger log = LoggerFactory.getLogger(CarritoService.class);

    private final CarritoItemRepository repository;
    private final CarritoEventPublisher rabbitPublisher;
    private final NavegacionEventPublisher kafkaPublisher;

    public CarritoService(CarritoItemRepository repository, CarritoEventPublisher rabbitPublisher,
                          NavegacionEventPublisher kafkaPublisher) {
        this.repository = repository;
        this.rabbitPublisher = rabbitPublisher;
        this.kafkaPublisher = kafkaPublisher;
    }

    @Transactional(readOnly = true)
    public CarritoResponse obtener(String propietario) {
        return CarritoResponse.desde(repository.findByPropietarioOrderByIdAsc(propietario));
    }

    @Transactional
    public CarritoResponse agregar(String propietario, AgregarItemRequest request) {
        repository.findByPropietarioAndProductoId(propietario, request.productoId())
                .ifPresentOrElse(
                        item -> item.sumar(request.cantidad()),
                        () -> repository.save(new CarritoItem(propietario, request.productoId(),
                                request.nombreProducto().trim(), request.precioUnitario(), request.cantidad())));
        kafkaPublisher.publicar(evento(TipoEventoNavegacion.CARRITO_AGREGADO, propietario, request.productoId(),
                request.nombreProducto().trim(), request.categoria(), request.precioUnitario(), request.cantidad()));
        return obtener(propietario);
    }

    @Transactional
    public CarritoResponse quitarUna(String propietario, Long productoId) {
        CarritoItem item = repository.findByPropietarioAndProductoId(propietario, productoId)
                .orElseThrow(() -> new ItemNoEncontradoException(productoId));
        if (item.getCantidad() <= 1) {
            repository.delete(item);
        } else {
            item.restarUna();
        }
        kafkaPublisher.publicar(evento(TipoEventoNavegacion.CARRITO_QUITADO, propietario, productoId,
                item.getNombreProducto(), null, item.getPrecioUnitario(), 1));
        return obtener(propietario);
    }

    @Transactional
    public void vaciar(String propietario) {
        repository.deleteByPropietario(propietario);
    }

    /**
     * Confirma la compra: publica carrito.checkout en RabbitMQ (si falla, el carrito NO se vacía)
     * y luego un evento CHECKOUT por producto en Kafka para la analítica.
     */
    @Transactional
    public CheckoutResponse checkout(String propietario, String clienteEmail) {
        List<CarritoItem> lineas = repository.findByPropietarioOrderByIdAsc(propietario);
        if (lineas.isEmpty()) {
            throw new CarritoVacioException();
        }
        CarritoResponse resumen = CarritoResponse.desde(lineas);

        CarritoCheckoutEvent evento = new CarritoCheckoutEvent(
                clienteEmail.trim().toLowerCase(),
                lineas.stream()
                        .map(i -> new CarritoCheckoutEvent.Item(i.getProductoId(), i.getNombreProducto(),
                                i.getCantidad(), i.getPrecioUnitario()))
                        .toList(),
                Instant.now());

        repository.deleteByPropietario(propietario);
        rabbitPublisher.publicarCheckout(evento);
        lineas.forEach(i -> kafkaPublisher.publicar(evento(TipoEventoNavegacion.CHECKOUT, propietario,
                i.getProductoId(), i.getNombreProducto(), null, i.getPrecioUnitario(), i.getCantidad())));

        log.info("Checkout realizado cliente={} unidades={} total={}", evento.clienteEmail(), resumen.unidades(), resumen.total());
        return new CheckoutResponse("ENVIADA", resumen.unidades(), resumen.total(), evento.fecha());
    }

    private EventoNavegacion evento(TipoEventoNavegacion tipo, String usuario, Long productoId, String nombre,
                                    String categoria, BigDecimal precio, int cantidad) {
        return new EventoNavegacion(UUID.randomUUID().toString(), "1", tipo, usuario, productoId, nombre,
                categoria, precio, cantidad, "carrito-service", Instant.now());
    }
}
