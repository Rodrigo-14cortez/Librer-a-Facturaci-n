package sv.edu.ues.libreria.control;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ConsultaLocalTest {
    @Test
    void laConsultaAnonimaRequiereActivacionExplicita() {
        assertFalse(new ConsultaLocal(null).habilitada());
        assertFalse(new ConsultaLocal("false").habilitada());
        assertTrue(new ConsultaLocal("true").habilitada());
    }

    @Test
    void exigeAmbosExtremosDeLoopbackYRechazaPeticionesDeProxy() {
        var perfil = new ConsultaLocal("true");
        var solicitud = mock(HttpServletRequest.class);
        when(solicitud.getServerName()).thenReturn("localhost");
        when(solicitud.getLocalAddr()).thenReturn("127.0.0.1");
        when(solicitud.getRemoteAddr()).thenReturn("127.0.0.1");
        assertTrue(perfil.peticionLocal(solicitud));

        when(solicitud.getHeader("X-Forwarded-For")).thenReturn("192.0.2.3");
        assertFalse(perfil.peticionLocal(solicitud));
        when(solicitud.getHeader("X-Forwarded-For")).thenReturn(null);

        when(solicitud.getServerName()).thenReturn("externo.invalid");
        assertFalse(perfil.peticionLocal(solicitud));
        when(solicitud.getServerName()).thenReturn("127.0.0.1");

        when(solicitud.getRemoteAddr()).thenReturn("192.0.2.3");
        assertFalse(perfil.peticionLocal(solicitud));
    }
}
