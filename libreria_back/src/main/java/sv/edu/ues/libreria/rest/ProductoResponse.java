package sv.edu.ues.libreria.rest;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record ProductoResponse(
   UUID id,
   UUID categoriaId,
   String sku,
   String codigoBarras,
   String nombre,
   String descripcion,
   String unidadMedida,
   BigDecimal precioVenta,
   BigDecimal precioCostoReferencia,
   boolean controlaExistencias,
   boolean activo,
   OffsetDateTime creadoEn,
   OffsetDateTime actualizadoEn
) implements java.io.Serializable {
}
