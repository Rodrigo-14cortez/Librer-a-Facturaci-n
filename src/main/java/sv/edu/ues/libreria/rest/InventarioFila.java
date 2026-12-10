package sv.edu.ues.libreria.rest;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.UUID;

public record InventarioFila(UUID productoId, String sku, String nombre,
                             boolean controlaExistencias, BigDecimal existencia) implements Serializable {
}
