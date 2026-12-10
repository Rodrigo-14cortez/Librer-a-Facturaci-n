package sv.edu.ues.libreria.control;

import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import sv.edu.ues.libreria.entity.Usuario;
import sv.edu.ues.libreria.rest.*;

@Stateless
public class UsuarioService {
    @Inject
    UsuarioDAO dao;
    @Inject
    PasswordService contrasenas;
    @Inject
    UsuarioEnOperacion seguridad;

    public Pagina<UsuarioResponse> listar(String nombre, Boolean activo, int pagina, int tamano) {
        Parametros.pagina(pagina, tamano);
        Map<String, Object> filtros = new HashMap<>();
        if (nombre != null) {
            filtros.put("nombre", nombre);
        }
        if (activo != null) {
            filtros.put("activo", activo);
        }
        return new Pagina<>(dao.obtenerPagina(pagina * tamano, tamano, filtros, "nombre").stream()
            .map(this::respuesta).toList(), dao.contar(filtros), pagina, tamano);
    }

    public UsuarioResponse consultar(UUID id) {
        return respuesta(existente(dao.buscarPorId(id)));
    }

    public UsuarioResponse guardar(UUID id, @NotNull @Valid UsuarioRequest datos) {
        Usuario autor = seguridad.autorizar("ADMIN");
        Usuario usuario = id == null ? new Usuario() : existente(dao.bloquear(id));
        if (autor != null && autor.id.equals(id) && !usuario.rol.equals(datos.rol().name())) {
            throw new ApiException(409, "Un administrador no puede cambiar su propio rol");
        }
        usuario.nombre = datos.nombre().strip();
        usuario.correo = datos.correo().strip();
        usuario.rol = datos.rol().name();
        if (id == null || Parametros.texto(datos.contrasena()) != null) {
            char[] clave = datos.contrasena() == null ? new char[0] : datos.contrasena().toCharArray();
            try {
                usuario.passwordHash = contrasenas.generar(clave);
            } catch (IllegalArgumentException ex) {
                throw new ApiException(400, ex.getMessage());
            } finally {
                Arrays.fill(clave, '\0');
            }
        }
        return respuesta(id == null ? dao.guardar(usuario) : dao.actualizar(usuario));
    }

    public UsuarioResponse estado(UUID id, boolean activo) {
        Usuario autor = seguridad.autorizar("ADMIN");
        if (!activo && autor != null && autor.id.equals(id)) {
            throw new ApiException(409, "Un administrador no puede desactivar su propia cuenta");
        }
        Usuario usuario = existente(dao.bloquear(id));
        usuario.activo = activo;
        return respuesta(dao.actualizar(usuario));
    }

    private Usuario existente(Usuario usuario) {
        if (usuario == null) {
            throw new ApiException(404, "Usuario no encontrado");
        }
        return usuario;
    }

    private UsuarioResponse respuesta(Usuario usuario) {
        return new UsuarioResponse(usuario.id, usuario.nombre, usuario.correo, usuario.rol, usuario.activo);
    }
}
