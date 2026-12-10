package sv.edu.ues.libreria.rest;

import jakarta.validation.Validation;
import java.math.BigDecimal;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ValidacionTest {
    @Test
    void rechazaNombreCodigoYPrecioInvalidos() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var invalido = new ProductoRequest(null, null, "  ", "", null, "UNIDAD",
                new BigDecimal("-0.00001"), null, true);
            var campos = factory.getValidator().validate(invalido).stream()
                .map(v -> v.getPropertyPath().toString()).collect(Collectors.toSet());
            assertEquals(Set.of("nombre", "codigoBarras", "precioVenta"), campos);
        }
    }

    @Test
    void aceptaIdentificadoresOpcionalesYRequiereEstado() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var valido = new ProductoRequest(null, null, null, "Libro", null, "UNIDAD",
                new BigDecimal("0.0001"), null, true);
            assertTrue(factory.getValidator().validate(valido).isEmpty());
            assertFalse(factory.getValidator().validate(new EstadoRequest(null)).isEmpty());
        }
    }
}
