package sv.edu.ues.libreria.rest;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record OperacionResumen(UUID id, Long numeroInterno, OffsetDateTime fecha, String estado, BigDecimal total) implements java.io.Serializable {
}
