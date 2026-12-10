package sv.edu.ues.libreria.rest;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.UUID;

public record MovimientoRequest(@NotNull UUID clave, @NotNull UUID productoId, @NotNull Tipo tipo,
    @NotNull @Digits(integer = 11, fraction = 3) BigDecimal cantidad, @NotBlank String motivo) {
    public enum Tipo { ENTRADA, SALIDA, AJUSTE }
}
