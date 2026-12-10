package sv.edu.ues.libreria.rest;

import java.io.Serializable;
import java.math.BigDecimal;

public record EstadoPagos(BigDecimal total, BigDecimal pagado, BigDecimal saldo, String estadoVenta,
    Pagina<PagoResponse> pagos) implements Serializable {
}
