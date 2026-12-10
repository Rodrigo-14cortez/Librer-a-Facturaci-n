package sv.edu.ues.libreria.boundary;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sv.edu.ues.libreria.control.AutenticacionService;
import sv.edu.ues.libreria.control.ConsultaLocal;

import static org.mockito.Mockito.*;

class AccesoFacesFilterTest {
    private final AccesoFacesFilter filtro = new AccesoFacesFilter();
    private final HttpServletRequest solicitud = mock(HttpServletRequest.class);
    private final HttpServletResponse respuesta = mock(HttpServletResponse.class);
    private final FilterChain cadena = mock(FilterChain.class);

    @BeforeEach
    void preparar() {
        filtro.perfil = mock(ConsultaLocal.class);
        filtro.autenticacion = mock(AutenticacionService.class);
        when(solicitud.getServletPath()).thenReturn("/paginas/Categorias.xhtml");
    }

    @Test
    void desarrolloPermiteNavegacionYPostbackLocalSinCredenciales() throws Exception {
        when(filtro.perfil.habilitada()).thenReturn(true);
        when(filtro.perfil.peticionLocal(solicitud)).thenReturn(true);

        for (String pagina : new String[]{"Categorias", "Compras", "Ventas", "Pagos", "Usuarios"}) {
            when(solicitud.getServletPath()).thenReturn("/paginas/" + pagina + ".xhtml");
            for (String metodo : new String[]{"GET", "POST"}) {
                when(solicitud.getMethod()).thenReturn(metodo);
                filtro.doFilter(solicitud, respuesta, cadena);
            }
        }

        verify(cadena, times(10)).doFilter(solicitud, respuesta);
        verify(respuesta, never()).sendRedirect(anyString());
        verifyNoInteractions(filtro.autenticacion);
    }

    @Test
    void desarrolloRechazaPeticionFueraDeLoopback() throws Exception {
        when(filtro.perfil.habilitada()).thenReturn(true);
        filtro.doFilter(solicitud, respuesta, cadena);
        verify(respuesta).sendError(403);
        verifyNoInteractions(filtro.autenticacion, cadena);
    }

    @Test
    void modoAutenticadoExigeHttpsYCredenciales() throws Exception {
        filtro.doFilter(solicitud, respuesta, cadena);
        verify(respuesta).sendError(403, "Se requiere HTTPS");

        when(solicitud.isSecure()).thenReturn(true);
        filtro.doFilter(solicitud, respuesta, cadena);
        verify(respuesta).sendError(401);
        verifyNoInteractions(cadena);
    }
}
