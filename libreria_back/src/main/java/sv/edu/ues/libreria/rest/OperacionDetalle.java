package sv.edu.ues.libreria.rest;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record OperacionDetalle(OperacionResumen resumen, UUID contactoId, String contacto,
    String referencia, String observaciones, List<Linea> lineas) implements Serializable {
    public record Linea(UUID productoId, String producto, BigDecimal cantidad, BigDecimal precio,
        BigDecimal importe) implements Serializable {
    }
}
