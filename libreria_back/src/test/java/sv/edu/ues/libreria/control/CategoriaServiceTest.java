package sv.edu.ues.libreria.control;

import jakarta.persistence.PersistenceException;
import java.sql.SQLException;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import sv.edu.ues.libreria.entity.Categoria;
import sv.edu.ues.libreria.rest.ApiException;
import sv.edu.ues.libreria.rest.CategoriaRequest;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CategoriaServiceTest {
    private final CategoriaDAO dao = mock(CategoriaDAO.class);
    private final CategoriaService service = new CategoriaService();

    CategoriaServiceTest() {
        service.dao = dao;
        service.modoDatos = mock(ModoDatos.class);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  "})
    void rechazaNombreAusente(String nombre) {
        assertEquals(400, assertThrows(ApiException.class,
            () -> service.crear(new CategoriaRequest(nombre, null))).estado);
        verifyNoInteractions(dao);
    }

    @Test
    void verificaLongitudNormalizadaYRegistraActiva() {
        assertEquals(400, assertThrows(ApiException.class,
            () -> service.crear(new CategoriaRequest("a".repeat(101), null))).estado);
        var nueva = service.crear(new CategoriaRequest("  " + "a".repeat(100) + "  ", "Descripción"));
        assertEquals("a".repeat(100), nueva.nombre());
        assertEquals("Descripción", nueva.descripcion());
        assertTrue(nueva.activa());
        verify(dao).guardar(any(Categoria.class));
    }

    @Test
    void consultaYActualizaSoloUnaCategoriaExistente() {
        UUID id = UUID.randomUUID();
        assertEquals(404, assertThrows(ApiException.class,
            () -> service.actualizar(id, new CategoriaRequest("Nueva", null))).estado);
        Categoria categoria = new Categoria();
        categoria.setNombre("Nombre anterior");
        when(dao.buscarPorId(id)).thenReturn(categoria);
        when(dao.buscarParaActualizar(id)).thenReturn(categoria);
        when(dao.actualizar(categoria)).thenReturn(categoria);
        assertEquals("Nombre anterior", service.consultar(id).nombre());
        assertEquals("Nueva", service.actualizar(id, new CategoriaRequest("Nueva", null)).nombre());
        assertFalse(service.estado(id, false).activa());
        assertTrue(service.estado(id, true).activa());
        verify(dao, times(4)).buscarParaActualizar(id);
    }

    @ParameterizedTest
    @ValueSource(strings = {"23505:409", "25006:403", "42501:403", "08006:503", "22000:500"})
    void traduceFalloDePersistencia(String caso) {
        var valores = caso.split(":");
        when(dao.guardar(any(Categoria.class))).thenThrow(
            new PersistenceException(new SQLException("No se debe divulgar", valores[0])));
        var error = assertThrows(ApiException.class, () -> service.crear(new CategoriaRequest("Papelería", null)));
        assertEquals(Integer.parseInt(valores[1]), error.estado);
        assertFalse(error.getMessage().contains("No se debe divulgar"));
    }
}
