package sv.edu.ues.libreria.rest;

import java.math.BigDecimal;
import java.util.UUID;

public record ExistenciaResponse(UUID productoId, boolean controlaExistencias, BigDecimal existencia) {
}
