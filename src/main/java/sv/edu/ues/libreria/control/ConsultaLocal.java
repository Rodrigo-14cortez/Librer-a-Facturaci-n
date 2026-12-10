package sv.edu.ues.libreria.control;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.servlet.http.HttpServletRequest;

@ApplicationScoped
public class ConsultaLocal {
    private final boolean habilitada;

    public ConsultaLocal() {
        this(System.getenv("LIBRERIA_CONSULTA_LOCAL"));
    }

    ConsultaLocal(String configuracion) {
        habilitada = "true".equalsIgnoreCase(configuracion);
    }

    public boolean habilitada() {
        return habilitada;
    }

    public boolean peticionLocal(HttpServletRequest solicitud) {
        String host = solicitud.getServerName();
        return "127.0.0.1".equals(solicitud.getLocalAddr())
            && "127.0.0.1".equals(solicitud.getRemoteAddr())
            && ("localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host))
            && solicitud.getHeader("Forwarded") == null
            && solicitud.getHeader("X-Forwarded-For") == null
            && solicitud.getHeader("X-Forwarded-Host") == null
            && solicitud.getHeader("X-Forwarded-Port") == null
            && solicitud.getHeader("X-Forwarded-Proto") == null;
    }
}
