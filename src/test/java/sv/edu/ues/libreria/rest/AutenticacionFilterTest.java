package sv.edu.ues.libreria.rest;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ResourceInfo;
import jakarta.ws.rs.core.SecurityContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sv.edu.ues.libreria.control.AutenticacionService;
import sv.edu.ues.libreria.control.ConsultaLocal;
import sv.edu.ues.libreria.control.ModoDatos;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AutenticacionFilterTest {
    private final AutenticacionFilter filtro = new AutenticacionFilter();
    private final ContainerRequestContext solicitud = mock(ContainerRequestContext.class);

    @BeforeEach
    void preparar() throws Exception {
        filtro.perfil = mock(ConsultaLocal.class);
        filtro.autenticacion = mock(AutenticacionService.class);
        filtro.accesoLocal = mock(ModoDatos.class);
        filtro.servletRequest = mock(HttpServletRequest.class);
        filtro.recurso = mock(ResourceInfo.class);
        when(filtro.recurso.getResourceMethod()).thenReturn(CategoriaResource.class.getMethod(
            "listar", String.class, Boolean.class, int.class, int.class));
        doReturn(CategoriaResource.class).when(filtro.recurso).getResourceClass();
    }

    @Test
    void desarrolloPermiteGetLocalSinAutenticar() {
        when(filtro.perfil.habilitada()).thenReturn(true);
        when(filtro.perfil.peticionLocal(filtro.servletRequest)).thenReturn(true);
        when(solicitud.getMethod()).thenReturn("GET");

        assertDoesNotThrow(() -> filtro.filter(solicitud));
        verifyNoInteractions(filtro.autenticacion);
    }

    @Test
    void desarrolloAutorizaEscriturasSoloDespuesDeComprobarElOrigen() {
        when(filtro.perfil.habilitada()).thenReturn(true);
        when(filtro.perfil.peticionLocal(filtro.servletRequest)).thenReturn(true);
        when(solicitud.getMethod()).thenReturn("POST");
        assertDoesNotThrow(() -> filtro.filter(solicitud));
        verify(filtro.accesoLocal).exigirEscrituraRestLocal();

        doThrow(new ApiException(403, "Origen inválido")).when(filtro.accesoLocal).exigirEscrituraRestLocal();
        assertEquals(403, assertThrows(ApiException.class, () -> filtro.filter(solicitud)).estado);
        when(filtro.perfil.peticionLocal(filtro.servletRequest)).thenReturn(false);
        when(solicitud.getMethod()).thenReturn("GET");
        assertEquals(403, assertThrows(ApiException.class, () -> filtro.filter(solicitud)).estado);
        verifyNoInteractions(filtro.autenticacion);
    }

    @Test
    void produccionExigeHttpsAunqueElClienteSeaLocal() {
        when(filtro.perfil.peticionLocal(filtro.servletRequest)).thenReturn(true);
        when(solicitud.getMethod()).thenReturn("GET");
        when(solicitud.getSecurityContext()).thenReturn(mock(SecurityContext.class));

        assertEquals(403, assertThrows(ApiException.class, () -> filtro.filter(solicitud)).estado);
        verifyNoInteractions(filtro.autenticacion);
    }
}
