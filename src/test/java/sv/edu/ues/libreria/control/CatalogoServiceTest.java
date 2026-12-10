package sv.edu.ues.libreria.control;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import sv.edu.ues.libreria.entity.Categoria;
import sv.edu.ues.libreria.entity.Producto;
import sv.edu.ues.libreria.rest.ApiException;
import sv.edu.ues.libreria.rest.CategoriaRequest;
import sv.edu.ues.libreria.rest.ProductoRequest;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CatalogoServiceTest {
    @Test
    void categoriaNormalizaNombreYDetieneDuplicadosAntesDeGuardar() {
        var servicio = new CategoriaService();
        servicio.dao = mock(CategoriaDAO.class);
        servicio.modoDatos = mock(ModoDatos.class);
        when(servicio.dao.duplicada("Cuadernos", null)).thenReturn(true);

        var fallo = assertThrows(ApiException.class,
            () -> servicio.crear(new CategoriaRequest("  Cuadernos  ", null)));
        assertEquals(409, fallo.estado);
        verify(servicio.dao, never()).guardar(any());
    }

    @Test
    void paginaVaciaConservaContratoYValidaLimites() {
        var servicio = new CategoriaService();
        servicio.dao = mock(CategoriaDAO.class);
        when(servicio.dao.listar("Libro", true, 20, 10)).thenReturn(List.of());
        var pagina = servicio.listar("Libro", true, 2, 10);
        assertTrue(pagina.elementos().isEmpty());
        assertEquals(0, pagina.total());
        assertEquals(2, pagina.pagina());
        verify(servicio.dao).listar("Libro", true, 20, 10);

        assertEquals(400, assertThrows(ApiException.class,
            () -> servicio.listar(null, null, Integer.MAX_VALUE, 100)).estado);
    }

    @Test
    void productoConservaCategoriaYDecimales() {
        var servicio = new ProductoService();
        servicio.dao = mock(ProductoDAO.class);
        servicio.categorias = mock(CategoriaService.class);
        servicio.modoDatos = mock(ModoDatos.class);
        var categoria = mock(Categoria.class);
        var categoriaId = UUID.randomUUID();
        when(categoria.getId()).thenReturn(categoriaId);
        when(servicio.categorias.entidad(categoriaId)).thenReturn(categoria);
        var precio = new BigDecimal("19.1234");

        var respuesta = servicio.crear(new ProductoRequest(categoriaId, null, null, " Libro ",
            null, "UNIDAD", precio, null, true));

        assertEquals(precio, respuesta.precioVenta());
        assertEquals(categoriaId, respuesta.categoriaId());
        assertEquals("Libro", respuesta.nombre());
        verify(servicio.dao).guardar(any(Producto.class));
    }

    @Test
    void guardiaBloqueaEscriturasDeAmbosServiciosAntesDeTocarDAO() {
        var modo = mock(ModoDatos.class);
        doThrow(new ApiException(403, "Solo lectura")).when(modo).exigirEscrituraCatalogo("/paginas/Productos.xhtml");
        doThrow(new ApiException(403, "Solo lectura")).when(modo).exigirEscrituraCategoria();
        var categorias = new CategoriaService();
        categorias.dao = mock(CategoriaDAO.class);
        categorias.modoDatos = modo;
        var productos = new ProductoService();
        productos.dao = mock(ProductoDAO.class);
        productos.modoDatos = modo;
        var id = UUID.randomUUID();

        assertEquals(403, assertThrows(ApiException.class, () -> categorias.crear(null)).estado);
        assertEquals(403, assertThrows(ApiException.class, () -> categorias.actualizar(id, null)).estado);
        assertEquals(403, assertThrows(ApiException.class, () -> categorias.estado(id, false)).estado);
        assertEquals(403, assertThrows(ApiException.class, () -> productos.crear(null)).estado);
        assertEquals(403, assertThrows(ApiException.class, () -> productos.actualizar(id, null)).estado);
        assertEquals(403, assertThrows(ApiException.class, () -> productos.estado(id, false)).estado);
        verifyNoInteractions(categorias.dao, productos.dao);
    }
}
