package sv.edu.ues.libreria.control;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import sv.edu.ues.libreria.rest.ApiException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ModoDatosTest {
    private final HttpServletRequest solicitud = mock(HttpServletRequest.class);
    private final ConsultaLocal perfil = mock(ConsultaLocal.class);

    @Test
    void permiteSoloElPostbackDelFormularioLocalYDelMismoOrigen() {
        var modo = modo();
        when(perfil.habilitada()).thenReturn(true);
        when(perfil.peticionLocal(solicitud)).thenReturn(true);
        when(solicitud.getMethod()).thenReturn("POST");
        when(solicitud.getServletPath()).thenReturn("/paginas/Categorias.xhtml");
        when(solicitud.getScheme()).thenReturn("http");
        when(solicitud.getServerName()).thenReturn("127.0.0.1");
        when(solicitud.getServerPort()).thenReturn(9080);
        when(solicitud.getHeader("Origin")).thenReturn("http://127.0.0.1:9080");
        assertDoesNotThrow(modo::exigirEscrituraCategoria);
        assertThrows(ApiException.class, () -> modo.exigirEscrituraCatalogo("/paginas/Productos.xhtml"));

        when(solicitud.getHeader("Origin")).thenReturn("http://127.0.0.1:8080");
        assertThrows(ApiException.class, modo::exigirEscrituraCategoria);
        when(solicitud.getHeader("Origin")).thenReturn("http://127.0.0.1:9080");
        when(solicitud.getServletPath()).thenReturn("/api/categorias");
        when(solicitud.getRequestURI()).thenReturn("/api/categorias");
        when(solicitud.getContextPath()).thenReturn("");
        assertDoesNotThrow(modo::exigirEscrituraCategoria);
        when(solicitud.getHeader("Sec-Fetch-Site")).thenReturn("cross-site");
        assertThrows(ApiException.class, modo::exigirEscrituraCategoria);
    }

    @Test
    void rechazaElAccesoLocalSiLaSolicitudNoEsDirecta() {
        var modo = modo();
        when(perfil.habilitada()).thenReturn(true);
        assertFalse(modo.puedeEditarCategoriasEnFaces());
        assertThrows(ApiException.class, modo::exigirEscrituraCategoria);
    }

    @Test
    void elModoAutenticadoExigeLaAutorizacionAdminEnFaces() {
        var modo = modo();
        assertFalse(modo.puedeEditarCategoriasEnFaces());
        when(solicitud.getAttribute(ModoDatos.ADMIN_FACES)).thenReturn(Boolean.TRUE);
        assertTrue(modo.puedeEditarCategoriasEnFaces());
    }

    private ModoDatos modo() {
        var modo = new ModoDatos();
        modo.perfil = perfil;
        modo.solicitud = solicitud;
        return modo;
    }
}
