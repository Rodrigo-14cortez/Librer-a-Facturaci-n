package sv.edu.ues.libreria.rest;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;

public record PagoRequest(@NotNull UUID clave, @NotNull Metodo metodo,
    @NotNull @DecimalMin("0.01") @Digits(integer = 12, fraction = 2) BigDecimal monto,
    @Size(max = 120) String referencia) {
    public enum Metodo { EFECTIVO, TARJETA, TRANSFERENCIA, OTRO }
}
