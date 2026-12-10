package sv.edu.ues.libreria.control;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import sv.edu.ues.libreria.rest.ApiException;

public final class Importes {
    private static final BigDecimal LIMITE_TOTAL = new BigDecimal("999999999999.99");

    private Importes() {
    }

    public static BigDecimal linea(BigDecimal cantidad, BigDecimal precio) {
        return total(cantidad.multiply(precio).setScale(2, RoundingMode.HALF_UP));
    }

    public static BigDecimal total(BigDecimal importe) {
        if (importe.compareTo(LIMITE_TOTAL) > 0) {
            throw new ApiException(422, "El importe supera la capacidad de la operación");
        }
        return importe;
    }

    public static <T> List<UUID> productos(List<T> lineas, Function<T, UUID> id) {
        var ids = lineas.stream().filter(Objects::nonNull).map(id).filter(Objects::nonNull).distinct().sorted().toList();
        if (ids.size() != lineas.size()) {
            throw new ApiException(400, "Incluya una sola línea por producto y complete sus datos");
        }
        return ids;
    }
}
