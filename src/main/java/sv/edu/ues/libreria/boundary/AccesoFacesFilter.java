package sv.edu.ues.libreria.boundary;

import jakarta.inject.Inject;
import sv.edu.ues.libreria.control.AutenticacionService;
import sv.edu.ues.libreria.control.ConsultaLocal;
import sv.edu.ues.libreria.control.ModoDatos;
import sv.edu.ues.libreria.control.UsuarioAutenticado;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import sv.edu.ues.libreria.rest.ApiException;

public class AccesoFacesFilter implements Filter {
    @Inject
    AutenticacionService autenticacion;
    @Inject
    ConsultaLocal perfil;

    @Override
    public void doFilter(ServletRequest solicitud, ServletResponse respuesta, FilterChain cadena)
        throws IOException, ServletException {
        var request = (HttpServletRequest) solicitud;
        var response = (HttpServletResponse) respuesta;
        if (request.getServletPath().startsWith("/jakarta.faces.resource/")) {
            cadena.doFilter(solicitud, respuesta);
            return;
        }

        response.setHeader("Cache-Control", "no-store");
        response.setHeader("X-Content-Type-Options", "nosniff");
        String ruta = request.getServletPath();
        boolean caja = ruta.equals("/paginas/Ventas.xhtml") || ruta.equals("/paginas/Pagos.xhtml");
        if (perfil.habilitada()) {
            if (!request.isSecure() && perfil.peticionLocal(request)) {
                cadena.doFilter(solicitud, respuesta);
            } else {
                response.sendError(HttpServletResponse.SC_FORBIDDEN);
            }
            return;
        }
        if (!request.isSecure()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Se requiere HTTPS");
            return;
        }
        UsuarioAutenticado usuario;
        try {
            usuario = autenticacion.autenticarBasic(request.getHeader("Authorization"));
        } catch (ApiException e) {
            response.sendError(e.estado, e.getMessage());
            return;
        }
        if (usuario == null) {
            response.setHeader("WWW-Authenticate", AutenticacionService.DESAFIO);
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }
        if (!"ADMIN".equals(usuario.rol()) && !(caja && "CAJA".equals(usuario.rol()))) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        request.setAttribute(UsuarioAutenticado.ATRIBUTO, usuario);
        request.setAttribute(ModoDatos.ADMIN_FACES, "ADMIN".equals(usuario.rol()));
        cadena.doFilter(solicitud, respuesta);
    }
}
