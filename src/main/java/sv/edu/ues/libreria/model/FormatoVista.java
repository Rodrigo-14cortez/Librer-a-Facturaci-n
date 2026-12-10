package sv.edu.ues.libreria.model;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Named;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Named
@ApplicationScoped
public class FormatoVista {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
        .withZone(ZoneId.of("America/El_Salvador"));

    public String fecha(OffsetDateTime fecha) {
        return fecha == null ? "—" : FECHA.format(fecha);
    }

    public String metodo(String metodo) {
        return switch (metodo) {
            case "EFECTIVO" -> "Efectivo";
            case "TARJETA" -> "Tarjeta";
            case "TRANSFERENCIA" -> "Transferencia";
            default -> "Otro";
        };
    }
}
