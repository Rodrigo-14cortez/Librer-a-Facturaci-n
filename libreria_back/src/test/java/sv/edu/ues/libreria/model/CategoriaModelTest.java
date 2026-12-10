package sv.edu.ues.libreria.model;

import jakarta.faces.context.FacesContext;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import sv.edu.ues.libreria.control.CategoriaService;
import sv.edu.ues.libreria.rest.CategoriaResponse;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CategoriaModelTest {
    @Test
    void conservaFiltrosSeleccionYPideSoloLaPaginaNecesaria() {
        var bean = new CategoriaModel();
        bean.service = mock(CategoriaService.class);
        bean.setNombre(" Libros ");
        bean.setEstado("true");

        var modelo = bean.getListado();
        verifyNoInteractions(bean.service);
        when(bean.service.contar("Libros", true)).thenReturn(21L);
        var categoria = new CategoriaResponse(UUID.randomUUID(), "Libros", null, true);
        when(bean.service.obtenerPagina("Libros", true, 2, 10)).thenReturn(List.of(categoria));

        modelo.setRowCount(modelo.count(Map.of()));
        assertEquals(21, modelo.getRowCount());
        assertEquals(List.of(categoria), modelo.load(20, 10, Map.of(), Map.of()));
        bean.seleccionar(categoria);
        assertSame(categoria, bean.getSeleccionado());
        try (var faces = mockStatic(FacesContext.class)) {
            bean.buscar();
        }
        assertNull(bean.getSeleccionado());
        verify(bean.service).contar("Libros", true);
        verify(bean.service).obtenerPagina("Libros", true, 2, 10);
        verifyNoMoreInteractions(bean.service);
    }

    @Test
    void consultaFallidaSeDistingueDeUnListadoVacio() {
        var bean = new CategoriaModel();
        bean.service = mock(CategoriaService.class);
        when(bean.service.contar(null, null)).thenThrow(new IllegalStateException("Interno"));

        var modelo = bean.getListado();
        try (var faces = mockStatic(FacesContext.class)) {
            assertEquals(0, modelo.count(Map.of()));
        }
        assertTrue(bean.isErrorConsulta());
        assertTrue(modelo.load(0, 20, Map.of(), Map.of()).isEmpty());
        verify(bean.service).contar(null, null);
        verifyNoMoreInteractions(bean.service);
    }
}
