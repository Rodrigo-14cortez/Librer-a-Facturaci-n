package sv.edu.ues.libreria.rest;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record CompraRequest(@NotNull UUID clave, UUID proveedorId, UUID usuarioId,
    @Size(max = 120) String referenciaDocumento, String observaciones, @NotEmpty @Size(max = 100) List<@NotNull @Valid Linea> lineas) {
    public record Linea(@NotNull UUID productoId,
        @NotNull @DecimalMin("0.001") @Digits(integer = 11, fraction = 3) BigDecimal cantidad,
        @NotNull @DecimalMin("0") @Digits(integer = 10, fraction = 4) BigDecimal costoUnitario) {
    }
}
