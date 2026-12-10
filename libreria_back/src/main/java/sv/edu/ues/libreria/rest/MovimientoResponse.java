package sv.edu.ues.libreria.rest;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record MovimientoResponse(UUID id, UUID productoId, String producto, String tipo, BigDecimal cantidad,
    String motivo, UUID usuarioId, String usuario, OffsetDateTime creadoEn) implements Serializable {
}
