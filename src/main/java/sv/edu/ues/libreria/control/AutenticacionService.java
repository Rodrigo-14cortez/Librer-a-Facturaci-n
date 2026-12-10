package sv.edu.ues.libreria.control;

import at.favre.lib.crypto.bcrypt.BCrypt;
import jakarta.ejb.EJBException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.PersistenceException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.UUID;
import sv.edu.ues.libreria.entity.Usuario;
import sv.edu.ues.libreria.rest.ApiException;

@ApplicationScoped
public class AutenticacionService {
    public static final String DESAFIO = "Basic realm=\"libreria\", charset=\"UTF-8\"";

    @Inject
    UsuarioDAO usuarios;
    @Inject
    PasswordService passwords;
    private final String dummy = BCrypt.withDefaults().hashToString(12, UUID.randomUUID().toString().toCharArray());

    public UsuarioAutenticado autenticarBasic(String header) {
        if (header == null || header.length() >= 2048 || !header.regionMatches(true, 0, "Basic ", 0, 6)) {
            return null;
        }
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(header.substring(6));
        } catch (IllegalArgumentException e) {
            return null;
        }
        char[] clave = null;
        try {
            String credencial = new String(bytes, StandardCharsets.UTF_8);
            int separador = credencial.indexOf(':');
            if (separador <= 0) {
                return null;
            }
            clave = credencial.substring(separador + 1).toCharArray();
            return autenticar(credencial.substring(0, separador), clave);
        } finally {
            Arrays.fill(bytes, (byte) 0);
            if (clave != null) {
                Arrays.fill(clave, '\0');
            }
        }
    }

    public UsuarioAutenticado autenticar(String correo, char[] clave) {
        Usuario usuario;
        try {
            usuario = usuarios.porCorreo(correo);
        } catch (PersistenceException | EJBException e) {
            throw new ApiException(503, "Autenticación temporalmente no disponible");
        }
        boolean valida = passwords.verificar(clave, usuario == null ? dummy : usuario.passwordHash);
        if (usuario == null || !valida || !usuario.activo
            || !("ADMIN".equals(usuario.rol) || "CAJA".equals(usuario.rol))) {
            return null;
        }
        return new UsuarioAutenticado(usuario.id, usuario.correo, usuario.rol);
    }
}
