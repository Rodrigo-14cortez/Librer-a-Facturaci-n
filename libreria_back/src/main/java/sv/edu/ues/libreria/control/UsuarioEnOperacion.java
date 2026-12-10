package sv.edu.ues.libreria.control;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.UUID;
import sv.edu.ues.libreria.entity.Usuario;
import sv.edu.ues.libreria.rest.ApiException;

@ApplicationScoped
public class UsuarioEnOperacion {
    @Inject
    HttpServletRequest solicitud;
    @Inject
    UsuarioDAO usuarios;
    @Inject
    ModoDatos acceso;

    public boolean administrador() {
        return acceso.desarrolloLocal()
            || (solicitud.getAttribute(UsuarioAutenticado.ATRIBUTO) instanceof UsuarioAutenticado usuario
                && "ADMIN".equals(usuario.rol()));
    }

    public Usuario autorizar(String... roles) {
        if (acceso.desarrolloLocal()) {
            if (acceso.rutaRest()) {
                acceso.exigirEscrituraRestLocal();
            } else {
                acceso.exigirPostbackFaces();
            }
            return null;
        }
        if (!(solicitud.getAttribute(UsuarioAutenticado.ATRIBUTO) instanceof UsuarioAutenticado usuario)) {
            throw new ApiException(401, "Se requiere un usuario autenticado");
        }
        if (!acceso.rutaRest()) {
            acceso.exigirPostbackFaces();
        }
        Usuario actual = usuarios.bloquearParaOperacion(usuario.id());
        if (actual == null || !actual.activo || !Arrays.asList(roles).contains(actual.rol)) {
            throw new ApiException(403, "El usuario ya no puede realizar esta operación");
        }
        return actual;
    }

    public Usuario responsable(UUID idLocal, String... roles) {
        Usuario autenticado = autorizar(roles);
        if (autenticado != null) {
            return autenticado;
        }
        return responsableLocal(idLocal);
    }

    Usuario responsableLocal(UUID idLocal) {
        if (idLocal == null) {
            throw new ApiException(400, "Selecciona un responsable activo. Si aún no tienes uno, registra un usuario CAJA en Usuarios.");
        }
        Usuario responsable = usuarios.bloquearParaOperacion(idLocal);
        if (responsable == null || !responsable.activo) {
            throw new ApiException(409, "El responsable debe existir y estar activo");
        }
        return responsable;
    }
}
