package sv.edu.ues.libreria.rest;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import sv.edu.ues.libreria.control.CategoriaService;
import sv.edu.ues.libreria.control.ProductoService;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CatalogoResourceTest {
    @Test
    void categoriasExponePaginaVaciaDelServicio() {
        var resource = new CategoriaResource();
        resource.service = mock(CategoriaService.class);
        var vacia = new Pagina<CategoriaResponse>(List.of(), 0, 0, 20);
        when(resource.service.listar(null, null, 0, 20)).thenReturn(vacia);
        assertSame(vacia, resource.listar(null, null, 0, 20).datos());
    }

    @Test
    void productosConvierteUuidYConservaFiltros() {
        var resource = new ProductoResource();
        resource.service = mock(ProductoService.class);
        var id = UUID.randomUUID();
        var vacia = new Pagina<ProductoResponse>(List.of(), 0, 1, 5);
        when(resource.service.listar(null, "SKU", "123", id, true, 1, 5)).thenReturn(vacia);
        assertSame(vacia, resource.listar(null, "SKU", "123", id.toString(), true, 1, 5).datos());
        assertEquals(400, assertThrows(ApiException.class,
            () -> resource.listar(null, null, null, "incorrecto", null, 0, 20)).estado);
    }
}
