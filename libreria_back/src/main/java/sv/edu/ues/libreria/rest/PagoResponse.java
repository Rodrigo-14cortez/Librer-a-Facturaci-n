package sv.edu.ues.libreria.rest;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record PagoResponse(UUID id, UUID ventaId, String metodo, BigDecimal monto, String referencia,
    OffsetDateTime fecha) implements Serializable {
}
