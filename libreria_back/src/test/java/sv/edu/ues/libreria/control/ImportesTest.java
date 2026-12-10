package sv.edu.ues.libreria.control;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import sv.edu.ues.libreria.rest.ApiException;

import static org.junit.jupiter.api.Assertions.*;

class ImportesTest {
    @Test
    void conservaPrecisionYRoundingDeCadaLinea() {
        assertEquals(new BigDecimal("9.38"), Importes.linea(new BigDecimal("3.000"), new BigDecimal("3.1250")));
        assertEquals(new BigDecimal("0.01"), Importes.linea(new BigDecimal("0.500"), new BigDecimal("0.0100")));
    }

    @Test
    void evitaTotalesFueraDelCampoMonetario() {
        var maximo = new BigDecimal("999999999999.99");
        assertEquals(maximo, Importes.total(maximo));
        assertEquals(422, assertThrows(ApiException.class, () -> Importes.total(maximo.add(new BigDecimal("0.01")))).estado);
    }

    @Test
    void ordenaBloqueosYRechazaLineasDuplicadas() {
        UUID primero = new UUID(0, 1);
        UUID segundo = new UUID(0, 2);
        assertEquals(List.of(primero, segundo), Importes.productos(List.of(segundo, primero), id -> id));
        assertEquals(400, assertThrows(ApiException.class,
            () -> Importes.productos(List.of(primero, primero), id -> id)).estado);
    }
}
