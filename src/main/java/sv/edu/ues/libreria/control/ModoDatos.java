package sv.edu.ues.libreria.control;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import sv.edu.ues.libreria.rest.ApiException;

@ApplicationScoped
public class ModoDatos {
    public static final String ADMIN_FACES = ModoDatos.class.getName() + ".adminFaces";

    @Inject
    ConsultaLocal perfil;
    @Inject
    HttpServletRequest solicitud;

    public boolean desarrolloLocal() {
        return perfil.habilitada() && !solicitud.isSecure() && perfil.peticionLocal(solicitud);
    }

    public boolean puedeEditarCategoriasEnFaces() {
        return desarrolloLocal() || Boolean.TRUE.equals(solicitud.getAttribute(ADMIN_FACES));
    }

    public void exigirEscrituraCategoria() {
        exigirEscrituraCatalogo("/paginas/Categorias.xhtml");
    }

    public void exigirEscrituraCatalogo(String ruta) {
        if (ruta.equals(solicitud.getServletPath())) {
            if (puedeEditarCategoriasEnFaces()) {
                exigirPostbackFaces();
                return;
            }
        } else if (rutaRest()) {
            if (desarrolloLocal()) {
                exigirEscrituraRestLocal();
                return;
            }
            if (solicitud.getAttribute(UsuarioAutenticado.ATRIBUTO) instanceof UsuarioAutenticado usuario
                && "ADMIN".equals(usuario.rol())) {
                return;
            }
        }
        throw new ApiException(403, "Escrituras deshabilitadas para esta solicitud");
    }

    public void exigirEscrituraRestLocal() {
        boolean origenInformado = solicitud.getHeader("Origin") != null || solicitud.getHeader("Referer") != null;
        if (!desarrolloLocal() || "cross-site".equals(solicitud.getHeader("Sec-Fetch-Site"))
            || (origenInformado && !mismoOrigen())) {
            throw new ApiException(403, "Escrituras deshabilitadas para este origen");
        }
    }

    void exigirPostbackFaces() {
        if (!"POST".equals(solicitud.getMethod()) || !mismoOrigen()) {
            throw new ApiException(403, "Escrituras deshabilitadas para este origen");
        }
    }

    boolean rutaRest() {
        String uri = solicitud.getRequestURI();
        return uri != null && uri.startsWith(solicitud.getContextPath() + "/api/");
    }

    boolean mismoOrigen() {
        String referencia = solicitud.getHeader("Origin");
        if (referencia == null) {
            referencia = solicitud.getHeader("Referer");
        }
        if (referencia == null || "cross-site".equals(solicitud.getHeader("Sec-Fetch-Site"))) {
            return false;
        }
        try {
            URI origen = URI.create(referencia);
            return solicitud.getScheme().equalsIgnoreCase(origen.getScheme())
                && solicitud.getServerName().equalsIgnoreCase(origen.getHost())
                && solicitud.getServerPort() == (origen.getPort() == -1
                    ? ("https".equalsIgnoreCase(origen.getScheme()) ? 443 : 80) : origen.getPort())
                && origen.getUserInfo() == null;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
