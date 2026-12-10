package sv.edu.ues.libreria.rest;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;

public record ProductoRequest(
   UUID categoriaId,
   @Size(max = 60) @Pattern(regexp = ".*\\S.*", message = "no debe estar vacío") String sku,
   @Size(max = 80) @Pattern(regexp = ".*\\S.*", message = "no debe estar vacío") String codigoBarras,
   @NotBlank @Size(max = 180) String nombre,
   String descripcion,
   @NotBlank @Size(max = 20) String unidadMedida,
   @NotNull @DecimalMin("0") @Digits(integer = 10, fraction = 4) BigDecimal precioVenta,
   @DecimalMin("0") @Digits(integer = 10, fraction = 4) BigDecimal precioCostoReferencia,
   @NotNull Boolean controlaExistencias
) {
}
